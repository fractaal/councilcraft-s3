package councilcraft.waves.mixin;

import com.hordium.raid.*;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ActiveRaid.class, remap = false)
abstract class ActiveRaidMixin {
    @Shadow private RaidState state;
    @Shadow private int waveIndex;
    @Shadow private int ticksUntilNextAction;
    @Shadow @Final private Set<UUID> aliveMobs;
    @Shadow protected abstract void spawnWave(ServerLevel level, RaidDefinition raid);

    // Hordium increments elapsedTicks, then reads it again to decide whether to expire.
    // Leave the saved elapsed time intact and bypass only that comparison.
    @Redirect(method = "tick", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
            target = "Lcom/hordium/raid/ActiveRaid;elapsedTicks:I", ordinal = 1))
    private int ignorePassiveExpiry(ActiveRaid raid) {
        return 0;
    }

    // Hordium saves this timer and leaves it at zero during combat. Count up from
    // each spawn so existing active raids also get 30 seconds after installation.
    @Redirect(method = "tickActive", at = @At(value = "INVOKE", target = "Ljava/util/Set;isEmpty()Z"))
    private boolean advanceOnClearOrDeadline(Set<UUID> remaining, ServerLevel level,
                                             RaidDefinition raid, ServerBossEvent bar) {
        if (remaining.isEmpty()) return true;
        if (waveIndex + 1 >= raid.waves().size()) return false;
        return ++ticksUntilNextAction >= 30 * 20;
    }

    // Hordium has already picked the next wave and variant. Skip the intermission
    // without changing the initial warning, abandonment check or victory path.
    @Inject(method = "tickActive", at = @At("TAIL"))
    private void startNextWave(ServerLevel level, RaidDefinition raid, ServerBossEvent bar, CallbackInfo ci) {
        if (state == RaidState.BETWEEN_WAVES) {
            spawnWave(level, raid);
            state = RaidState.ACTIVE;
        }
    }

    @Redirect(method = "spawnWave", at = @At(value = "INVOKE", target = "Ljava/util/Set;clear()V"))
    private void keepSurvivors(Set<UUID> remaining) {
        // The same roster controls glow, rewards, admin stop and saved raids.
    }

    @Unique private int waves$startingCount;

    @Inject(method = "spawnWave", at = @At("RETURN"))
    private void beginWave(CallbackInfo ci) {
        ticksUntilNextAction = 0;
        waves$startingCount = aliveMobs.size();
    }

    @Redirect(method = "tickActive", at = @At(value = "INVOKE",
            target = "Lcom/hordium/raid/RaidWaveVariant;totalCount()I"))
    private int includeSurvivorsInBossBar(RaidWaveVariant wave) {
        // On a server restart the original headcount is unavailable.
        if (waves$startingCount == 0) waves$startingCount = Math.max(wave.totalCount(), aliveMobs.size());
        return waves$startingCount;
    }
}
