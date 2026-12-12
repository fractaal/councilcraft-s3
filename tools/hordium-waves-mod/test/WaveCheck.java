package councilcraft.wavecheck;

import com.hordium.raid.ActiveRaid;
import com.hordium.raid.RaidDefinition;
import com.hordium.raid.RaidRegistry;
import com.mojang.authlib.GameProfile;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

// Isolated flat server only. Drive the real raid clock without waiting on mob AI or wall time.
@Mod("wavecheck")
public class WaveCheck {
    public WaveCheck() {
        NeoForge.EVENT_BUS.addListener(this::run);
    }

    private void run(ServerStartedEvent event) {
        ServerLevel level = event.getServer().overworld();
        BlockPos center = level.getSharedSpawnPos();
        // A FakePlayer has no chunk tickets. Load the entire 64-block spawn ring and pack spread.
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                level.setChunkForced((center.getX() >> 4) + x, (center.getZ() >> 4) + z, true);
            }
        }
        FakePlayer player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "WaveCheck"));
        player.moveTo(center, 0, 0);
        level.players().add(player);
        try {
            RaidDefinition def = RaidRegistry.get(ResourceLocation.parse("hordium:undead_horde"));
            ActiveRaid raid = ActiveRaid.start(def, center, level.random);
            tick(level, raid, 299);
            check(mobs(level).isEmpty(), "first wave spawned during warning");
            raid.tick(level);
            List<Entity> first = mobs(level);
            check(!first.isEmpty(), "first wave missing");
            System.out.println("First wave at tick 300: " + first.size());

            first.forEach(Entity::discard);
            raid.tick(level);
            check(!mobs(level).isEmpty(), "clear did not spawn wave two immediately");
            Entity survivor = mobs(level).getFirst();
            mobs(level).stream().filter(m -> m != survivor).forEach(Entity::discard);

            tick(level, raid, 250);
            raid = ActiveRaid.load(raid.save(new CompoundTag()));
            tick(level, raid, 349);
            check(mobs(level).size() == 1, "deadline too early after save/load");
            for (int wave = 3; wave <= 5; wave++) {
                if (wave > 3) tick(level, raid, 599);
                check(mobs(level).size() == 1, "wave " + wave + " spawned early");
                raid.tick(level);
                List<Entity> alive = mobs(level);
                check(alive.size() > 1 && alive.contains(survivor), "wave " + wave + " missing or lost survivor");
                System.out.println("Wave " + wave + " at +600 ticks: " + alive.size() + " alive");
                alive.stream().filter(m -> m != survivor).forEach(Entity::discard);
            }
            tick(level, raid, 12001);
            check(!raid.isDone() && mobs(level).equals(List.of(survivor)), "final survivor did not hold raid open");
            survivor.discard();
            raid.tick(level);
            check(raid.isDone(), "last kill did not finish raid");

            raid = ActiveRaid.start(def, center, level.random);
            tick(level, raid, 300);
            level.players().remove(player);
            tick(level, raid, 1210);
            check(raid.isDone(), "abandonment failed");
            System.out.println("WAVE CHECK PASSED");
        } catch (Throwable failure) {
            failure.printStackTrace();
        } finally {
            level.players().remove(player);
            event.getServer().halt(false);
        }
    }

    private static List<Entity> mobs(ServerLevel level) {
        List<Entity> mobs = new ArrayList<>();
        for (Entity e : level.getAllEntities())
            if (e.isAlive() && e.getPersistentData().contains("hordium:raid_instance")) mobs.add(e);
        return mobs;
    }

    private static void tick(ServerLevel level, ActiveRaid raid, int ticks) {
        for (int i = 0; i < ticks; i++) raid.tick(level);
    }

    private static void check(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
    }
}
