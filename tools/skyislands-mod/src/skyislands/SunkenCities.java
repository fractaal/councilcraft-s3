package skyislands;

import com.mojang.logging.LogUtils;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePieceAccessor;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.slf4j.Logger;

/**
 * L_Ender's Cataclysm's Sunken City, the Leviathan's home, in the seas of a sky-island world. Cataclysm puts a city in
 * deep ocean once it has found ocean or river all round it at the world's sea level, and always builds it at the same
 * height (its base at y 19, under a sea level of 63). In a sky-island overworld the world's sea level is the bottom of
 * the world, where no sea reports ocean, and y 19 is in the void. So there the terrain says where cities go
 * (SkyTerrain.citySite: the middle of one sea in every 1 / cityChance), and three things change:
 *
 * 1. Where the game looks. Cataclysm's placement grid tries one chunk per cell of 100 x 100 chunks, and none within
 *    10 chunks of where the monuments' grid tries one. In a cell with a city sea it is given that sea's chunk, and that
 *    chunk only (SunkenCitySpreadMixin), so /locate and the Eye of Abyss, which walk the same grid, find the city
 *    where it generates. A sea with a city has no monument (SkyTerrain.monumentSite).
 * 2. Whether it may go there, and its height. The terrain's answer replaces Cataclysm's checks, and Cataclysm's own
 *    layout (Sunken_City_Structure.start) is built at the sea's height, its base CITY_BASE_BELOW under the water
 *    (StructureMixin, SunkenCityStructureMixin), as it stands under an ocean.
 * 3. Its biome list reads as every biome, as an ocean monument's does (LakeMonuments): Structure Essentials' fast
 *    structure lookup skips chunks whose biome isn't on a structure's list before it asks whether the structure can
 *    generate there. In a world without sky islands Cataclysm's own rule still holds, through inGameRule.
 *
 * The city stays cataclysm:sunken_city, with Cataclysm's pieces, deeplings, altars and Leviathan.
 */
public final class SunkenCities {
    private static final Logger LOG = LogUtils.getLogger();
    private static final ResourceKey<StructureSet> SET = ResourceKey.create(Registries.STRUCTURE_SET, ResourceLocation.fromNamespaceAndPath("cataclysm", "sunken_city"));
    /** The biomes Cataclysm puts a city in: its deep oceans. */
    private static final TagKey<Biome> GAME_BIOMES = TagKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("cataclysm", "has_structure/sunken_city_biomes"));

    private SunkenCities() {}

    /** Cataclysm's placement grid for cities: mixed into CataclysmRandomSpread. */
    public interface Grid {
        void skyislands$cities(SkyTerrain terrain);
    }

    /** Cataclysm's Sunken City structure: mixed into Sunken_City_Structure. */
    public interface City {
        /** Lays out Cataclysm's city from `start` (its base's height, and the corner it is laid out from). */
        void skyislands$layOut(StructureTemplateManager templates, BlockPos start, Rotation rotation, StructurePieceAccessor pieces, RandomSource random);
    }

    /** The overworld's terrain, while its seas hold cities. Only the overworld gets them, as with monuments (LakeMonuments). */
    private static volatile SkyTerrain overworld;

    /** Hands the overworld's terrain to Cataclysm's placement grid for cities, before any chunk is generated. */
    public static void onLevelLoad(LevelEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        overworld = null;
        if (!FastGen.isSky(level.getChunkSource().getGenerator())) return;
        SkyTerrain terrain = SkyTerrain.of(level.getChunkSource().randomState());
        if (terrain == null || !terrain.hasCities()) return;
        StructureSet set = level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(SET);
        if (set == null) {
            LOG.warn("[skyislands] No Sunken Cities in seas: Cataclysm's sunken_city isn't in this game, so the seas that roll one have neither a city nor a monument. Set the seas' \"cities\" to 0.");
        } else if (set.placement() instanceof Grid grid && cityMixedIn()) {
            overworld = terrain;
            grid.skyislands$cities(terrain);
            LOG.info("[skyislands] Sunken Cities generate in seas in the sky-island overworld.");
        } else {
            LOG.warn("[skyislands] No Sunken Cities in seas: Cataclysm's sunken_city isn't built the way skyislands expects (its placement is {}; SunkenCitySpreadMixin and SunkenCityStructureMixin mix into Cataclysm's CataclysmRandomSpread and Sunken_City_Structure), so the seas that roll one have neither a city nor a monument.",
                    set.placement().getClass().getName());
        }
    }

    /**
     * True if SunkenCityStructureMixin is in Cataclysm's city. The registry doesn't hold the city itself: Lithostitched
     * wraps it in a structure of its own (DelegatingStructure) to give it Exosphere's height filter, and that wrapper
     * asks the city for its place, which is where StructureMixin answers.
     */
    private static boolean cityMixedIn() {
        try {
            return City.class.isAssignableFrom(Class.forName("com.github.L_Ender.cataclysm.structures.Sunken_City_Structure", false, SunkenCities.class.getClassLoader()));
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    /**
     * True for Cataclysm's list of biomes for its city, which the city and the structure Lithostitched wraps it in both
     * have. It reads as every biome (StructureMixin), as an ocean monument's does.
     */
    public static boolean isCityList(net.minecraft.core.HolderSet<Biome> biomes) {
        return biomes.unwrapKey().filter(GAME_BIOMES::equals).isPresent();
    }

    /** A city's place and pieces at this chunk, if the terrain is the overworld's and has a city sea's city placed from it. */
    public static Optional<Structure.GenerationStub> generationPoint(SkyTerrain terrain, Structure.GenerationContext ctx, City city) {
        if (terrain != overworld) return Optional.empty();
        ChunkPos chunk = ctx.chunkPos();
        SkyTerrain.LakeSite site = terrain.citySiteAt(chunk.x, chunk.z);
        if (site == null) return Optional.empty();
        int base = site.level() - SkyTerrain.CITY_BASE_BELOW;
        // As Cataclysm lays it out (Sunken_City_Structure.generatePieces): from the chunk's corner, facing a random way.
        return Optional.of(new Structure.GenerationStub(new BlockPos(chunk.getMiddleBlockX(), base, chunk.getMiddleBlockZ()), builder ->
                city.skyislands$layOut(ctx.structureTemplateManager(), new BlockPos(chunk.getMinBlockX(), base, chunk.getMinBlockZ()),
                        Rotation.getRandom(ctx.random()), builder, ctx.random())));
    }

    /** Cataclysm's own biome rule for where a city stands, for worlds without sky islands. */
    public static boolean inGameRule(Structure.GenerationContext ctx, BlockPos pos) {
        return ctx.chunkGenerator().getBiomeSource().getNoiseBiome(QuartPos.fromBlock(pos.getX()), QuartPos.fromBlock(pos.getY()),
                QuartPos.fromBlock(pos.getZ()), ctx.randomState().sampler()).is(GAME_BIOMES);
    }
}
