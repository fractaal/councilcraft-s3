package skyislands.mixin;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Biomes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import skyislands.SeaBiomes;

/**
 * A sky-island overworld with seas reports ocean biomes in its seas (skyislands.SkyBiomes), which its biome source
 * never picks itself, so they go on its list of possible biomes. The game orders every biome's features from that
 * list and keeps only the structure sets whose biomes are on it, so without them ocean features and structures
 * would be missing or unplaceable. Only an overworld-style source gets them (one that can pick plains), and only
 * once the terrain has seas.
 */
@Mixin(BiomeSource.class)
abstract class SeaPossibleBiomesMixin {
    @Unique private Set<Holder<Biome>> skyislands$withSeas;

    @Inject(method = "possibleBiomes", at = @At("RETURN"), cancellable = true)
    private void skyislands$addSeas(CallbackInfoReturnable<Set<Holder<Biome>>> cir) {
        if (!SeaBiomes.configured()) return;
        Set<Holder<Biome>> with = skyislands$withSeas;
        if (with == null) {
            Set<Holder<Biome>> own = cir.getReturnValue();
            boolean overworld = false;
            for (Holder<Biome> b : own) if (b.is(Biomes.PLAINS)) { overworld = true; break; }
            java.util.List<Holder<Biome>> seas = overworld ? SeaBiomes.all() : java.util.List.of();
            if (seas.isEmpty()) {
                // No server yet (the holders aren't known): ask again next time.
                if (overworld) return;
                with = own;
            } else {
                with = new HashSet<>(own);
                with.addAll(seas);
                with = Set.copyOf(with);
            }
            skyislands$withSeas = with;
        }
        cir.setReturnValue(with);
    }
}
