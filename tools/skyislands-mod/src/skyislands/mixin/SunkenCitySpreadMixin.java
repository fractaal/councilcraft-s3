package skyislands.mixin;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import skyislands.SkyTerrain;
import skyislands.SunkenCities;

/**
 * Cataclysm's placement grid, on its Sunken Cities' structure set in a sky-island overworld (skyislands.SunkenCities):
 * a cell with a city sea gives that sea's chunk, and no other chunk is tried.
 */
@Pseudo
@Mixin(targets = "com.github.L_Ender.cataclysm.world.structures.placements.CataclysmRandomSpread", remap = false)
abstract class SunkenCitySpreadMixin implements SunkenCities.Grid {
    /** Set on the Sunken Cities' grid in a sky-island world: the terrain that says which seas hold a city. */
    @Unique private SkyTerrain skyislands$cities;

    @Override
    public void skyislands$cities(SkyTerrain terrain) { skyislands$cities = terrain; }

    @Unique
    private SkyTerrain.LakeSite skyislands$site(int chunkX, int chunkZ) {
        int spacing = ((RandomSpreadStructurePlacement) (Object) this).spacing();
        return skyislands$cities.cityInCell(Math.floorDiv(chunkX, spacing), Math.floorDiv(chunkZ, spacing), spacing);
    }

    /** The chunk the game tries in a cell: a city sea's chunk where the cell has one, else the game's own pick. */
    @Inject(method = "getPotentialStructureChunk", at = @At("HEAD"), cancellable = true)
    private void skyislands$cityChunk(long seed, int chunkX, int chunkZ, CallbackInfoReturnable<ChunkPos> cir) {
        if (skyislands$cities == null) return;
        SkyTerrain.LakeSite site = skyislands$site(chunkX, chunkZ);
        if (site != null) cir.setReturnValue(new ChunkPos(site.chunkX(), site.chunkZ()));
    }

    /**
     * Only a city sea's chunk, whatever monument placements are near it: a city sea has no monument, and the game's
     * pick in a cell without one has no ocean.
     */
    @Inject(method = "isStructureChunk", at = @At("HEAD"), cancellable = true)
    private void skyislands$cityOnly(ChunkGeneratorStructureState state, int chunkX, int chunkZ, CallbackInfoReturnable<Boolean> cir) {
        if (skyislands$cities == null) return;
        SkyTerrain.LakeSite site = skyislands$site(chunkX, chunkZ);
        cir.setReturnValue(site != null && site.chunkX() == chunkX && site.chunkZ() == chunkZ);
    }
}
