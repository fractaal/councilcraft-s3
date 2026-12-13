package ccperf;

import com.google.gson.Gson;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.rcon.RconConsoleSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import io.netty.buffer.ByteBuf;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import static net.minecraft.commands.Commands.*;

@Mod("ccperf")
public final class Diagnostics {
    static final Gson JSON = new Gson();
    static final int MAX_SECONDS = 120;
    static final int SAMPLE_MS = 13;
    static final int MAX_PATH = 1800;
    static final int LEGACY_BYTES = 30000;
    // Leave room for framing below NeoForge's 2 MiB split threshold. Only profiles need compression.
    static final int MAX_BYTES = 2 * 1024 * 1024 - 1024;
    static final Map<UUID,Pending> pending = new HashMap<>();
    record Pending(Request request, long start, int tick) {}
    record Request(long id, int seconds, boolean profile) implements CustomPacketPayload {
        static final Type<Request> TYPE = new Type<>(ResourceLocation.parse("ccperf:request"));
        static final StreamCodec<ByteBuf,Request> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, Request::id, ByteBufCodecs.VAR_INT, Request::seconds, ByteBufCodecs.BOOL, Request::profile, Request::new);
        public Type<Request> type() { return TYPE; }
    }
    record Response(long id, byte[] data) implements CustomPacketPayload {
        static final Type<Response> TYPE = new Type<>(ResourceLocation.parse("ccperf:response"));
        static final StreamCodec<ByteBuf,Response> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, Response::id, ByteBufCodecs.byteArray(MAX_BYTES), Response::data, Response::new);
        public Type<Response> type() { return TYPE; }
    }
    record Point(int second, double fps, double worstMs, double cpuMs, double gpuMs, int heapMiB, long gcMs) {}
    record Stack(int count, String path) {}
    record Metrics(int frames, double fps, double low, double p95, double p99, double cpuMs,
                   double gpuMs, int gpuSamples, double tickMs, int heapMiB, int maxMiB, double allocRate,
                   long gcMs, long gcCount, int width, int height, int distance, int limit, boolean vsync,
                   String shaders, int backgroundFrames, List<Point> timeline, int samples, List<Stack> stacks) {}
    record Report(long start, String player, int seconds, boolean profile, int ping, double tps, Metrics metrics) {}

    public Diagnostics(IEventBus bus) {
        bus.addListener(Diagnostics::register);
        NeoForge.EVENT_BUS.addListener(Diagnostics::commands);
        NeoForge.EVENT_BUS.addListener(Diagnostics::logout);
        NeoForge.EVENT_BUS.addListener(Diagnostics::login);
        if (FMLEnvironment.dist == Dist.CLIENT) Client.init();
    }

    static void register(RegisterPayloadHandlersEvent e) {
        e.registrar("1").optional()
            .playToClient(Request.TYPE, Request.CODEC, (r,c) -> Client.request(r))
            .playToServer(Response.TYPE, Response.CODEC, (r,c) -> receive((ServerPlayer)c.player(),r));
    }

    static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && !p.isFakePlayer() && p.server.isDedicatedServer()
                && p.connection.hasChannel(Request.TYPE))
            // A zero-duration request is the greeting. 1.0 clients ignore its id, 1.0 servers send zero.
            PacketDistributor.sendToPlayer(p,new Request(MAX_BYTES,0,false));
    }

    static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) pending.remove(p.getUUID());
    }

    static void commands(RegisterCommandsEvent event) {
        // This server permits offline identities. Never trust an in-game name or op level for this.
        var root = literal("perf");
        for (String verb : List.of("capture","profile")) {
            root.then(literal(verb).requires(s -> s.source == s.getServer() || s.source instanceof RconConsoleSource)
                .then(argument("targets", EntityArgument.players())
                .then(argument("seconds", IntegerArgumentType.integer(5,MAX_SECONDS))
                .executes(c -> request(c.getSource(),EntityArgument.getPlayers(c,"targets"),
                        IntegerArgumentType.getInteger(c,"seconds"),verb.equals("profile"))))));
        }
        event.getDispatcher().register(root);
    }

    static int request(CommandSourceStack source, Collection<ServerPlayer> targets, int seconds, boolean profile) {
        long start = System.currentTimeMillis();
        int sent = 0;
        for (ServerPlayer p : targets) {
            String name = p.getGameProfile().getName();
            var old = pending.get(p.getUUID());
            if (!p.connection.hasChannel(Request.TYPE) || p.isFakePlayer()) {
                source.sendFailure(Component.literal(name + " has no diagnostics channel"));
            } else if (old != null && start < old.start + (old.request.seconds + 10L)*1000) {
                source.sendFailure(Component.literal(name + " has a capture pending"));
            } else {
                Request r = new Request(start,seconds,profile);
                pending.put(p.getUUID(),new Pending(r,start,p.server.getTickCount()));
                PacketDistributor.sendToPlayer(p,r);
                source.sendSuccess(() -> Component.literal("Requested " + seconds + "s from " + name),false);
                sent++;
            }
        }
        return sent;
    }

    static int maxSamples(int seconds) {
        return 1 + seconds * 1000 / SAMPLE_MS;
    }

    static byte[] encode(Metrics metrics, int budget) throws IOException {
        if (metrics.stacks.isEmpty()) return JSON.toJson(metrics).getBytes(StandardCharsets.UTF_8);
        metrics.stacks.sort(Comparator.comparingInt(Stack::count).reversed().thenComparing(Stack::path));
        if (budget == LEGACY_BYTES) {
            // Keep the old server usable while a pack update is rolling out. Never send it an oversized packet.
            var paths = metrics.stacks;
            if (paths.size() > 30) paths.subList(30, paths.size()).clear();
            byte[] data = JSON.toJson(metrics).getBytes(StandardCharsets.UTF_8);
            while (data.length > budget && !paths.isEmpty()) {
                paths.removeLast();
                data = JSON.toJson(metrics).getBytes(StandardCharsets.UTF_8);
            }
            return data;
        }
        var bytes = new ByteArrayOutputStream();
        try (var writer = new OutputStreamWriter(new GZIPOutputStream(bytes), StandardCharsets.UTF_8)) {
            JSON.toJson(metrics, writer);
        }
        return bytes.toByteArray();
    }

    static Metrics decode(byte[] data, Request request) throws IOException {
        boolean compressed = data[0] == 0x1f;
        int limit = maxSamples(request.seconds);
        if (compressed) {
            if (!request.profile) throw new IOException("Unexpected profile");
            // Bound expansion by the sampling interval, UTF-8 path length and space for JSON and frame timings.
            int maxJson = LEGACY_BYTES + limit * (3 * MAX_PATH + 32);
            try (var in = new GZIPInputStream(new ByteArrayInputStream(data))) {
                data = in.readNBytes(maxJson + 1);
            }
            if (data.length > maxJson) throw new IOException("Profile too large");
        } else if (data.length > LEGACY_BYTES) throw new IOException("Uncompressed report too large");
        var m = JSON.fromJson(new String(data, StandardCharsets.UTF_8), Metrics.class);
        if (m.frames < 1 || m.timeline.isEmpty() || m.timeline.size() > MAX_SECONDS+1 || m.shaders.length() > 96
                || m.samples < 0 || m.samples > (request.profile ? limit : 0)
                || m.stacks.size() > (compressed ? m.samples : 30)) throw new IOException("Invalid report");
        long saved = 0;
        for (var stack : m.stacks) {
            if (stack.count < 1 || stack.path.isEmpty() || stack.path.length() > MAX_PATH)
                throw new IOException("Invalid stack");
            saved += stack.count;
        }
        if (saved > m.samples || (compressed && saved != m.samples)) throw new IOException("Invalid sample count");
        return m;
    }

    static void receive(ServerPlayer player, Response response) {
        Pending job = pending.get(player.getUUID());
        if (job == null || job.request.id != response.id) return;
        pending.remove(player.getUUID());
        String name = player.getGameProfile().getName();
        long elapsed = System.currentTimeMillis() - job.start;
        if (response.data.length == 0) {
            LogUtils.getLogger().info("[ccperf] No capture from {}", name);
            return;
        }
        if (elapsed < job.request.seconds * 1000L - 1000 || elapsed > (job.request.seconds + 15L)*1000) return;
        int ticks = player.server.getTickCount() - job.tick;
        int ping = player.connection.latency();
        Path dir = player.server.getServerDirectory().resolve("client-perf");
        String file = job.start + "-" + player.getUUID() + ".json";
        CompletableFuture.runAsync(() -> {
            try {
                var m = decode(response.data, job.request);
                String json = JSON.toJson(new Report(job.start,name,job.request.seconds,job.request.profile,ping,
                    Math.round(10000.0*ticks/elapsed)/10.0,m));
                Files.createDirectories(dir);
                Path tmp = dir.resolve(file+".tmp");
                Files.writeString(tmp,json);
                Files.move(tmp,dir.resolve(file),StandardCopyOption.ATOMIC_MOVE);
                try (var files = Files.list(dir)) {
                    for (Path stale : files.filter(p -> p.getFileName().toString().matches("[0-9]{13}-[a-f0-9-]{36}\\.json"))
                            .sorted(Comparator.reverseOrder()).skip(100).toList()) Files.deleteIfExists(stale);
                }
                LogUtils.getLogger().info("[ccperf] Saved {} for {}",file,name);
            } catch (Exception ex) {
                LogUtils.getLogger().warn("[ccperf] Could not save report for {} ({})", name,ex.getClass().getSimpleName());
            }
        });
    }
}
