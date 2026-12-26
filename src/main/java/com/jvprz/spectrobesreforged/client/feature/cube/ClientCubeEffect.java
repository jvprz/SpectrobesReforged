package com.jvprz.spectrobesreforged.client.feature.cube;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.cube.CubeBonuses;
import com.jvprz.spectrobesreforged.common.feature.cube.PrismCube;
import com.jvprz.spectrobesreforged.common.registry.ModEffects;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.GatherEffectScreenTooltipsEvent;
import net.neoforged.neoforge.client.extensions.common.IClientMobEffectExtensions;

/** Shows the one "Prism cubes" effect as its name plus how many bonuses it holds, with the list on hover. */
@EventBusSubscriber(modid = SpectrobesReforged.MODID, value = Dist.CLIENT)
public final class ClientCubeEffect {

    private ClientCubeEffect() {}

    /** Names of the bonuses that reach the local player, in cube order. */
    public static List<Component> bonuses() {
        var lines = new ArrayList<Component>();
        int mask = CubeBonuses.clientMask();
        for (var cube : PrismCube.values())
            if ((mask & (1 << cube.ordinal())) != 0)
                lines.add(Component.translatable("effect.spectrobesreforged.prism_cubes.bonus",
                    Component.translatable("bonus.spectrobesreforged.cube." + cube.key()),
                    Component.translatable("item.spectrobesreforged." + cube.id())));
        return lines;
    }

    public static final IClientMobEffectExtensions EXTENSIONS = new IClientMobEffectExtensions() {
        @Override
        public boolean renderInventoryText(MobEffectInstance instance, EffectRenderingInventoryScreen<?> screen,
                                           GuiGraphics graphics, int x, int y, int blitOffset) {
            var font = Minecraft.getInstance().font;
            int count = Integer.bitCount(CubeBonuses.clientMask());
            graphics.drawString(font, instance.getEffect().value().getDisplayName(), x + 10 + 18, y + 6, 0xFFFFFF);
            graphics.drawString(font, Component.translatable("effect.spectrobesreforged.prism_cubes.count", count),
                x + 10 + 18, y + 6 + 10, 0x7F7F7F);
            return true;
        }
    };

    @SubscribeEvent
    public static void tooltip(GatherEffectScreenTooltipsEvent event) {
        if (!event.getEffectInstance().getEffect().is(ModEffects.PRISM_CUBES)) return;
        var tooltip = event.getTooltip();
        // Keep the name line, replace the duration with the list of bonuses.
        var name = tooltip.isEmpty() ? null : tooltip.get(0);
        tooltip.clear();
        if (name != null) tooltip.add(name);
        for (var line : bonuses()) tooltip.add(line.copy().withStyle(ChatFormatting.GRAY));
    }

    @SubscribeEvent
    public static void loggedOut(ClientPlayerNetworkEvent.LoggingOut event) {
        CubeBonuses.applyClient(0);
    }
}
