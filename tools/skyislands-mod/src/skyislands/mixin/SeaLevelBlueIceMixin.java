package skyislands.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import skyislands.SeaBiomes;

/**
 * The game's blue ice grows only below the level's sea level (63), under a frozen ocean's icebergs; in a sea it grows
 * below the sea's own water level (with its placement from the sea too: skyislands:sea_relative in the datapack).
 */
@Mixin(net.minecraft.world.level.levelgen.feature.BlueIceFeature.class)
abstract class SeaLevelBlueIceMixin {
    @WrapOperation(method = "place", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/WorldGenLevel;getSeaLevel()I"))
    private int skyislands$sea(WorldGenLevel level, Operation<Integer> original, @Local(argsOnly = true) FeaturePlaceContext<?> ctx) {
        return SeaBiomes.seaLevelAt(level, ctx.origin().getX(), ctx.origin().getZ(), original.call(level));
    }
}
