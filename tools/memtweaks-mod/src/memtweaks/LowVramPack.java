package memtweaks;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.Options;
import net.minecraft.server.packs.repository.PackRepository;
import net.neoforged.fml.loading.FMLPaths;

/**
 * Turns the pack's "CouncilCraft Low VRAM" resource pack on once for each game, at the first launch that has it, and
 * never again: a player who turns it off in Options > Resource Packs keeps it off. The marker file records that it
 * was done. Until the options file has been saved with the pack in it, no marker is written, so a failure retries.
 */
public final class LowVramPack {
    private static final String ID = "file/CouncilCraft Low VRAM.zip";

    private LowVramPack() {}

    /** Called as the game applies the options' resource pack list at startup. */
    public static void turnOnOnce(Options options, List<String> selected, PackRepository repository) {
        Path marker = FMLPaths.GAMEDIR.get().resolve("memtweaks").resolve("low-vram-pack-turned-on");
        if (Files.exists(marker) || repository.getPack(ID) == null) return;
        try {
            if (!selected.contains(ID)) selected.add(ID);
            options.save();
            Files.createDirectories(marker.getParent());
            Files.writeString(marker, "Memory Tweaks turned the Low VRAM resource pack on once; it won't again.\n");
            MemTweaks.logLowVramPack();
        } catch (IOException | RuntimeException e) {
            MemTweaks.warnLowVramPack(e);
        }
    }
}
