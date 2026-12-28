package com.jvprz.spectrobesreforged.common.registry;

import com.jvprz.spectrobesreforged.common.feature.prizmod.PrizmodBackups;
import com.jvprz.spectrobesreforged.common.feature.prizmod.PrizmodSync;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.PrizmodData;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.SpectrobeEntry;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeSpecies;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.SpectrobeSpeciesRegistry;
import com.jvprz.spectrobesreforged.common.feature.vortex.VortexEncounters;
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
import net.minecraft.commands.arguments.EntityArgument;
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
                .then(raid(Commands.literal("raid")))
                .then(prizmod(Commands.literal("prizmod")))
        );
        // Shortcuts kept from earlier versions.
        dispatcher.register((com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack>) give(Commands.literal("givespectrobe")));
        dispatcher.register((com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack>) heal(Commands.literal("spectrobehealth")));
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> raid(
        com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> node
    ) {
        return node.requires(cs -> cs.hasPermission(2))
            .then(Commands.literal("list").executes(ctx -> listRaids(ctx.getSource())))
            .then(Commands.literal("cancel").then(Commands.argument("player", EntityArgument.player()).executes(ctx ->
                cancelRaids(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))));
    }

    /** Backup files of the player named earlier in the command, for restore suggestions. */
    private static final SuggestionProvider<CommandSourceStack> SUGGEST_BACKUPS = (ctx, builder) -> {
        try {
            var target = EntityArgument.getPlayer(ctx, "player");
            return SharedSuggestionProvider.suggest(PrizmodBackups.list(target.server, target.getUUID()), builder);
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            return builder.buildFuture();
        }
    };

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> prizmod(
        com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> node
    ) {
        return node.requires(cs -> cs.hasPermission(2)).then(
            Commands.argument("player", EntityArgument.player())
                .then(Commands.literal("show").executes(ctx -> showPrizmod(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"))))
                .then(Commands.literal("backups").executes(ctx -> listBackups(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"))))
                .then(
                    Commands.literal("restore")
                        .requires(cs -> cs.hasPermission(3))
                        .then(Commands.argument("file", StringArgumentType.string()).suggests(SUGGEST_BACKUPS).executes(ctx ->
                            restorePrizmod(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"), StringArgumentType.getString(ctx, "file"))))
                )
        );
    }

    private static int listRaids(CommandSourceStack source) {
        var raids = VortexEncounters.activeRaids(source.getServer());
        if (raids.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("commands.spectrobesreforged.raid.none"), false);
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.spectrobesreforged.raid.header", raids.size()).withStyle(ChatFormatting.GOLD), false);
        for (var raid : raids) {
            var progress = raid.progress();
            var vortex = raid.level().getEntity(raid.vortex());
            Component where = vortex == null
                ? Component.translatable("commands.spectrobesreforged.raid.unloaded").withStyle(ChatFormatting.GRAY)
                : Component.translatable("chat.coordinates", vortex.getBlockX(), vortex.getBlockY(), vortex.getBlockZ());
            String players = String.join(", ", progress.participants().stream().map(p -> playerName(source, p.id())).toList());
            Component line = Component.translatable("commands.spectrobesreforged.raid.entry",
                raid.level().dimension().location().toString(), where, players,
                progress.remaining(), progress.memberCount(), progress.elapsed() / 20);
            source.sendSuccess(() -> line, false);
        }
        return raids.size();
    }

    private static int cancelRaids(CommandSourceStack source, ServerPlayer target) {
        int count = VortexEncounters.cancelFor(source.getServer(), target.getUUID());
        if (count == 0) {
            source.sendFailure(Component.translatable("commands.spectrobesreforged.raid.not_in_raid", target.getDisplayName()));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.spectrobesreforged.raid.cancelled", count, target.getDisplayName()), true);
        return count;
    }

    /** An online player's name, else the cached profile name, else the UUID. */
    private static String playerName(CommandSourceStack source, UUID id) {
        var online = source.getServer().getPlayerList().getPlayer(id);
        if (online != null) return online.getGameProfile().getName();
        var cache = source.getServer().getProfileCache();
        return cache == null ? id.toString() : cache.get(id).map(com.mojang.authlib.GameProfile::getName).orElse(id.toString());
    }

    private static Component species(SpectrobeEntry entry) {
        return Component.translatable("spectrobesreforged.spectrobe." + entry.species());
    }

    private static int showPrizmod(CommandSourceStack source, ServerPlayer target) {
        PrizmodData data = target.getData(ModAttachments.PRIZMOD.get());
        var team = data.getTeamView().stream().filter(java.util.Objects::nonNull).count();
        source.sendSuccess(() -> Component.translatable("commands.spectrobesreforged.prizmod.header",
            target.getDisplayName(), team, data.getBox().size()).withStyle(ChatFormatting.GOLD), false);
        for (int slot = 0; slot < 6; slot++) {
            int number = slot + 1;
            data.getTeamSlot(slot).ifPresent(e -> source.sendSuccess(() -> Component.translatable(
                "commands.spectrobesreforged.prizmod.team_slot", number, species(e), e.level(), e.hpCur(), e.hp()), false));
        }
        data.getBabySlot().ifPresent(e -> source.sendSuccess(() ->
            Component.translatable("commands.spectrobesreforged.prizmod.child", species(e)), false));
        // Species counts over the whole collection, most common first.
        var counts = new java.util.TreeMap<String, Integer>();
        data.getBox().forEach(e -> counts.merge(e.species(), 1, Integer::sum));
        data.getTeamView().stream().filter(java.util.Objects::nonNull).forEach(e -> counts.merge(e.species(), 1, Integer::sum));
        data.getBabySlot().ifPresent(e -> counts.merge(e.species(), 1, Integer::sum));
        var summary = Component.empty();
        var sorted = counts.entrySet().stream()
            .sorted(java.util.Map.Entry.<String, Integer>comparingByValue().reversed()).toList();
        for (int i = 0; i < sorted.size(); i++) {
            if (i > 0) summary.append(", ");
            summary.append(Component.translatable("spectrobesreforged.spectrobe." + sorted.get(i).getKey()))
                .append(" x" + sorted.get(i).getValue());
        }
        Component species = sorted.isEmpty() ? Component.translatable("commands.spectrobesreforged.prizmod.empty") : summary;
        source.sendSuccess(() -> Component.translatable("commands.spectrobesreforged.prizmod.species", species), false);
        return (int) team + data.getBox().size();
    }

    private static int listBackups(CommandSourceStack source, ServerPlayer target) {
        var names = PrizmodBackups.list(source.getServer(), target.getUUID());
        if (names.isEmpty()) {
            source.sendFailure(Component.translatable("commands.spectrobesreforged.prizmod.backups.none", target.getDisplayName()));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.spectrobesreforged.prizmod.backups.header",
            target.getDisplayName()).withStyle(ChatFormatting.GOLD), false);
        String player = target.getGameProfile().getName();
        for (var name : names) {
            Component line = Component.literal(" - " + name).withStyle(style -> style
                .withColor(ChatFormatting.AQUA)
                .withClickEvent(new net.minecraft.network.chat.ClickEvent(
                    net.minecraft.network.chat.ClickEvent.Action.SUGGEST_COMMAND,
                    "/spectrobes prizmod " + player + " restore " + name))
                .withHoverEvent(new net.minecraft.network.chat.HoverEvent(
                    net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT,
                    Component.translatable("commands.spectrobesreforged.prizmod.backups.restore_hint"))));
            source.sendSuccess(() -> line, false);
        }
        return names.size();
    }

    private static int restorePrizmod(CommandSourceStack source, ServerPlayer target, String file) {
        var restored = PrizmodBackups.read(source.getServer(), target.getUUID(), file).orElse(null);
        if (restored == null) {
            source.sendFailure(Component.translatable("commands.spectrobesreforged.prizmod.restore.missing", file));
            return 0;
        }
        if (VortexEncounters.inActiveRaid(target) ||
            com.jvprz.spectrobesreforged.common.feature.prizmod.trade.PrizmodTrades.isTrading(target)) {
            source.sendFailure(Component.translatable("commands.spectrobesreforged.prizmod.restore.busy", target.getDisplayName()));
            return 0;
        }
        // The current state is saved first, so a wrong restore can be undone.
        var previous = PrizmodBackups.backup(target, true).orElse(null);
        if (previous == null) {
            source.sendFailure(Component.translatable("commands.spectrobesreforged.prizmod.restore.no_backup", target.getDisplayName()));
            return 0;
        }
        // Spectrobes out in the world belong to the old collection: bring them back before swapping it.
        target.closeContainer();
        com.jvprz.spectrobesreforged.common.content.entity.spectrobe.TeamCombat.returnAfterRaid(target, false);
        com.jvprz.spectrobesreforged.common.feature.prizmod.logic.SpectrobeManager.despawnBabyEverywhere(target.server, target);
        target.setData(ModAttachments.PRIZMOD.get(), restored);
        PrizmodSync.sync(target, restored);
        target.displayClientMessage(Component.translatable("commands.spectrobesreforged.prizmod.restore.notice").withStyle(ChatFormatting.YELLOW), false);
        source.sendSuccess(() -> Component.translatable("commands.spectrobesreforged.prizmod.restore.done",
            target.getDisplayName(), file, previous), true);
        return 1;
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
    private static final int LOCATE_RADIUS_CHUNKS = 48;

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
