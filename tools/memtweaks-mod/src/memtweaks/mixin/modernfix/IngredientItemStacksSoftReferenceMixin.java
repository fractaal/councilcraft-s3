package memtweaks.mixin.modernfix;

import java.lang.ref.SoftReference;
import memtweaks.IngredientLists;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells {@link IngredientLists} about each item list ModernFix caches for a recipe ingredient. */
@Pseudo
@Mixin(targets = "org.embeddedt.modernfix.neoforge.recipe.IngredientItemStacksSoftReference", remap = false)
public abstract class IngredientItemStacksSoftReferenceMixin {
    @Inject(method = "<init>", at = @At("RETURN"), remap = false, require = 0)
    private void memtweaks$made(CallbackInfo ci) {
        IngredientLists.made((SoftReference<?>) (Object) this);
    }
}
