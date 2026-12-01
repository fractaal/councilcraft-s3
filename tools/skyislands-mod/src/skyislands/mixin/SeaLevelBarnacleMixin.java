package skyislands.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import skyislands.SeaBiomes;

/**
 * Friends & Foes' barnacle spawns only more than 5 blocks under the level's sea level (63), as drowned do
 * (SeaLevelDrownedMixin), so never in a sea; in a sea it measures from the sea's own water level. Its other check,
 * no open sky above the water, goes through LevelReader.canSeeSkyFromBelowWater, which SeaLevelGuardianMixin covers.
 */
@Pseudo
@Mixin(targets = "com.faboslav.friendsandfoes.common.entity.BarnacleEntity", remap = false)
abstract class SeaLevelBarnacleMixin {
    @WrapOperation(method = "isValidSpawnDepth", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/LevelAccessor;getSeaLevel()I"))
    private static int skyislands$sea(LevelAccessor level, Operation<Integer> original, @Local(argsOnly = true) BlockPos pos) {
        return SeaBiomes.seaLevelAt(level, pos.getX(), pos.getZ(), original.call(level));
    }
}
