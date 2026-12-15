package frametweaks.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.rosemarythyme.simplymore.registry.StatusEffectRegistry;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = StatusEffectRegistry.class, remap = false)
abstract class StatusEffectRegistryMixin {
    @Shadow @Final public static RegistrySupplier<MobEffect> DAZZLED;
    @Unique private static volatile Holder<MobEffect> frametweaks$dazzled;

    // Simply More resolves this same built-in registry key in both Mob.tick and getTarget.
    // Keep the registry's own reference. The mob's effect state is still checked every time.
    @WrapMethod(method = "getReference")
    private static Holder<MobEffect> frametweaks$reference(RegistrySupplier<MobEffect> effect,
                                                          Operation<Holder<MobEffect>> original) {
        if (effect != DAZZLED) return original.call(effect);
        Holder<MobEffect> cached = frametweaks$dazzled;
        if (cached != null) return cached;
        Holder<MobEffect> result = original.call(effect);
        if (result instanceof Holder.Reference<?> && result.isBound()) frametweaks$dazzled = result;
        return result;
    }
}
