package com.jvprz.spectrobesreforged.common.gametest.wiki;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.block.entity.ExcavationTableBlockEntity;
import com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationPuzzle;
import com.jvprz.spectrobesreforged.common.feature.prizmod.PrizmodSync;
import com.jvprz.spectrobesreforged.common.feature.prizmod.logic.SpectrobeManager;
import com.jvprz.spectrobesreforged.common.network.C2STriggerSpectrobeRangeScan;
import com.jvprz.spectrobesreforged.common.registry.ModAttachments;
import com.jvprz.spectrobesreforged.common.registry.ModBlocks;
import com.jvprz.spectrobesreforged.common.registry.ModItems;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Development-only screenshot tour for the wiki. Runs only when the client starts with the system property
 * {@code spectrobes.wikiShots} set (see build.gradle): it creates a fresh world, builds each scene with commands,
 * saves screenshots under {@code screenshots/wiki-*.png} and closes the game. Lives in the gametest package, so it
 * is never part of the released jar.
 */
@EventBusSubscriber(modid = SpectrobesReforged.MODID, value = Dist.CLIENT)
public final class WikiScreenshotTour {

    private static final boolean ENABLED = !System.getProperty("spectrobes.wikiShots", "").isBlank();
    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static boolean started, worldRequested;
    private static int wait, worldTicks;
    private static BlockPos origin, tablePos;

    private record Step(int ticks, Runnable action) {}

    private WikiScreenshotTour() {}

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    private static void command(String text) {
        mc().player.connection.sendCommand(text);
    }

    private static void then(int ticks, Runnable action) {
        STEPS.add(new Step(ticks, action));
    }

    /** Clears chat, toasts and tooltips, then grabs the screen a couple of ticks later. */
    private static void shot(String name) {
        var mc = mc();
        mc.gui.getChat().clearMessages(false);
        mc.getToasts().clear();
        try {
            for (var field : new String[] { "xpos", "ypos" }) {
                var f = net.minecraft.client.MouseHandler.class.getDeclaredField(field);
                f.setAccessible(true);
                f.setDouble(mc.mouseHandler, 0);
            }
        } catch (ReflectiveOperationException e) {
            SpectrobesReforged.LOGGER.warn("[wiki shots] could not move the pointer", e);
        }
        STEPS.addFirst(new Step(2, () -> Screenshot.grab(mc.gameDirectory, "wiki-" + name + ".png", mc.getMainRenderTarget(), message ->
            SpectrobesReforged.LOGGER.info("[wiki shots] {}", message.getString())
        )));
    }

    private static void flyHere() {
        mc().player.getAbilities().flying = true;
        mc().player.onUpdateAbilities();
    }

    /** Moves the player to the nearest plains: flat, open ground for the stages. */
    private static void goToPlains() {
        var server = mc().getSingleplayerServer();
        var id = mc().player.getUUID();
        server.execute(() -> {
            var player = server.getPlayerList().getPlayer(id);
            var level = player.serverLevel();
            var found = level.findClosestBiome3d(b -> b.is(net.minecraft.world.level.biome.Biomes.PLAINS), player.blockPosition(), 6400, 32, 64);
            if (found == null) return;
            var pos = found.getFirst();
            level.getChunk(pos);
            int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
            player.teleportTo(level, pos.getX() + .5, y, pos.getZ() + .5, 0, 0);
        });
    }

    private static void summon(int x, int z, String species, boolean still) {
        command("summon spectrobesreforged:spectrobe " + at(x, 0, z) + " {SpeciesKey:\"" + species + "\"" + (still ? ",NoAI:1b,Rotation:[0f,0f]" : "") + "}");
    }

    private static String at(int x, int y, int z) {
        return (origin.getX() + x) + " " + (origin.getY() + y) + " " + (origin.getZ() + z);
    }

    /** A flat stage of grass over stone, cleared above, centered {@code dx} blocks east of the origin. */
    private static void stage(int dx) {
        int r = 30;
        command("fill " + at(dx - r, -8, -r) + " " + at(dx + r, -2, r) + " minecraft:stone");
        command("fill " + at(dx - r, -1, -r) + " " + at(dx + r, -1, r) + " minecraft:grass_block");
        for (int y = 0; y < 28; y += 7) command("fill " + at(dx - r, y, -r) + " " + at(dx + r, y + 6, r) + " minecraft:air");
        command("fillbiome " + at(dx - r, -10, -r) + " " + at(dx + r, 30, r) + " minecraft:plains");
    }

    private static void camera(int x, int y, int z, int lookX, int lookY, int lookZ) {
        command("tp @s " + at(x, y, z) + " facing " + at(lookX, lookY, lookZ));
    }

    private static void use(BlockPos pos) {
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        mc().gameMode.useItemOn(mc().player, InteractionHand.MAIN_HAND, hit);
    }

    /** Presses the button of the open screen whose label uses {@code key}. */
    private static void press(String key) {
        if (mc().screen == null) return;
        for (var child : mc().screen.children())
            if (child instanceof AbstractWidget widget && widget.getMessage().getContents() instanceof TranslatableContents t && t.getKey().equals(key)) {
                widget.onClick(widget.getX() + 1, widget.getY() + 1);
                return;
            }
        SpectrobesReforged.LOGGER.warn("[wiki shots] no button {}", key);
    }

    private static void hideHud(boolean hide) {
        mc().options.hideGui = hide;
    }

    private static void plan() {
        then(0, () -> {
            origin = mc().player.blockPosition();
            hideHud(true);
            command("gamerule sendCommandFeedback false");
            command("gamerule announceAdvancements false");
            command("gamerule doDaylightCycle false");
            command("gamerule doWeatherCycle false");
            command("time set 6000");
            command("weather clear");
            command("kill @e[type=!minecraft:player]");
            command("gamemode spectator");
        });
        // A line-up of species facing the camera.
        then(20, () -> {
            String[] species = { "komainu", "spiko", "vilar", "segu", "inkana", "nagu", "zoza", "dongor" };
            for (int i = 0; i < species.length; i++) summon(-7 + i * 2, 0, species[i], true);
            camera(0, 2, 8, 0, 0, 0);
        });
        then(40, () -> shot("species"));
        // The three flyers hovering.
        then(10, () -> {
            String[] flyers = { "aoi", "kubaku", "shakin" };
            for (int i = 0; i < flyers.length; i++) summon(40 - 2 + i * 2, 0, flyers[i], false);
            camera(40, 2, 6, 40, 1, 0);
        });
        then(90, () -> shot("flying"));
        // A vortex (spectators are not chased).
        then(10, () -> {
            command("summon spectrobesreforged:krawl_vortex " + at(80, 0, -4));
            camera(80, 2, 5, 80, 1, -4);
        });
        then(40, () -> shot("vortex"));
        // The same vortex at night, where its glowing rims and ground ring carry it.
        then(5, () -> command("time set 18000"));
        then(20, () -> shot("vortex-night"));
        then(5, () -> command("time set 6000"));
        // Next to a Komainu, to compare pixel size and scale with the creatures.
        then(5, () -> summon(82, -3, "komainu", true));
        then(40, () -> shot("vortex-scale"));
        // Companion, HUD and scan, with buried ores to find.
        then(5, () -> {
            command("kill @e[type=spectrobesreforged:krawl_vortex]");
            command("gamemode creative");
            for (int i = 0; i < 6; i++)
                command("setblock " + at(120 - 4 + i * 2, -4, 2 - i) + " spectrobesreforged:" + (i % 2 == 0 ? "corona_fossil_ore" : "b_mineral_ore"));
            command("givespectrobe komainu");
            command("item replace entity @s hotbar.0 with spectrobesreforged:white_prizmod");
        });
        then(20, () -> {
            flyHere();
            mc().player.getInventory().selected = 8;
            var server = mc().getSingleplayerServer();
            var id = mc().player.getUUID();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(id);
                var data = player.getData(ModAttachments.PRIZMOD.get());
                if (data.getBabySlot().isEmpty() && !data.getBox().isEmpty()) {
                    var entry = data.removeBoxAt(data.getBox().size() - 1);
                    data.setBabySlot(entry);
                    data.recordDiscoveries();
                    PrizmodSync.sync(player, data);
                    SpectrobeManager.recoverBaby(player, entry);
                }
            });
            camera(120, 3, 6, 120, 0, 0);
        });
        then(100, () -> {
            flyHere();
            hideHud(false);
            camera(120, 3, 6, 120, 0, 0);
        });
        then(20, () -> PacketDistributor.sendToServer(new C2STriggerSpectrobeRangeScan()));
        then(30, () -> shot("scan"));
        // The excavation table part-way through a dig, to show its interface (dev check, not used by the wiki).
        then(5, () -> {
            var server = mc().getSingleplayerServer();
            var id = mc().player.getUUID();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(id);
                tablePos = player.blockPosition().relative(player.getDirection(), 2);
                player.serverLevel().setBlockAndUpdate(tablePos,
                    ModBlocks.EXCAVATION_TABLE.get().defaultBlockState());
                if (player.serverLevel().getBlockEntity(tablePos)
                        instanceof ExcavationTableBlockEntity table
                        && table.claim(player)) {
                    table.setItem(0, new net.minecraft.world.item.ItemStack(
                        ModItems.RAW_CORONA_FOSSIL.get()));
                    table.insertedBy(player);
                    player.openMenu(table);
                }
            });
        });
        then(20, () -> {
            if (mc().screen != null) mc().screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_I, 0, 0);
        });
        for (int i = 0; i < 60; i++) {
            int step = i;
            then(3, () -> {
                var server = mc().getSingleplayerServer();
                var id = mc().player.getUUID();
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(id);
                    if (tablePos != null && player.serverLevel().getBlockEntity(tablePos)
                            instanceof ExcavationTableBlockEntity table) {
                        // Break the cover layers first, then drill a band across the board.
                        int tool = step < 8 ? ExcavationPuzzle.TAP
                            : ExcavationPuzzle.HEAVY;
                        table.work(player, 6 + (step * 7) % 40, 8 + (step / 6) % 16, tool);
                    }
                });
            });
        }
        then(20, () -> shot("excavation-ui"));
        // Prism cubes: a row of placed cubes, then their effects in the HUD and the inventory.
        then(10, () -> {
            mc().setScreen(null);
            hideHud(false);
            var p = mc().player.blockPosition();
            String[] cubes = { "kappa", "lambda", "nu", "pi", "delta", "tau", "upsilon", "eta" };
            for (int i = 0; i < cubes.length; i++)
                command("setblock " + (p.getX() - 4 + i) + " " + p.getY() + " " + (p.getZ() + 3) + " spectrobesreforged:cube_" + cubes[i]);
            command("tp @s " + (p.getX() + .5) + " " + (p.getY() + 1) + " " + (p.getZ() - 1.5) + " facing " + (p.getX() + .5) + " " + p.getY() + " " + (p.getZ() + 3));
        });
        then(110, () -> shot("cubes"));
        then(10, () -> mc().setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc().player)));
        then(20, () -> shot("cubes-effects"));
        then(40, () -> mc().stop());
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (!ENABLED) return;
        var mc = mc();
        if (mc.level == null || mc.player == null) {
            if (!worldRequested && mc.screen instanceof TitleScreen) {
                worldRequested = true;
                var settings = new LevelSettings("WikiShots", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
                mc.createWorldOpenFlows().createFreshLevel(
                    "WikiShots-" + System.currentTimeMillis(),
                    settings,
                    new WorldOptions(20261223L, false, false),
                    registries -> {
                        // Superflat plains with deep stone, so buried ores and dug sites fit.
                        var flat = net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings.getDefault(
                            registries.lookupOrThrow(Registries.BIOME),
                            registries.lookupOrThrow(Registries.STRUCTURE_SET),
                            registries.lookupOrThrow(Registries.PLACED_FEATURE)
                        ).withBiomeAndLayers(
                            java.util.List.of(
                                new net.minecraft.world.level.levelgen.flat.FlatLayerInfo(1, net.minecraft.world.level.block.Blocks.BEDROCK),
                                new net.minecraft.world.level.levelgen.flat.FlatLayerInfo(30, net.minecraft.world.level.block.Blocks.STONE),
                                new net.minecraft.world.level.levelgen.flat.FlatLayerInfo(3, net.minecraft.world.level.block.Blocks.DIRT),
                                new net.minecraft.world.level.levelgen.flat.FlatLayerInfo(1, net.minecraft.world.level.block.Blocks.GRASS_BLOCK)
                            ),
                            java.util.Optional.empty(),
                            registries.lookupOrThrow(Registries.BIOME).getOrThrow(net.minecraft.world.level.biome.Biomes.PLAINS)
                        );
                        return registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions()
                            .replaceOverworldGenerator(registries, new net.minecraft.world.level.levelgen.FlatLevelSource(flat));
                    },
                    mc.screen
                );
            }
            return;
        }
        if (++worldTicks < 100) return;
        if (!started) {
            started = true;
            plan();
        }
        if (wait > 0) {
            wait--;
            return;
        }
        var step = STEPS.poll();
        if (step == null) return;
        try {
            step.action().run();
        } catch (RuntimeException e) {
            SpectrobesReforged.LOGGER.error("[wiki shots] step failed", e);
        }
        var next = STEPS.peek();
        wait = next == null ? 0 : next.ticks();
    }
}
