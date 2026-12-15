package frametweaks.mixin;

import com.hrznstudio.emojiful.api.Emoji;
import frametweaks.Shortcode;
import java.util.regex.Pattern;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = Emoji.class, remap = false)
abstract class EmojiMixin implements Shortcode {
    @Shadow public abstract Pattern getRegex();
    @Unique private volatile Boolean frametweaks$colonPair;

    // Emojiful compiles each emoji's pattern once. New entries on reload get a fresh flag.
    @Override
    public boolean frametweaks$requiresColons() {
        Boolean result = frametweaks$colonPair;
        if (result == null) frametweaks$colonPair = result = Shortcode.requiresColons(getRegex());
        return result;
    }
}
