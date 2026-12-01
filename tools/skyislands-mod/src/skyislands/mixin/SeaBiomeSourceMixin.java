package skyislands.mixin;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import skyislands.SeaBiomes;
import skyislands.SkyTerrain;

/**
 * Seas report ocean biomes (skyislands.SeaBiomes) from the overworld's biome source itself: Lithostitched's injector
 * source, which in this pack is the outermost biome lookup both when a chunk fills its biomes and when anything asks
 * the source directly (structure biome checks, /locate, Structure Essentials' fast lookup, stronghold rings). Nature's
 * Spirit's injectors run inside it and would otherwise pick an inland biome again over a sea. The terrain is set on
 * the source when the overworld's chunk generator state is made (SeaBiomes.attach); Lithostitched's per-chunk copies
 * are Object.clone copies, so they carry it.
 */
@Pseudo
@Mixin(targets = "dev.worldgen.lithostitched.impl.worldgen.biomeinjector.internal.InjectorBiomeSource", remap = false)
abstract class SeaBiomeSourceMixin implements SeaBiomes.Source {
    @Unique private SkyTerrain skyislands$terrain;

    @Override
    public void skyislands$seas(SkyTerrain terrain) {
        skyislands$terrain = terrain;
    }

    @Inject(method = "getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;", at = @At("HEAD"), cancellable = true, remap = false)
    private void skyislands$sea(int qx, int qy, int qz, Climate.Sampler sampler, CallbackInfoReturnable<Holder<Biome>> cir) {
        SkyTerrain terrain = skyislands$terrain;
        if (terrain == null) return;
        Holder<Biome> sea = SeaBiomes.at(terrain, sampler, qx, qy, qz);
        if (sea != null) cir.setReturnValue(sea);
    }
}
