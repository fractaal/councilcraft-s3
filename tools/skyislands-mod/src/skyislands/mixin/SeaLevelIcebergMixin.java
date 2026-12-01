package skyislands.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import skyislands.SeaBiomes;

/**
 * The game's ocean rules measure from the world's sea level, which in a sky-island world is the bottom of the world:
 * fish and squid spawn only within 13 blocks under it, glow squid 33 under, drowned 5 under, turtles on sand under
 * 4 above, and icebergs are placed at it. In a sea each of these gets the sea's own water level (SeaBiomes.seaLevelAt). One of five.
 */
@Mixin(net.minecraft.world.level.levelgen.feature.IcebergFeature.class)
abstract class SeaLevelIcebergMixin {
    @WrapOperation(method = "place", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/ChunkGenerator;getSeaLevel()I"))
    private int skyislands$sea(ChunkGenerator generator, Operation<Integer> original, @Local(argsOnly = true) FeaturePlaceContext<?> ctx) {
        return SeaBiomes.seaLevelAt(ctx.level(), ctx.origin().getX(), ctx.origin().getZ(), original.call(generator));
    }
}
