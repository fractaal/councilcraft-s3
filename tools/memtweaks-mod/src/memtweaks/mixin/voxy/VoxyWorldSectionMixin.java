package memtweaks.mixin.voxy;

import memtweaks.MemTweaks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Voxy keeps up to 400 emptied section arrays (256 KB each) to reuse. This replaces that limit with the configured one. */
@Pseudo
@Mixin(targets = "me.cortex.voxy.common.world.WorldSection", remap = false)
public abstract class VoxyWorldSectionMixin {
    @ModifyConstant(method = "_releaseArray", constant = @Constant(intValue = 400), remap = false, require = 0)
    private int memtweaks$spareSectionArrays(int voxyChoice) {
        return MemTweaks.voxySpareSectionArrays(voxyChoice);
    }
}
