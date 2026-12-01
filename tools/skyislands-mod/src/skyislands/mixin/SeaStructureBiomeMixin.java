package skyislands.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import skyislands.SeaBiomes;
import skyislands.SkyTerrain;

/**
 * A structure's biome check asks the biome source, not the chunk, so it never sees a sea's ocean biome
 * (skyislands.SkyBiomes): in a sea, it gets the same ocean biome the chunk will hold, so shipwrecks and ocean ruins
 * can stand there.
 */
@Mixin(Structure.class)
abstract class SeaStructureBiomeMixin {
    @WrapOperation(method = "isValidBiome", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/biome/BiomeSource;getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;"))
    private static Holder<Biome> skyislands$seaBiome(BiomeSource source, int qx, int qy, int qz, Climate.Sampler sampler, Operation<Holder<Biome>> original,
                                                     @Local(argsOnly = true) Structure.GenerationContext ctx) {
        SkyTerrain terrain = SkyTerrain.of(ctx.randomState());
        if (terrain != null) {
            Holder<Biome> ocean = SeaBiomes.at(terrain, sampler, qx, qy, qz);
            if (ocean != null) return ocean;
        }
        return original.call(source, qx, qy, qz, sampler);
    }
}
