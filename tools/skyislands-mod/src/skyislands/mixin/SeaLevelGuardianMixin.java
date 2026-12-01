package skyislands.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import skyislands.SeaBiomes;

/**
 * Guardians spawn in open water only one try in 20 (Guardian.checkGuardianSpawnRules), told by
 * LevelReader.canSeeSkyFromBelowWater, which measures from the levels' sea level, 63. In a sea far above that the check
 * reads "no sky" in every water block, so guardians would spawn up to 20 times as often round a sea's monument. In a
 * sea this is the same check measured from the sea's own water level (SeaBiomes.seaLevelAt). One of the SeaLevel mixins.
 */
@Mixin(net.minecraft.world.entity.monster.Guardian.class)
abstract class SeaLevelGuardianMixin {
    @WrapOperation(method = "checkGuardianSpawnRules", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/LevelAccessor;canSeeSkyFromBelowWater(Lnet/minecraft/core/BlockPos;)Z"))
    private static boolean skyislands$sea(LevelAccessor level, BlockPos pos, Operation<Boolean> original) {
        int vanilla = level.getSeaLevel();
        int sea = SeaBiomes.seaLevelAt(level, pos.getX(), pos.getZ(), vanilla);
        if (sea == vanilla) return original.call(level, pos);
        // LevelReader.canSeeSkyFromBelowWater, with the sea's level in place of the level's.
        if (pos.getY() >= sea) return level.canSeeSky(pos);
        BlockPos top = new BlockPos(pos.getX(), sea, pos.getZ());
        if (!level.canSeeSky(top)) return false;
        for (BlockPos p = top.below(); p.getY() > pos.getY(); p = p.below()) {
            BlockState state = level.getBlockState(p);
            if (state.getLightBlock(level, p) > 0 && !state.liquid()) return false;
        }
        return true;
    }
}
