package frametweaks.mixin;

import it.hurts.sskirillss.relics.api.relic_containers.SlottedRelicContainer;
import it.hurts.sskirillss.relics.api.relics.IRelicItem;
import it.hurts.sskirillss.relics.relic_containers.CuriosRelicContainer;
import it.hurts.sskirillss.relics.relic_containers.InventoryRelicContainer;
import java.util.function.Consumer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.api.CuriosApi;

@Mixin(value = SlottedRelicContainer.class, remap = false)
abstract class RelicSlotsMixin {
    // Collision checks need stacks only. Avoid creating a reference for every slot.
    // Leave custom subclasses and gatherRelicReferences on their original paths.
    @Inject(method = "visitRelics", at = @At("HEAD"), cancellable = true)
    private void frametweaks$stacks(LivingEntity entity, Consumer<ItemStack> visit, CallbackInfo ci) {
        Class<?> type = getClass();
        if (type == InventoryRelicContainer.class) {
            if (entity instanceof Player player) {
                var inventory = player.getInventory();
                for (int slot = 0, end = inventory.getContainerSize(); slot < end; slot++) {
                    ItemStack stack = inventory.getItem(slot);
                    if (stack.getItem() instanceof IRelicItem) visit.accept(stack);
                }
            }
        } else if (type == CuriosRelicContainer.class) {
            CuriosApi.getCuriosInventory(entity).ifPresent(inv -> inv.getCurios().forEach((id, handler) -> {
                var stacks = handler.getStacks();
                for (int slot = 0, end = stacks.getSlots(); slot < end; slot++) {
                    ItemStack stack = stacks.getStackInSlot(slot);
                    if (stack.getItem() instanceof IRelicItem) visit.accept(stack);
                }
            }));
        } else return;
        ci.cancel();
    }
}
