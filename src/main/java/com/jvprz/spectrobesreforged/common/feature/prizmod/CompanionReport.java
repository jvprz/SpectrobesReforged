package com.jvprz.spectrobesreforged.common.feature.prizmod;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.SpectrobeEntry;
import com.jvprz.spectrobesreforged.common.registry.ModAttachments;
import java.util.Objects;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.neoforged.fml.ModList;

/**
 * {@code /spectrobes info}: the caller's companion, team size and versions, in chat. Clicking the first line copies
 * a plain-text version to paste into a bug report.
 */
public final class CompanionReport {

    private CompanionReport() {}

    private static String key(String name) {
        return "message.spectrobesreforged.info." + name;
    }

    public static int send(CommandSourceStack source) {
        var player = source.getPlayer();
        if (player == null) return 0;
        var data = player.getData(ModAttachments.PRIZMOD.get());
        String version = ModList.get().getModContainerById(SpectrobesReforged.MODID)
            .map(c -> c.getModInfo().getVersion().toString()).orElse("?");
        String minecraft = SharedConstants.getCurrentVersion().getName();
        String neoforge = ModList.get().getModContainerById("neoforge")
            .map(c -> c.getModInfo().getVersion().toString()).orElse("?");
        long team = data.getTeamView().stream().filter(Objects::nonNull).count();
        int storage = data.getBox().size();
        var companion = data.getBabySlot().orElse(null);

        var plain = new StringBuilder()
            .append("Spectrobes Reforged ").append(version).append(" | Minecraft ").append(minecraft)
            .append(" | NeoForge ").append(neoforge).append('\n')
            .append("Team ").append(team).append("/6 | Storage ").append(storage).append('\n');
        if (companion != null) plain.append(describe(companion)).append('\n');

        MutableComponent header = Component.translatable(key("header"), version, minecraft, neoforge).withStyle(style -> style
            .withColor(ChatFormatting.AQUA)
            .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, plain.toString().strip()))
            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable(key("copy")))));
        source.sendSuccess(() -> header, false);
        source.sendSuccess(() -> Component.translatable(key("team"), team, storage).withStyle(ChatFormatting.GRAY), false);
        if (companion == null) {
            source.sendSuccess(() -> Component.translatable(key("no_companion")).withStyle(ChatFormatting.GRAY), false);
            return 1;
        }
        var name = Component.translatableWithFallback("spectrobesreforged.spectrobe." + companion.species(), companion.species());
        source.sendSuccess(() -> Component.translatable(key("companion"), name, companion.color(), companion.level())
            .withStyle(ChatFormatting.WHITE), false);
        source.sendSuccess(() -> Component.translatable(key("stats"), companion.hpCur(), companion.hp(), companion.atk(),
            companion.def(), companion.mineralsFed()).withStyle(ChatFormatting.GRAY), false);
        if (companion.crowned())
            source.sendSuccess(() -> Component.translatable(key("crowned")).withStyle(ChatFormatting.GOLD), false);
        source.sendSuccess(() -> Component.translatable(key("id"), companion.id().toString()).withStyle(style -> style
            .withColor(ChatFormatting.DARK_GRAY)
            .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, companion.id().toString()))
            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable(key("copy"))))), false);
        return 1;
    }

    private static String describe(SpectrobeEntry entry) {
        return "Companion " + entry.species() + " color " + entry.color() + " " + entry.stage() + " lv " + entry.level()
            + " | HP " + entry.hpCur() + "/" + entry.hp() + " ATK " + entry.atk() + " DEF " + entry.def()
            + " | minerals " + entry.mineralsFed() + (entry.crowned() ? " | crowned" : "") + " | id " + entry.id();
    }
}
