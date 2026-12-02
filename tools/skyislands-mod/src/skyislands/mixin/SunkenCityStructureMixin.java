package skyislands.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.StructurePieceAccessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import skyislands.SunkenCities;

/**
 * Lets skyislands.SunkenCities lay out Cataclysm's Sunken City at a sea's height: Cataclysm's own layout, from the
 * height it is given rather than the y 19 Cataclysm always gives it. Where it may stand is decided in StructureMixin.
 */
@Pseudo
@Mixin(targets = "com.github.L_Ender.cataclysm.structures.Sunken_City_Structure", remap = false)
abstract class SunkenCityStructureMixin implements SunkenCities.City {
    @Shadow
    public static void start(StructureTemplateManager templateManager, BlockPos pos, Rotation rotation, StructurePieceAccessor pieceList, RandomSource random) {
        throw new AssertionError();
    }

    @Override
    public void skyislands$layOut(StructureTemplateManager templates, BlockPos start, Rotation rotation, StructurePieceAccessor pieces, RandomSource random) {
        start(templates, start, rotation, pieces, random);
    }
}
