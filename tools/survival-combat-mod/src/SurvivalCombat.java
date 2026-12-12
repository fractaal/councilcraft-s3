package councilcraft.survivalcombat;

import com.hordium.raid.RaidManager;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@Mod("survival_combat")
public final class SurvivalCombat {
    private static final String UNTIL = "survival_combat:until";
    private static final String RAID = "survival_combat:raid";
    private static final String DIMENSION = "survival_combat:dimension";
    private static final String CREATIVE_SHOT = "survival_combat:creative_shot";
    private static final String HORDE = "hordium:raid_instance";
    private static final ResourceLocation PALACE = ResourceLocation.parse("mindpalace:palace");
    private static final Component WARNING = Component.literal("⚔ You must be in Survival to fight.");

    public SurvivalCombat() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(EventPriority.HIGHEST, this::attack);
        bus.addListener(this::launch);
        bus.addListener(EventPriority.HIGHEST, this::incoming);
        bus.addListener(this::damaged);
        bus.addListener(EventPriority.LOWEST, this::changeMode);
    }

    private static boolean combatant(Entity entity) {
        return entity instanceof LivingEntity && !(entity instanceof ArmorStand)
                && !entity.level().dimension().location().equals(PALACE);
    }

    private static boolean survival(ServerPlayer player) {
        return player.gameMode.getGameModeForPlayer() == GameType.SURVIVAL;
    }

    private void attack(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !survival(player) && combatant(event.getTarget())) {
            event.setCanceled(true);
            player.displayClientMessage(WARNING, true);
        }
    }

    // Switching to Survival before impact must not turn a Creative shot into a valid hit.
    private void launch(EntityJoinLevelEvent event) {
        if (!event.loadedFromDisk() && event.getEntity() instanceof Projectile shot
                && shot.getOwner() instanceof ServerPlayer player && !survival(player)) {
            shot.getPersistentData().putBoolean(CREATIVE_SHOT, true);
        }
    }

    private static Entity attacker(DamageSource source) {
        if (source.getEntity() instanceof LivingEntity actor) return actor;
        if (source.getDirectEntity() instanceof Projectile shot) return shot.getOwner();
        return source.getDirectEntity();
    }

    private void incoming(LivingIncomingDamageEvent event) {
        if (!combatant(event.getEntity())) return;
        var actor = attacker(event.getSource());
        var direct = event.getSource().getDirectEntity();
        if ((actor instanceof ServerPlayer p && !survival(p))
                || (direct instanceof Projectile shot && shot.getPersistentData().getBoolean(CREATIVE_SHOT))) {
            event.setCanceled(true);
            if (actor instanceof ServerPlayer player) player.displayClientMessage(WARNING, true);
        }
    }

    private void damaged(LivingDamageEvent.Post event) {
        var victim = event.getEntity();
        var actor = attacker(event.getSource());
        if (actor == victim || !combatant(actor) || !combatant(victim)) return;
        if (actor instanceof ServerPlayer player) engage(player, victim);
        if (victim instanceof ServerPlayer player) engage(player, actor);
    }

    private static void engage(ServerPlayer player, Entity opponent) {
        var data = player.getPersistentData();
        var state = data.getCompound(Player.PERSISTED_NBT_TAG);
        state.putLong(UNTIL, player.serverLevel().getGameTime() + 600);
        // Hordium marks each wave member. Proximity alone would penalize builders.
        var mob = opponent.getPersistentData();
        if (mob.hasUUID(HORDE)) {
            state.putUUID(RAID, mob.getUUID(HORDE));
            state.putString(DIMENSION, opponent.level().dimension().location().toString());
        }
        data.put(Player.PERSISTED_NBT_TAG, state);
    }

    private static boolean inRaid(ServerPlayer player, CompoundTag state) {
        if (!state.hasUUID(RAID)) return false;
        var id = state.getUUID(RAID);
        var dimension = ResourceLocation.tryParse(state.getString(DIMENSION));
        if (dimension == null) return false;
        ServerLevel level = player.serverLevel().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, dimension));
        return level != null && RaidManager.get(level).getRaids().stream()
                .anyMatch(raid -> id.equals(raid.getId()) && !raid.isDone());
    }

    private void changeMode(PlayerEvent.PlayerChangeGameModeEvent event) {
        if (event.getNewGameMode() == GameType.SURVIVAL
                || !(event.getEntity() instanceof ServerPlayer player) || !combatant(player)) return;
        var state = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        long ticks = state.getLong(UNTIL) - player.serverLevel().getGameTime();
        String message;
        if (inRaid(player, state)) message = "⚔ Stay in Survival until the raid ends.";
        else if (ticks > 0) message = "⚔ Stay in Survival during combat. " + ((ticks + 19) / 20) + "s remaining.";
        else return;
        event.setCanceled(true);
        player.displayClientMessage(Component.literal(message), true);
    }
}
