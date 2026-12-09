package memtweaks.mixin.ironsspellbooks;

import memtweaks.MemTweaks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Iron's Spells' JEI Arcane Anvil "Imbue" page for an item lists every enabled spell at every level, built in this
 * lambda (3.16.3) by running each spell's levels from its lowest to its highest. This ends that run at the lowest.
 */
@Pseudo
@Mixin(targets = "io.redspace.ironsspellbooks.jei.ArcaneAnvilJeiRecipe", remap = false)
public abstract class ArcaneAnvilJeiRecipeMixin {
    @ModifyArg(method = "lambda$getRecipeItems$1", remap = false, require = 0, index = 1,
            at = @At(value = "INVOKE", remap = false, target = "Ljava/util/stream/IntStream;rangeClosed(II)Ljava/util/stream/IntStream;"))
    private int memtweaks$lowestLevelOnly(int lowest, int highest) {
        return MemTweaks.jeiImbueLowestLevelOnly() ? lowest : highest;
    }
}
