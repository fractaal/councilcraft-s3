package skyislands;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * The ocean biome a sea's water reports (SkyTerrain's seas, skyislands.SkyBiomes). The variant comes from the
 * column's temperature, with the game's own temperature bands and ocean table (OverworldBiomeBuilder.OCEANS), and
 * deep variants where the water is as deep as a deep ocean's.
 */
public final class SeaBiomes {
    /** The game's temperature bands (OverworldBiomeBuilder.temperatures): frozen, cold, temperate, lukewarm, warm. */
    private static final float[] TEMPERATURE_TOPS = {-0.45F, -0.15F, 0.2F, 0.55F};
    /** OverworldBiomeBuilder.OCEANS: deep row first, then shallow, by temperature band. Warm oceans have no deep kind. */
    @SuppressWarnings("unchecked")
    private static final ResourceKey<Biome>[][] OCEANS = new ResourceKey[][]{
            {Biomes.DEEP_FROZEN_OCEAN, Biomes.DEEP_COLD_OCEAN, Biomes.DEEP_OCEAN, Biomes.DEEP_LUKEWARM_OCEAN, Biomes.WARM_OCEAN},
            {Biomes.FROZEN_OCEAN, Biomes.COLD_OCEAN, Biomes.OCEAN, Biomes.LUKEWARM_OCEAN, Biomes.WARM_OCEAN}};
    /**
     * Water at least this deep is deep ocean. A vanilla ocean's floor is about 15-23 blocks under the sea and a deep
     * ocean's about 28-38, so this is between the two.
     */
    static final double DEEP = 25.0;
    /** How far under the sea bed the ocean biome reaches, so the bed's own blocks and what grows on them are ocean. */
    static final int UNDER_BED = 8;

    private static MinecraftServer server;
    @SuppressWarnings("unchecked")
    private static Holder<Biome>[][] holders;

    private SeaBiomes() {}

    /** The ocean biome for this sample, or null before a server is running. */
    static Holder<Biome> ocean(Climate.Sampler sampler, int qx, int qy, int qz, double depth) {
        Holder<Biome>[][] h = holders();
        if (h == null) return null;
        return h[depth >= DEEP ? 0 : 1][band(sampler, qx, qy, qz)];
    }

    /** The beach for a sea's shore: snowy where the temperature is frozen, else a plain beach (Ben: "seas have beaches"). */
    static Holder<Biome> beach(Climate.Sampler sampler, int qx, int qy, int qz) {
        Holder<Biome>[][] h = holders();
        if (h == null) return null;
        return h[2][band(sampler, qx, qy, qz) == 0 ? 0 : 1];
    }

    /** What a sea's sample at {water level, bed or ground, shore} reports: beach on its shore, else its ocean. */
    static Holder<Biome> forSea(double[] sea, Climate.Sampler sampler, int qx, int qy, int qz) {
        return sea[2] > 0 ? beach(sampler, qx, qy, qz) : ocean(sampler, qx, qy, qz, sea[0] - sea[1]);
    }

    private static int band(Climate.Sampler sampler, int qx, int qy, int qz) {
        float t = Climate.unquantizeCoord(sampler.sample(qx, qy, qz).temperature());
        int band = 0;
        while (band < TEMPERATURE_TOPS.length && t >= TEMPERATURE_TOPS[band]) band++;
        return band;
    }

    private static volatile boolean configured;

    /** Called when a sky-island terrain with seas is built from its settings. */
    static void markConfigured() { configured = true; }

    /** True once any terrain in this game has seas. */
    public static boolean configured() { return configured; }

    /** The ocean biome at this quart if it is in a sea (from a little under its bed up), else null. */
    public static Holder<Biome> at(SkyTerrain terrain, Climate.Sampler sampler, int qx, int qy, int qz) {
        double[] s = terrain.seaAt((qx << 2) + 2, (qz << 2) + 2);
        if (s == null || (qy << 2) < s[1] - UNDER_BED) return null;
        return forSea(s, sampler, qx, qy, qz);
    }

    /**
     * The sea level at (x, z) for the game's ocean rules (skyislands.mixin.SeaLevelMixin): in a sea, its water level
     * (the first block above the water, as the game's sea level is), on its shore too; anywhere else the world's own, `fallback`.
     */
    public static int seaLevelAt(net.minecraft.world.level.LevelAccessor level, int x, int z, int fallback) {
        if (!configured || !(level instanceof net.minecraft.world.level.ServerLevelAccessor a)) return fallback;
        net.minecraft.server.level.ServerLevel sl = a.getLevel();
        if (sl.dimension() != net.minecraft.world.level.Level.OVERWORLD) return fallback;
        SkyTerrain terrain = SkyTerrain.of(sl.getChunkSource().randomState());
        double[] sea = terrain == null ? null : terrain.seaAt(x, z);
        return sea == null ? fallback : (int) sea[0];
    }

    /** Every ocean biome a sea can report, for the biome source's list of possible biomes. */
    public static java.util.List<Holder<Biome>> all() {
        Holder<Biome>[][] h = holders();
        java.util.List<Holder<Biome>> out = new java.util.ArrayList<>();
        if (h != null) for (Holder<Biome>[] row : h) for (Holder<Biome> b : row) if (!out.contains(b)) out.add(b);
        return out;
    }

    @SuppressWarnings("unchecked")
    private static Holder<Biome>[][] holders() {
        MinecraftServer s = ServerLifecycleHooks.getCurrentServer();
        if (s == null) return null;
        if (s != server) {
            Registry<Biome> biomes = s.registryAccess().registryOrThrow(Registries.BIOME);
            Holder<Biome>[][] h = new Holder[3][];
            for (int i = 0; i < 2; i++) {
                h[i] = new Holder[5];
                for (int j = 0; j < 5; j++) h[i][j] = biomes.getHolderOrThrow(OCEANS[i][j]);
            }
            h[2] = new Holder[]{biomes.getHolderOrThrow(Biomes.SNOWY_BEACH), biomes.getHolderOrThrow(Biomes.BEACH)};
            holders = h;
            server = s;
        }
        return holders;
    }
}
