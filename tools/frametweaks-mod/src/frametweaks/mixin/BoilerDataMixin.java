package frametweaks.mixin;

import com.simibubi.create.content.fluids.tank.BoilerData;
import frametweaks.FrameTweaks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = BoilerData.class, remap = false)
abstract class BoilerDataMixin {
    // Keep Create's per-side queue, position selection, two-tick merge window and
    // both sounds at each chosen position. No changes to other SoundPool users.
    @ModifyArg(method = "queueSoundOnSide", index = 0, at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/fluids/tank/SoundPool;<init>(IILcom/simibubi/create/content/fluids/tank/SoundPool$Sound;)V"))
    private int frametweaks$hisses(int original) {
        return FrameTweaks.LIMIT_HISSES.get() ? 1 : original;
    }
}
