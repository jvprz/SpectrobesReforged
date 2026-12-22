package com.jvprz.spectrobesreforged.client.screen.prizmod;

import com.jvprz.spectrobesreforged.client.feature.prizmod.ClientPrizmodState;
import com.jvprz.spectrobesreforged.client.model.PrizmodSpectrobeModel;
import com.jvprz.spectrobesreforged.client.ui.DeviceUi;
import com.jvprz.spectrobesreforged.common.config.ClientConfig;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeStage;
import com.jvprz.spectrobesreforged.common.registry.ModEntities;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The animated 3D portrait of the selected Spectrobe. A single client-only display entity is kept,
 * never inserted into the world or ticked for AI. Species without a client model, animation or base
 * texture fall back to their icon.
 */
public final class PrizmodPreview {

    public static final int WIDTH = 84, HEIGHT = 70;

    private SpectrobeEntity preview;
    private UUID previewId;
    private String previewSpecies;
    /** Model, animation and base texture all exist; checked once per species, not every frame. */
    private boolean available;
    private PrizmodSpectrobeModel.Framing framing;
    private long started;

    public void clear() {
        preview = null;
        previewId = null;
        previewSpecies = null;
    }

    private static boolean exists(Minecraft mc, String path) {
        var location = ResourceLocation.tryParse("spectrobesreforged:" + path);
        return location != null && mc.getResourceManager().getResource(location).isPresent();
    }

    private void rebuild(Minecraft mc, ClientPrizmodState.Entry entry, boolean reduced) {
        preview = null;
        previewId = entry.id();
        previewSpecies = entry.species();
        String species = entry.species();
        // Unknown/datapack-only species may not have client models: keep a safe portrait fallback.
        available =
            exists(mc, "geo/entity/spectrobe/" + species + ".geo.json") &&
            exists(mc, "animations/entity/spectrobe/" + species + ".animation.json") &&
            exists(mc, "textures/entity/spectrobe/" + species + "/" + species + "_color_0.png");
        if (!available) return;
        framing = PrizmodSpectrobeModel.Framing.measure(
            ResourceLocation.parse("spectrobesreforged:geo/entity/spectrobe/" + species + ".geo.json")
        );
        started = Util.getMillis();
        preview = ModEntities.SPECTROBE.get().create(mc.level);
        if (preview != null) {
            preview.setSpeciesKey(species);
            preview.setNoAi(true);
            preview.setSilent(true);
            preview.setNoGravity(true);
            preview.setOnGround(true);
            preview.markPrizmodPreview();
            preview.setPreviewAnimationFrozen(reduced);
        }
    }

    public void render(GuiGraphics g, ClientPrizmodState.Entry entry, int x, int y, int mouseX, int mouseY) {
        g.fillGradient(x, y, x + WIDTH, y + HEIGHT, 0xff14232d, 0xff213944);
        g.renderOutline(x, y, WIDTH, HEIGHT, DeviceUi.EDGE);
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        boolean reduced = ClientConfig.reducedMotion();
        if (
            !entry.id().equals(previewId) ||
            !entry.species().equals(previewSpecies) ||
            (preview != null && (preview.level() != mc.level || preview.isPreviewAnimationFrozen() != reduced))
        ) rebuild(mc, entry, reduced);
        if (preview == null || !available) {
            PrizmodUi.icon(g, entry, x + 22, y + 15, 40);
            return;
        }
        preview.setTextureVariant(entry.color());
        try {
            preview.setStage(SpectrobeStage.valueOf(entry.stage().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException unknownStage) {
            preview.setStage(SpectrobeStage.CHILD);
        }
        // Aim slightly off-center to show the body and tail on long species.
        float time = (Util.getMillis() - started) / 1000F;
        float yaw = reduced
            ? 1.10F
            : 1.10F + .16F * Mth.sin(time * 1.35F) + Mth.clamp((mouseX - x - 42) / 160F, -.19F, .19F);
        float pitch = reduced ? 0F : .065F * Mth.sin(time * .9F) + Mth.clamp((mouseY - y - 35) / 300F, -.10F, .10F);
        int scale = Mth.clamp(Math.round(Math.min(72F / framing.width(), 54F / framing.height()) / .75F), 12, 132);
        InventoryScreen.renderEntityInInventoryFollowsAngle(
            g,
            x + 2,
            y + 2,
            x + 82,
            y + 68,
            scale,
            framing.centerY() * .75F - preview.getBbHeight() / 2F,
            yaw,
            pitch,
            preview
        );
    }
}
