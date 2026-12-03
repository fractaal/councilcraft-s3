package skyislands.mixin;

import dev.compactmods.crafting.data.CCAttachments;
import dev.compactmods.crafting.field.ActiveWorldFields;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Compact Crafting (4.0.1) asks on every block placed or broken whether an active field allows it. It first reads every
 * block within 12 of the change (about 16,000) looking for an active projector, and only then looks at the level's list
 * of fields, which is nearly always empty. Its answer is "allowed" unless a field's bounds hold the change, so here a
 * change that no field holds gets that answer without the search. On 2026-12-03 an Oritech nuke, which posts a break
 * event for each block, spent 86% of a 5 and a half minute freeze in that search.
 */
@Pseudo
@Mixin(targets = "dev.compactmods.crafting.field.FieldHelper", remap = false)
abstract class CompactFieldSearchMixin {
    @Inject(method = "checkBlockPlacement", at = @At("HEAD"), cancellable = true)
    private static void skyislands$noFieldHere(Level level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        Vec3 changed = Vec3.atCenterOf(pos);
        boolean held = ((IAttachmentHolder) level).getExistingData(CCAttachments.ACTIVE_FIELDS).stream()
                .flatMap(ActiveWorldFields::getFields)
                .anyMatch(field -> field.getBounds().contains(changed));
        if (!held) cir.setReturnValue(true);
    }
}
