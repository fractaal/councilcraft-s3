package skyislands.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Irregular Implements (1.12.1, and 1.12.2 too) registers the Water Chest's block entity type with a factory that
 * builds a Nature Chest entity (`SpecialChestBlockEntity.Companion.water` reads `ModBlockEntityTypes.NATURE_CHEST`).
 * The game uses that factory whenever it loads a saved chest, refuses the entity it makes ("Invalid block entity
 * irregular_implements:nature_chest ... got Block{irregular_implements:water_chest}") and drops what it held. So the
 * Water Chest the mod puts in every ocean monument's core room lost its loot table as its chunk was finished, and a
 * Water Chest a player fills loses its contents when its chunk next loads. Placing one went through the block's own
 * factory, which has the right type, so that always worked. Here `water` gets the Water Chest's type.
 */
@Pseudo
@Mixin(targets = "dev.aaronhowser.mods.irregular_implements.block_entity.SpecialChestBlockEntity$Companion", remap = false)
abstract class WaterChestTypeMixin {
    private static final DeferredHolder<?, ?> skyislands$WATER_CHEST =
            DeferredHolder.create(Registries.BLOCK_ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("irregular_implements", "water_chest"));

    @ModifyExpressionValue(method = "water", at = @At(value = "FIELD",
            target = "Ldev/aaronhowser/mods/irregular_implements/registry/ModBlockEntityTypes;NATURE_CHEST:Lnet/neoforged/neoforge/registries/DeferredHolder;"))
    private DeferredHolder<?, ?> skyislands$waterChestType(DeferredHolder<?, ?> nature) {
        return skyislands$WATER_CHEST;
    }
}
