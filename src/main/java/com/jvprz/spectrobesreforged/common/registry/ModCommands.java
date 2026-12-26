package com.jvprz.spectrobesreforged.common.registry;

import com.jvprz.spectrobesreforged.common.feature.prizmod.data.PrizmodData;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.SpectrobeEntry;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeSpecies;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.SpectrobeSpeciesRegistry;
import com.jvprz.spectrobesreforged.common.network.ModSnapshotSender;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class ModCommands {

    private ModCommands() {}

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_SPECIES = (ctx, builder) ->
        SharedSuggestionProvider.suggest(SpectrobeSpeciesRegistry.keys(), builder);

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_KRAWL = (ctx, builder) ->
        SharedSuggestionProvider.suggest(java.util.List.of("blovant", "viblova", "blova"), builder);

    private static com.mojang.brigadier.builder.ArgumentBuilder<CommandSourceStack, ?> give(
        com.mojang.brigadier.builder.ArgumentBuilder<CommandSourceStack, ?> node
    ) {
        return node.requires(cs -> cs.hasPermission(2)).then(
            Commands.argument("species", StringArgumentType.word())
                .suggests(SUGGEST_SPECIES)
                .executes(ctx -> giveSpectrobe(ctx.getSource(), StringArgumentType.getString(ctx, "species"), 0))
                .then(
                    Commands.argument("color", IntegerArgumentType.integer(0, 2)).executes(ctx ->
                        giveSpectrobe(ctx.getSource(), StringArgumentType.getString(ctx, "species"),
                            IntegerArgumentType.getInteger(ctx, "color")))
                )
        );
    }

    private static com.mojang.brigadier.builder.ArgumentBuilder<CommandSourceStack, ?> heal(
        com.mojang.brigadier.builder.ArgumentBuilder<CommandSourceStack, ?> node
    ) {
        return node.requires(cs -> cs.hasPermission(2)).executes(ctx -> healTeam(ctx.getSource()));
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        // Everything lives under /spectrobes; info is open to every player so it can go in bug reports.
        dispatcher.register(
            Commands.literal("spectrobes")
                .then(give(Commands.literal("give")))
                .then(heal(Commands.literal("heal")))
                .then(Commands.literal("info").executes(ctx -> com.jvprz.spectrobesreforged.common.feature.prizmod.CompanionReport.send(ctx.getSource())))
                .then(
                    Commands.literal("locate")
                        .requires(cs -> cs.hasPermission(2))
                        .then(Commands.literal("ruins").executes(ctx ->
                            locateSite(ctx.getSource(), com.jvprz.spectrobesreforged.common.worldgen.FossilSiteLocator.Kind.RUINS)))
                        .then(Commands.literal("crater").executes(ctx ->
                            locateSite(ctx.getSource(), com.jvprz.spectrobesreforged.common.worldgen.FossilSiteLocator.Kind.CRATER)))
                )
                .then(
                    Commands.literal("vortex")
                        .requires(cs -> cs.hasPermission(2))
                        .then(
                            Commands.literal("spawn")
                                .executes(ctx -> spawnVortex(ctx.getSource(), ""))
                                .then(
                                    Commands.argument("krawl", StringArgumentType.word())
                                        .suggests(SUGGEST_KRAWL)
                                        .executes(ctx -> spawnVortex(ctx.getSource(), StringArgumentType.getString(ctx, "krawl")))
                                )
                        )
                        .then(
                            Commands.literal("clear")
                                .executes(ctx -> clearVortices(ctx.getSource(), 64))
                                .then(
                                    Commands.argument("radius", IntegerArgumentType.integer(1, 512)).executes(ctx ->
                                        clearVortices(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "radius")))
                                )
                        )
                )
        );
        // Shortcuts kept from earlier versions.
        dispatcher.register((com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack>) give(Commands.literal("givespectrobe")));
        dispatcher.register((com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack>) heal(Commands.literal("spectrobehealth")));
    }

    private static int healTeam(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        PrizmodData data = player.getData(ModAttachments.PRIZMOD.get());
        data.healEquippedFull();
        source.sendSuccess(
            () -> Component.translatable("message.spectrobesreforged.team_healed").withStyle(ChatFormatting.GREEN),
            false
        );
        ModSnapshotSender.sendSnapshot(player, data);
        return 1;
    }

    private static int spawnVortex(CommandSourceStack source, String krawl) {
        var level = source.getLevel();
        if (!krawl.isEmpty() && !com.jvprz.spectrobesreforged.common.feature.vortex.VortexRules.supported(krawl)) {
            source.sendFailure(Component.translatable("message.spectrobesreforged.vortex_command.unknown", krawl));
            return 0;
        }
        var vortex = ModEntities.KRAWL_VORTEX.get().create(level);
        if (vortex == null) return 0;
        // Six blocks ahead of the caller, on the ground, so it does not start a raid on contact right away.
        var look = net.minecraft.world.phys.Vec3.directionFromRotation(0, source.getRotation().y);
        var ahead = source.getPosition().add(look.scale(6));
        int x = net.minecraft.util.Mth.floor(ahead.x), z = net.minecraft.util.Mth.floor(ahead.z);
        int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        vortex.moveTo(x + .5, y, z + .5, 0, 0);
        if (!krawl.isEmpty()) vortex.setKrawlKey(krawl);
        if (!level.addFreshEntity(vortex)) return 0;
        source.sendSuccess(() -> Component.translatable("message.spectrobesreforged.vortex_command.spawned", x, y, z), true);
        return 1;
    }

    private static int clearVortices(CommandSourceStack source, int radius) {
        var center = source.getPosition();
        var box = new net.minecraft.world.phys.AABB(center, center).inflate(radius);
        var vortices = source.getLevel().getEntitiesOfClass(
            com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlVortexEntity.class, box,
            vortex -> vortex.position().distanceToSqr(center) <= (double) radius * radius);
        // Discarding a vortex mid-raid cancels the raid and removes its Krawl, as when it collapses.
        vortices.forEach(net.minecraft.world.entity.Entity::discard);
        int count = vortices.size();
        source.sendSuccess(() -> Component.translatable("message.spectrobesreforged.vortex_command.cleared", count, radius), true);
        return count;
    }

    /** Search radius of /spectrobes locate, in chunks (about 1600 blocks). */
    private static final int LOCATE_RADIUS_CHUNKS = 100;

    private static int locateSite(CommandSourceStack source, com.jvprz.spectrobesreforged.common.worldgen.FossilSiteLocator.Kind kind) {
        var from = net.minecraft.core.BlockPos.containing(source.getPosition());
        var name = Component.translatable("message.spectrobesreforged.locate." + kind.key());
        var found = com.jvprz.spectrobesreforged.common.worldgen.FossilSiteLocator.find(source.getLevel(), from, kind, LOCATE_RADIUS_CHUNKS);
        if (found.isEmpty()) {
            source.sendFailure(Component.translatable("message.spectrobesreforged.locate.none", name, LOCATE_RADIUS_CHUNKS * 16));
            return 0;
        }
        var pos = found.get().pos();
        int distance = net.minecraft.util.Mth.floor(Math.sqrt(from.distToCenterSqr(pos.getX() + .5, from.getY() + .5, pos.getZ() + .5)));
        Component coords = net.minecraft.network.chat.ComponentUtils.wrapInSquareBrackets(
            Component.translatable("chat.coordinates", pos.getX(), pos.getY(), pos.getZ())
        ).withStyle(style -> style
            .withColor(ChatFormatting.GREEN)
            .withClickEvent(new net.minecraft.network.chat.ClickEvent(
                net.minecraft.network.chat.ClickEvent.Action.SUGGEST_COMMAND,
                "/tp @s " + pos.getX() + " " + pos.getY() + " " + pos.getZ()))
            .withHoverEvent(new net.minecraft.network.chat.HoverEvent(
                net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.translatable("chat.coordinates.tooltip"))));
        boolean confirmed = found.get().confirmed();
        source.sendSuccess(() -> Component.translatable(
            confirmed ? "message.spectrobesreforged.locate.found" : "message.spectrobesreforged.locate.predicted",
            name, coords, distance), false);
        return distance;
    }

    private static int giveSpectrobe(CommandSourceStack source, String speciesRaw, int color) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;

        String speciesKey = speciesRaw == null ? "" : speciesRaw.trim().toLowerCase(java.util.Locale.ROOT);
        SpectrobeSpecies species = SpectrobeSpeciesRegistry.getByKey(speciesKey);

        if (species == null) {
            source.sendFailure(Component.translatable("message.spectrobesreforged.unknown_species", speciesKey));
            return 0;
        }

        PrizmodData data = player.getData(ModAttachments.PRIZMOD.get());
        UUID id = UUID.randomUUID();

        String stage = species.initialStage().name();
        int level = 1;

        int hp = species.stats().hp().base();
        int atk = species.stats().attack().base();
        int def = species.stats().defense().base();

        SpectrobeEntry entry = new SpectrobeEntry(
            id,
            species.key(),
            color,
            stage,
            level,
            hp,
            hp,
            atk,
            def,
            0, // mineralsFed
            0, // mineralHpBonus
            0, // mineralAtkBonus
            0 // mineralDefBonus
        );

        data.addToBox(entry);

        source.sendSuccess(
            () ->
                Component.translatable(
                    "message.spectrobesreforged.received",
                    Component.translatable("spectrobesreforged.spectrobe." + entry.species())
                ).withStyle(ChatFormatting.GREEN),
            false
        );

        source.sendSuccess(
            () ->
                Component.translatable("message.spectrobesreforged.code", entry.id().toString()).withStyle(
                    ChatFormatting.DARK_GRAY
                ),
            false
        );

        ModSnapshotSender.sendSnapshot(player, data);
        return 1;
    }
}
