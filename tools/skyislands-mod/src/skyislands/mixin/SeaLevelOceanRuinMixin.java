package skyislands.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import skyislands.SeaBiomes;

/**
 * An ocean ruin puts water where its drowned spawn below the sea level and air above it (the levels' 63), so in a sea
 * it left air pockets. In a sea it measures from the sea's own water level (SeaBiomes.seaLevelAt). One of the SeaLevel
 * mixins.
 */
@Mixin(targets = "net.minecraft.world.level.levelgen.structure.structures.OceanRuinPieces$OceanRuinPiece")
abstract class SeaLevelOceanRuinMixin {
    @WrapOperation(method = "handleDataMarker", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/ServerLevelAccessor;getSeaLevel()I"))
    private int skyislands$sea(ServerLevelAccessor level, Operation<Integer> original, @Local(argsOnly = true) BlockPos pos) {
        return SeaBiomes.seaLevelAt(level, pos.getX(), pos.getZ(), original.call(level));
    }
}
