package ccperf;

import java.io.IOException;
import java.nio.file.*;
import java.util.Properties;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import static ccperf.Diagnostics.*;

final class Client {
    private static final Properties choices = new Properties();
    private static final Path file = FMLPaths.CONFIGDIR.get().resolve("ccperf.properties");
    private static int budget;
    private static boolean prompt;
    private static Request pending;
    private static Capture capture;

    static void init() {
        if (Files.isRegularFile(file)) {
            try (var in = Files.newInputStream(file)) { choices.load(in); }
            catch (IOException | IllegalArgumentException ex) { choices.clear(); }
        }
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(Client::commands);
        bus.addListener(Client::disconnect);
        bus.addListener(Client::frame);
        bus.addListener(Client::rendered);
        bus.addListener(Client::tick);
        bus.addListener(Client::ticked);
    }

    private static String server() {
        var data = Minecraft.getInstance().getCurrentServer();
        return data == null ? "" : data.ip;
    }

    private static boolean allowed() {
        return budget != 0 && !server().isBlank() && "allow".equals(choices.getProperty(server()));
    }

    private static void say(String text) {
        Minecraft.getInstance().gui.getChat().addMessage(Component.literal("[Diagnostics] ").withStyle(ChatFormatting.AQUA)
            .append(Component.literal(text).withStyle(ChatFormatting.WHITE)));
    }

    private static void explain() {
        say("Optional on " + server() + ". Admins can request up to 120s of Minecraft frame, CPU, GPU, memory, ping and display settings, plus sampled Java method names. Reports go to this server under your player name. It keeps the latest 100 reports. No chat, screenshots or files.");
        say("Type /ccperf allow to opt in once, or /ccperf off to decline or cancel anytime. Sharing is off until you opt in.");
    }

    static void request(Request r) {
        if (r.seconds() == 0) {
            budget = r.id() >= MAX_BYTES ? MAX_BYTES : LEGACY_BYTES;
            prompt = true;
            return;
        }
        if (!allowed() || r.seconds() < 5 || r.seconds() > MAX_SECONDS || pending != null) {
            if (budget != 0) PacketDistributor.sendToServer(new Response(r.id(),new byte[0]));
            return;
        }
        pending = r;
        capture = new Capture(r);
        say((r.profile() ? "Java profile" : "Performance capture") + " started for " + r.seconds() + "s. Cancel with /ccperf off.");
    }

    static void commands(RegisterClientCommandsEvent event) {
        var root = Commands.literal("ccperf").executes(c -> {
            say(allowed() ? "Sharing enabled. Type /ccperf off to disable." : "Sharing disabled.");
            if (budget != 0 && !allowed()) explain();
            return 1;
        });
        for (String mode : new String[]{"allow","off"}) {
            root.then(Commands.literal(mode).executes(c -> {
                if (budget == 0 || server().isBlank()) { say("This server has no diagnostics channel."); return 0; }
                if (mode.equals("off") && pending != null) {
                    PacketDistributor.sendToServer(new Response(pending.id(),new byte[0]));
                    cancel();
                }
                choices.setProperty(server(),mode);
                try (var out = Files.newOutputStream(file)) { choices.store(out,"Minecraft diagnostics by server"); }
                catch (IOException ex) { say("Could not save your preference to disk."); }
                say("Sharing " + (allowed() ? "enabled" : "disabled") + " for " + server() + ".");
                return 1;
            }));
        }
        event.getDispatcher().register(root);
    }

    private static void cancel() {
        pending = null;
        if (capture != null) capture.close();
        capture = null;
    }

    static void disconnect(ClientPlayerNetworkEvent.LoggingOut e) {
        cancel();
        budget = 0;
        prompt = false;
    }

    static void tick(ClientTickEvent.Pre e) {
        if (capture != null) capture.tickStart = System.nanoTime();
    }

    static void ticked(ClientTickEvent.Post e) {
        if (prompt && !server().isBlank() && Minecraft.getInstance().player != null) {
            prompt = false;
            if (!choices.containsKey(server())) explain();
        }
        if (capture != null && capture.tickStart != 0) {
            capture.tickTime += System.nanoTime() - capture.tickStart;
            capture.ticks++;
            capture.tickStart = 0;
        }
    }

    static void frame(RenderFrameEvent.Pre e) {
        if (capture == null) return;
        if (!allowed()) { cancel(); return; }
        if (!capture.frame()) return;
        var job = pending;
        int limit = budget;
        capture.close();
        var metrics = capture.report();
        capture = null;
        // A long profile can contain thousands of distinct paths. Keep compression off the render thread.
        CompletableFuture.supplyAsync(() -> {
            try { return encode(metrics, limit); }
            catch (IOException ex) { throw new CompletionException(ex); }
        }).whenCompleteAsync((data, error) -> {
            if (pending != job) return; // Cancelled or disconnected during encoding.
            pending = null;
            if (!allowed()) return;
            if (error != null || data.length > limit) {
                PacketDistributor.sendToServer(new Response(job.id(), new byte[0]));
                say(error == null ? "Profile exceeds the server's packet limit. Try a shorter profile." : "Couldn't prepare this report.");
                return;
            }
            PacketDistributor.sendToServer(new Response(job.id(), data));
            say("Report sent to " + server() + (job.profile() && limit == LEGACY_BYTES
                ? ". This server only accepts the most common Java paths." : "."));
        }, Minecraft.getInstance());
    }

    static void rendered(RenderFrameEvent.Post e) {
        if (capture != null) capture.endGpu();
    }
}
