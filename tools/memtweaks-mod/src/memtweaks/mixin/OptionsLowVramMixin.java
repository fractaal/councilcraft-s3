package memtweaks.mixin;

import java.util.List;
import memtweaks.LowVramPack;
import net.minecraft.client.Options;
import net.minecraft.server.packs.repository.PackRepository;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** See {@link LowVramPack}. */
@Mixin(Options.class)
public abstract class OptionsLowVramMixin {
    @Shadow public List<String> resourcePacks;

    @Inject(method = "loadSelectedResourcePacks", at = @At("HEAD"), require = 0)
    private void memtweaks$lowVramOnce(PackRepository repository, CallbackInfo ci) {
        LowVramPack.turnOnOnce((Options) (Object) this, this.resourcePacks, repository);
    }
}
