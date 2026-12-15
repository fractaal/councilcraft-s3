package frametweaks.mixin;

import immersive_melodies.util.EntityEquiper;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = EntityEquiper.class, remap = false)
abstract class InstrumentPickupMixin {
    // In 0.8.0 the only caller is Immersive Melodies' Mob.baseTick hook:
    // canPickUp(mob) && !mob.level().isClientSide. Check the side before building
    // a registry ID string for every mob. The integrated server keeps its own check.
    @Inject(method = "canPickUp", at = @At("HEAD"), cancellable = true)
    private static void frametweaks$serverPickup(Entity mob, CallbackInfoReturnable<Boolean> cir) {
        if (mob.level().isClientSide) cir.setReturnValue(false);
    }
}
