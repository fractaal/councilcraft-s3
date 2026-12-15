package frametweaks.mixin;

import com.hrznstudio.emojiful.api.Emoji;
import com.hrznstudio.emojiful.render.EmojiFontHelper;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import frametweaks.Shortcode;
import java.util.ArrayList;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = EmojiFontHelper.class, remap = false)
abstract class EmojiFontHelperMixin {
    // On a text cache miss the original runs ~2,000 regexes, even on changing
    // numeric debug lines. Stripping formatting and replacing matches never adds ':'.
    @ModifyExpressionValue(method = "getEmojiFormattedString", at = @At(value = "FIELD",
            target = "Lcom/hrznstudio/emojiful/Constants;EMOJI_LIST:Ljava/util/List;"))
    private static List<Emoji> frametweaks$candidates(List<Emoji> all, String text) {
        if (text.indexOf(':') != text.lastIndexOf(':')) return all;
        List<Emoji> candidates = new ArrayList<>();
        for (Emoji emoji : all) {
            if (!((Shortcode) emoji).frametweaks$requiresColons()) candidates.add(emoji);
        }
        return candidates;
    }
}
