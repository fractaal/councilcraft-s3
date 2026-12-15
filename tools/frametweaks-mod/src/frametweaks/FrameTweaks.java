package frametweaks;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.ModConfigSpec;

@Mod(value = "frametweaks", dist = Dist.CLIENT)
public final class FrameTweaks {
    private static final ModConfigSpec.Builder CONFIG = new ModConfigSpec.Builder();
    public static final ModConfigSpec.BooleanValue LIMIT_HISSES = CONFIG
            .comment("Play at most one pair of hisses per Create boiler side per burst.",
                    "Turn off to restore Create's four. Rejoin the world after changing this.")
            .define("limitBoilerHisses", true);

    public FrameTweaks(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, CONFIG.build());
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
