package framelab;

import com.hrznstudio.emojiful.Constants;
import com.hrznstudio.emojiful.api.Emoji;
import com.hrznstudio.emojiful.render.EmojiFontHelper;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import it.hurts.sskirillss.relics.init.RelicsItems;
import it.hurts.sskirillss.relics.relic_containers.CuriosRelicContainer;
import it.hurts.sskirillss.relics.relic_containers.InventoryRelicContainer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.rosemarythyme.simplymore.registry.StatusEffectRegistry;
import top.theillusivec4.curios.api.CuriosApi;

@Mod(value = "framelab", dist = Dist.CLIENT)
public final class FrameLab {
    private int ticks;
    private boolean started, done;
    private final List<String> sounds = new ArrayList<>();

    private static void log(String message) {
        org.apache.logging.log4j.LogManager.getLogger("FrameLab").info(message);
        try {
            java.nio.file.Files.writeString(java.nio.file.Path.of("frame-lab.log"),
                    message + System.lineSeparator(), java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.APPEND);
        } catch (java.io.IOException error) {
            throw new java.io.UncheckedIOException(error);
        }
    }

    private static void check(boolean ok, String message) {
        if (!ok)
            throw new AssertionError(message);
    }

    public FrameLab() {
        if (Boolean.getBoolean("frame.lab")) {
            NeoForge.EVENT_BUS.addListener(this::tick);
            NeoForge.EVENT_BUS.addListener(this::sound);
        }
    }

    private void sound(PlaySoundEvent event) {
        sounds.add(event.getOriginalSound().getLocation().toString());
    }

    private void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (done || mc.getOverlay() != null)
            return;
        try {
            if (!started && mc.screen != null && mc.level == null && ++ticks >= 40) {
                started = true;
                ticks = 0;
                log("FRAME_LAB starting");
                check(StatusEffectRegistry.getReference(StatusEffectRegistry.DAZZLED)
                                == BuiltInRegistries.MOB_EFFECT
                                        .getHolder(StatusEffectRegistry.DAZZLED.getId())
                                        .orElseThrow(),
                        "holder");
                check(StatusEffectRegistry.getReference(StatusEffectRegistry.DAZZLED)
                                != StatusEffectRegistry.getReference(StatusEffectRegistry.STUN),
                        "effects aliased");
                testText();
                if (Boolean.getBoolean("frame.textOnly")) {
                    done = true;
                    mc.stop();
                    return;
                }
                String name = "FrameLab-" + System.currentTimeMillis();
                var settings = new LevelSettings(name, GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
                        new GameRules(), WorldDataConfiguration.DEFAULT);
                mc.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(17, false, false),
                        r
                        -> r.registryOrThrow(Registries.WORLD_PRESET)
                                .getOrThrow(WorldPresets.FLAT)
                                .createWorldDimensions(),
                        mc.screen);
            } else if (started && mc.isSingleplayer() && mc.player != null && mc.level != null
                    && ++ticks > 40) {
                done = true;
                check(mc.getSingleplayerServer().getWorldData().getLevelName().startsWith("FrameLab-"),
                        "wrong world");
                testInventory(mc);
                log("FRAME_LAB inventory changes visible immediately");
                var server = mc.getSingleplayerServer();
                boolean serverPickup =
                        server.submit(()
                                              -> immersive_melodies.util.EntityEquiper.canPickUp(
                                                      new net.minecraft.world.entity.monster.Zombie(
                                                              server.overworld())))
                                .join();
                check(serverPickup, "integrated server should still allow zombie instrument pickup");
                var zombie = new net.minecraft.world.entity.monster.Zombie(mc.level);
                check(immersive_melodies.util.EntityEquiper.canPickUp(zombie)
                                == Boolean.getBoolean("frame.baseline"),
                        "unexpected client pickup check");
                log("FRAME_LAB pickup client and server checks OK");
                if (Boolean.getBoolean("frame.baseline")) {
                    testBoiler(mc, 8);
                } else {
                    var limit = frametweaks.FrameTweaks.LIMIT_HISSES;
                    boolean original = limit.get();
                    try {
                        testBoiler(mc, original ? 2 : 8);
                        limit.set(!original);
                        testBoiler(mc, original ? 8 : 2);
                    } finally {
                        limit.set(original);
                    }
                }
                log("FRAME_LAB PASS");
                mc.stop();
            }
        } catch (Throwable t) {
            done = true;
            log("FRAME_LAB FAIL " + t);
            org.apache.logging.log4j.LogManager.getLogger("FrameLab").error("Test failed", t);
            mc.stop();
        }
    }

    private void testText() {
        log("FRAME_LAB emojis " + Constants.EMOJI_LIST.size());
        var test = new Emoji();
        test.strings.addAll(List.of(":frame_lab:", "labalias"));
        Constants.EMOJI_LIST.add(test);
        try {
            for (String s : List.of("labalias", "x: labalias", ":FRAME_LAB:", "§a:frame_lab:")) {
                check(EmojiFontHelper.getEmojiFormattedString(s).getRight().containsValue(test), s);
            }
            var alias = new Emoji();
            alias.strings.add(":lab_123:");
            Constants.EMOJI_LIST.add(alias);
            try {
                check(EmojiFontHelper.getEmojiFormattedString(":LAB_123:").getRight().containsValue(alias),
                        "simple shortcode");
            } finally {
                Constants.EMOJI_LIST.remove(alias);
            }
            for (int i = 0; i < 400; i++) EmojiFontHelper.getEmojiFormattedString("D: " + i);
            long begin = System.nanoTime();
            for (int i = 0; i < 1500; i++) {
                String input = "FPS: " + i;
                check(EmojiFontHelper.getEmojiFormattedString(input).getLeft().equals(input),
                        "plain text changed");
            }
            log("FRAME_LAB 1500 changing lines ns " + (System.nanoTime() - begin));
        } finally {
            Constants.EMOJI_LIST.remove(test);
        }
    }

    private void testInventory(Minecraft mc) {
        var player = mc.player;
        var inv = player.getInventory();
        var slots = new InventoryRelicContainer();
        var mantle = new ItemStack(RelicsItems.GLITCHY_MANTLE.get());
        var old = inv.getItem(12);
        inv.setItem(12, mantle);
        check(slots.gatherRelics().apply(player).contains(mantle), "missing mantle");
        check(slots.gatherRelicReferences().apply(player).stream().anyMatch(
                      r -> r.getStack(player) == mantle),
                "missing reference");
        inv.setItem(12, old);
        check(!slots.gatherRelics().apply(player).contains(mantle), "stale result");
        var handler = CuriosApi.getCuriosInventory(player)
                              .orElseThrow()
                              .getCurios()
                              .values()
                              .stream()
                              .map(h -> h.getStacks())
                              .filter(h -> h.getSlots() > 0)
                              .findFirst()
                              .orElseThrow();
        var curio = new CuriosRelicContainer();
        var before = handler.getStackInSlot(0);
        handler.setStackInSlot(0, mantle);
        check(curio.gatherRelics().apply(player).contains(mantle), "missing curio");
        handler.setStackInSlot(0, before);
        check(!curio.gatherRelics().apply(player).contains(mantle), "stale curio");
        var inheritedSlots = new InventoryRelicContainer() {};
        var inheritedCurio = new CuriosRelicContainer() {};
        for (int i = 0; i < 8; i++) {
            var a = i % 2 == 0 ? inheritedSlots : slots;
            var b = i % 2 == 0 ? inheritedCurio : curio;
            long start = System.nanoTime();
            int total = 0;
            for (int j = 0; j < 20000; j++) {
                total += a.gatherRelics().apply(player).size();
                total += b.gatherRelics().apply(player).size();
            }
            log("FRAME_LAB 20k inventory+curios " + (i % 2 == 0 ? "inherited" : "exact") + " scans ns "
                    + (System.nanoTime() - start) + " found " + total);
        }
        log("FRAME_LAB inventory OK");
    }

    private void testBoiler(Minecraft mc, int count) {
        var pos = mc.player.blockPosition();
        var tank = (FluidTankBlockEntity) AllBlocks.FLUID_TANK.get().newBlockEntity(
                pos, AllBlocks.FLUID_TANK.getDefaultState());
        tank.setLevel(mc.level);
        tank.boiler.attachedEngines = 4;
        for (var side : List.of(Direction.WEST, Direction.EAST))
            for (int i = 0; i < 4; i++) tank.boiler.queueSoundOnSide(pos.above(i), side);
        sounds.clear();
        tank.boiler.tick(tank);
        check(sounds.isEmpty(), "burst too early");
        tank.boiler.tick(tank);
        log("FRAME_LAB boiler " + sounds);

        check(Collections.frequency(sounds, "minecraft:block.candle.extinguish") == count,
                "wrong hiss count");
        check(sounds.size() == count * 2, "wrong pair count");
    }
}
