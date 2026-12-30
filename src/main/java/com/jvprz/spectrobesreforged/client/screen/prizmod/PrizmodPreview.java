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

    private void rebuild(Minecraft mc, UUID id, String species, boolean reduced) {
        preview = null;
        previewId = id;
        previewSpecies = species;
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
        if (!model(g, entry.id(), entry.species(), entry.stage(), entry.color(), x, y, WIDTH, HEIGHT, mouseX, mouseY))
            PrizmodUi.icon(g, entry, x + 22, y + 15, 40);
    }

    /**
     * Draws a species' animated model filling the box, with no frame. {@code id} tells two Spectrobes of one species
     * apart; null for a species with no owner, such as an index entry.
     *
     * @return false when the species has no model, so the caller draws its icon instead
     */
    public boolean model(GuiGraphics g, UUID id, String species, String stage, int color, int x, int y, int w, int h,
        int mouseX, int mouseY) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return false;
        boolean reduced = ClientConfig.reducedMotion();
        if (
            !java.util.Objects.equals(id, previewId) ||
            !species.equals(previewSpecies) ||
            (preview != null && (preview.level() != mc.level || preview.isPreviewAnimationFrozen() != reduced))
        ) rebuild(mc, id, species, reduced);
        if (preview == null || !available) return false;
        preview.setTextureVariant(color);
        try {
            preview.setStage(SpectrobeStage.valueOf(stage.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException unknownStage) {
            preview.setStage(SpectrobeStage.CHILD);
        }
        // Aim slightly off-center to show the body and tail on long species.
        float time = (Util.getMillis() - started) / 1000F;
        float yaw = reduced
            ? 1.10F
            : 1.10F + .16F * Mth.sin(time * 1.35F) + Mth.clamp((mouseX - x - w / 2F) / 160F, -.19F, .19F);
        float pitch = reduced ? 0F : .065F * Mth.sin(time * .9F) + Mth.clamp((mouseY - y - h / 2F) / 300F, -.10F, .10F);
        float fit = Math.min((w - 12) / framing.width(), (h - 16) / framing.height());
        int scale = Mth.clamp(Math.round(fit / .75F), 12, 200);
        InventoryScreen.renderEntityInInventoryFollowsAngle(
            g,
            x + 2,
            y + 2,
            x + w - 2,
            y + h - 2,
            scale,
            framing.centerY() * .75F - preview.getBbHeight() / 2F,
            yaw,
            pitch,
            preview
        );
        return true;
    }
}
