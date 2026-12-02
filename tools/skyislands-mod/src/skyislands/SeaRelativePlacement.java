package skyislands;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/**
 * A placement step for ocean features in a sky-island world, used in place of a height range pinned to the game's sea
 * level (y 63): the feature goes `offset` blocks from the sea's water level (`from: water`, the first block above the
 * water, as the game's sea level is) or from its bed, or the ground on its shore (`from: bed`), at this column. Outside
 * a sea it places nothing; such features can't place anywhere else in this world, which has no other ocean.
 * The pack's datapack swaps it in for the ocean features whose heights are absolute (Dusty Decorations' marine fossils
 * and sea glass, Expanded Delight's salt ore, Beachparty's sand waves, the game's blue ice).
 */
public final class SeaRelativePlacement extends PlacementModifier {
    public static final MapCodec<SeaRelativePlacement> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.validate(s -> s.equals("water") || s.equals("bed") ? com.mojang.serialization.DataResult.success(s)
                    : com.mojang.serialization.DataResult.error(() -> "from must be \"water\" or \"bed\", not \"" + s + "\"")).fieldOf("from").forGetter(p -> p.from),
            IntProvider.CODEC.fieldOf("offset").forGetter(p -> p.offset)
    ).apply(i, SeaRelativePlacement::new));

    /** Set when skyislands registers the type (SkyIslandsMod). */
    static PlacementModifierType<SeaRelativePlacement> TYPE;

    private final String from;
    private final IntProvider offset;

    private SeaRelativePlacement(String from, IntProvider offset) {
        this.from = from;
        this.offset = offset;
    }

    @Override
    public Stream<BlockPos> getPositions(PlacementContext ctx, RandomSource random, BlockPos pos) {
        double[] sea = SeaBiomes.seaAt(ctx.getLevel().getLevel().getChunkSource().randomState(), pos.getX(), pos.getZ());
        if (sea == null) return Stream.empty();
        double base = from.equals("water") ? sea[0] : Math.floor(sea[1]);
        return Stream.of(new BlockPos(pos.getX(), (int) base + offset.sample(random), pos.getZ()));
    }

    @Override
    public PlacementModifierType<?> type() {
        return TYPE;
    }
}
