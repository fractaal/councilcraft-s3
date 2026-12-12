package councilcraft.combatcheck;

import com.hordium.raid.RaidManager;
import com.hordium.raid.RaidRegistry;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.GameType;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

// Run only in the disposable flat world made by run.sh.
@Mod("combatcheck")
public final class CombatCheck {
    public CombatCheck() {
        NeoForge.EVENT_BUS.addListener(this::run);
    }

    private void run(ServerStartedEvent event) {
        var server = event.getServer();
        var level = server.overworld();
        var center = level.getSharedSpawnPos();
        var clock = server.getWorldData().overworldData();
        var profile = new GameProfile(UUID.randomUUID(), "CombatCheck");
        server.getPlayerList().op(profile);
        var player = new ServerPlayer(server, level, profile, ClientInformation.createDefault());
        player.connection = new FakePlayer(level, profile).connection;
        player.moveTo(center, 0, 0);
        level.players().add(player);
        try {
            for (int i = 0; i < 65; i++) player.tick();
            check(player.hasPermissions(2), "test player lacks gamemode permissions");
            check(player.hurt(level.damageSources().fall(), 2), "fall damage failed");
            player.invulnerableTime = 0;
            var zombie = new Zombie(level);
            zombie.moveTo(center.east(), 0, 0);
            float hp = zombie.getHealth();
            check(player.setGameMode(GameType.CREATIVE), "builder denied Creative");
            player.attack(zombie);
            check(zombie.getHealth() == hp, "Creative melee damaged mob");
            var arrow = new Arrow(EntityType.ARROW, level);
            arrow.setOwner(player);
            arrow.moveTo(center, 0, 0);
            check(level.addFreshEntity(arrow), "shot missing");
            var hit = level.damageSources().arrow(arrow, player);
            check(!zombie.hurt(hit, 4), "Creative arrow damaged mob");
            check(!zombie.hurt(level.damageSources().indirectMagic(arrow, player), 5), "Creative magic damaged mob");
            check(player.setGameMode(GameType.SURVIVAL), "cannot return to Survival");
            check(!zombie.hurt(hit, 4), "switching before impact bypassed Creative restriction");
            var normalArrow = new Arrow(EntityType.ARROW, level);
            normalArrow.setOwner(player);
            normalArrow.moveTo(center, 0, 0);
            check(level.addFreshEntity(normalArrow), "Survival shot missing");
            check(new Zombie(level).hurt(level.damageSources().arrow(normalArrow, player), 4), "Survival arrow denied");
            check(!player.setGameMode(GameType.CREATIVE), "escaped after Survival arrow");
            clock.setGameTime(clock.getGameTime() + 600);
            check(new Zombie(level).hurt(level.damageSources().indirectMagic(player, player), 5), "Survival magic denied");
            check(!player.setGameMode(GameType.CREATIVE), "escaped after Survival magic");
            clock.setGameTime(clock.getGameTime() + 600);
            player.attack(zombie);
            check(zombie.getHealth() < hp, "Survival melee denied");
            server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), "gamemode creative");
            check(player.gameMode.getGameModeForPlayer() == GameType.SURVIVAL, "escaped after attack");
            clock.setGameTime(clock.getGameTime() + 590);
            check(player.hurt(level.damageSources().mobAttack(zombie), 2), "mob attack failed");
            clock.setGameTime(clock.getGameTime() + 599);
            check(!player.setGameMode(GameType.CREATIVE), "mob damage did not refresh timer");
            check(!player.setGameMode(GameType.SPECTATOR), "escaped via Spectator");
            clock.setGameTime(clock.getGameTime() + 1);
            check(player.setGameMode(GameType.CREATIVE), "timer did not expire");
            player.setGameMode(GameType.SURVIVAL);
            System.out.println("Melee, shot, magic, incoming damage, timer and Spectator checks passed");

            for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++)
                level.setChunkForced((center.getX() >> 4) + x, (center.getZ() >> 4) + z, true);
            var manager = RaidManager.get(level);
            var raid = manager.startRaid(RaidRegistry.get(ResourceLocation.parse("hordium:undead_horde")), center);
            for (int i = 0; i < 300; i++) raid.tick(level);
            check(player.setGameMode(GameType.CREATIVE), "nearby nonparticipant locked");
            player.setGameMode(GameType.SURVIVAL);
            var raider = findRaider(level);
            check(raider.hurt(level.damageSources().playerAttack(player), 2), "cannot hit raider");
            clock.setGameTime(clock.getGameTime() + 601);
            check(!player.setGameMode(GameType.CREATIVE), "escaped active raid after timeout");
            manager.stopRaid(raid);
            check(player.setGameMode(GameType.CREATIVE), "raid ended but player locked");
            System.out.println("COMBAT CHECK PASSED");
        } catch (Throwable failure) {
            failure.printStackTrace();
        } finally {
            level.players().remove(player);
            server.halt(false);
        }
    }

    private static LivingEntity findRaider(ServerLevel level) {
        for (var entity : level.getAllEntities()) {
            if (entity instanceof LivingEntity mob && mob.getPersistentData().hasUUID("hordium:raid_instance")) return mob;
        }
        throw new AssertionError("no Hordium wave spawned");
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
