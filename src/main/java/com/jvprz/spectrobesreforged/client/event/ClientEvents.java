package com.jvprz.spectrobesreforged.client.event;

import com.jvprz.spectrobesreforged.client.render.ExcavationTableRenderer;
import com.jvprz.spectrobesreforged.client.render.KrawlRenderer;
import com.jvprz.spectrobesreforged.client.render.KrawlVortexRenderer;
import com.jvprz.spectrobesreforged.client.render.PlasovaScreenRenderer;
import com.jvprz.spectrobesreforged.client.render.SludgeBombRenderer;
import com.jvprz.spectrobesreforged.client.render.SpectrobeRenderer;
import com.jvprz.spectrobesreforged.client.screen.ExcavationScreen;
import com.jvprz.spectrobesreforged.client.screen.IncubatorScreen;
import com.jvprz.spectrobesreforged.client.screen.PrizmodScreen;
import com.jvprz.spectrobesreforged.common.content.item.MineralPouchItem;
import com.jvprz.spectrobesreforged.common.registry.ModBlockEntities;
import com.jvprz.spectrobesreforged.common.registry.ModBlocks;
import com.jvprz.spectrobesreforged.common.registry.ModEntities;
import com.jvprz.spectrobesreforged.common.registry.ModItems;
import com.jvprz.spectrobesreforged.common.registry.ModMenus;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

public class ClientEvents {

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ModBlocks.INCUBATORS.values().forEach(block ->
                ItemBlockRenderTypes.setRenderLayer(block.get(), RenderType.translucent()));
            ModBlocks.ENVIRONMENTAL_ORES.values().forEach(block ->
                ItemBlockRenderTypes.setRenderLayer(block.get(), RenderType.cutout())
            );
            // Same "filled" look as the bundle it is based on.
            net.minecraft.client.renderer.item.ItemProperties.register(
                ModItems.MINERAL_POUCH.get(),
                net.minecraft.resources.ResourceLocation.withDefaultNamespace("filled"),
                (stack, level, entity, seed) ->
                    MineralPouchItem.used(stack) > 0 ? 1F : 0F
            );
        });
    }

    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(
            ModBlockEntities.EXCAVATION_TABLE.get(),
            ExcavationTableRenderer::new
        );
        event.registerEntityRenderer(ModEntities.KRAWL_VORTEX.get(), KrawlVortexRenderer::new);
        event.registerEntityRenderer(ModEntities.SPECTROBE.get(), SpectrobeRenderer::new);

        event.registerEntityRenderer(ModEntities.PLASOVA_SCREEN.get(), PlasovaScreenRenderer::new);
        event.registerEntityRenderer(ModEntities.SLUDGE_BOMB.get(), SludgeBombRenderer::new);
        event.registerEntityRenderer(ModEntities.SPORES.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.KRAWL.get(), KrawlRenderer::new);
    }

    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(
            ModMenus.EXCAVATION_MENU.get(),
            ExcavationScreen::new
        );
        event.register(ModMenus.PRIZMOD_MENU.get(), PrizmodScreen::new);
        event.register(ModMenus.INCUBATOR_MENU.get(), IncubatorScreen::new);
    }
}
