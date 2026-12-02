package skyislands.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import skyislands.SeaBiomes;

/**
 * Supplementaries' galleon sails only where the water's surface is at the generator's sea level (y -64 here) and the
 * climate noise reads as open ocean (a continentalness range), so never in a sea. In a sea's water it measures from
 * the sea's own level, and the sea itself stands for open ocean; everywhere else both checks are the mod's own.
 */
@Pseudo
@Mixin(targets = "net.mehvahdjukaar.supplementaries.common.worldgen.GalleonStructure", remap = false)
abstract class SeaGalleonMixin {
    @WrapOperation(method = "getSuitablePosition", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/ChunkGenerator;getSeaLevel()I"))
    private int skyislands$seaLevel(ChunkGenerator generator, Operation<Integer> original, @Local(argsOnly = true) Structure.GenerationContext ctx) {
        return SeaBiomes.seaLevelAt(ctx.randomState(), ctx.chunkPos().getMiddleBlockX(), ctx.chunkPos().getMiddleBlockZ(), original.call(generator));
    }

    @WrapOperation(method = "getSuitablePosition", at = @At(value = "INVOKE",
            target = "Lnet/mehvahdjukaar/supplementaries/common/worldgen/GalleonStructure;containsPoint(Lnet/minecraft/world/level/biome/Climate$ParameterPoint;Lnet/minecraft/world/level/biome/Climate$TargetPoint;)Z"))
    private boolean skyislands$openSea(Climate.ParameterPoint wanted, Climate.TargetPoint here, Operation<Boolean> original,
                                              @Local(argsOnly = true) Structure.GenerationContext ctx) {
        double[] sea = SeaBiomes.seaAt(ctx.randomState(), ctx.chunkPos().getMiddleBlockX(), ctx.chunkPos().getMiddleBlockZ());
        return sea != null && sea[2] == 0 || original.call(wanted, here);
    }
}
