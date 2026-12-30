package com.jvprz.spectrobesreforged.common.compat.jade;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.block.IncubatorBlock;
import com.jvprz.spectrobesreforged.common.content.block.entity.IncubatorBlockEntity;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SaveKeys;
import com.jvprz.spectrobesreforged.common.network.SyncedGameData;
import com.jvprz.spectrobesreforged.common.registry.ModAttachments;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/**
 * Optional Jade integration: looking at an incubator shows its awakening, and looking at a Spectrobe
 * shows its stage, element, owner and, when the owner is online, its level and health. Only loaded by Jade.
 */
@WailaPlugin(SpectrobesReforged.MODID)
public final class SpectrobesJadePlugin implements IWailaPlugin {

    @Override
    public void register(IWailaCommonRegistration registration) {
        // Registered on the block so the head half, which has no block entity, also asks for data.
        registration.registerBlockDataProvider(Incubator.INSTANCE, IncubatorBlock.class);
        registration.registerEntityDataProvider(Spectrobe.INSTANCE, SpectrobeEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(Incubator.INSTANCE, IncubatorBlock.class);
        registration.registerEntityComponent(Spectrobe.INSTANCE, SpectrobeEntity.class);
    }

    private static net.minecraft.network.chat.MutableComponent text(String key, Object... args) {
        return Component.translatable("jade.spectrobesreforged." + key, args);
    }

    /** Incubator: fossil inside, awakening progress, captured signal and the color it would give now. */
    enum Incubator implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "incubator");

        @Override
        public ResourceLocation getUid() {
            return UID;
        }

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            var state = accessor.getBlockState();
            if (!state.hasProperty(IncubatorBlock.PART)) return;
            var foot = IncubatorBlock.getFootPos(accessor.getPosition(), state);
            if (!(accessor.getLevel().getBlockEntity(foot) instanceof IncubatorBlockEntity incubator)) return;
            data.putBoolean("Awakening", incubator.isAwakening());
            data.putInt("Progress", incubator.getAwakeningPercent());
            data.putInt("Signal", incubator.getCapturedFrequency());
            data.putInt("Color", incubator.getSelectedColor());
            var fossil = incubator.getItem(0);
            if (!fossil.isEmpty()) data.putString("Fossil", fossil.getDescriptionId());
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            var data = accessor.getServerData();
            if (data.contains("Fossil")) tooltip.add(text("fossil", Component.translatable(data.getString("Fossil"))));
            if (data.getBoolean("Awakening")) {
                tooltip.add(text("awakening", data.getInt("Progress")).withStyle(ChatFormatting.AQUA));
                tooltip.add(text("signal", data.getInt("Signal"), data.getInt("Color") + 1));
            } else if (data.contains("Progress")) tooltip.add(text("idle").withStyle(ChatFormatting.GRAY));
        }
    }

    /** Spectrobe: stage and element from synced data; owner, level and health from the owner's Prizmod. */
    enum Spectrobe implements IEntityComponentProvider, IServerDataProvider<EntityAccessor> {
        INSTANCE;

        private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "spectrobe");

        @Override
        public ResourceLocation getUid() {
            return UID;
        }

        @Override
        public void appendServerData(CompoundTag data, EntityAccessor accessor) {
            if (!(accessor.getEntity() instanceof SpectrobeEntity spectrobe)) return;
            if (!(spectrobe.getOwner().orElse(null) instanceof ServerPlayer owner)) return;
            data.putString("Owner", owner.getGameProfile().getName());
            if (!spectrobe.isFromPrizmod()) return;
            owner.getData(ModAttachments.PRIZMOD.get())
                .findAnywhere(spectrobe.entryId())
                .ifPresent(entry -> {
                    data.putInt("Level", entry.level());
                    data.putInt("Health", entry.hpCur());
                    data.putInt("MaxHealth", entry.hp());
                });
        }

        @Override
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            if (!(accessor.getEntity() instanceof SpectrobeEntity spectrobe)) return;
            var stage = Component.translatable("spectrobe.stage." + spectrobe.getStage().name().toLowerCase(Locale.ROOT));
            var info = SyncedGameData.index().get(spectrobe.getSpeciesKey());
            tooltip.add(
                info == null
                    ? stage
                    : Component.empty().append(stage).append(" · ").append(
                          Component.translatable("tooltip.spectrobesreforged.type." + info.element())
                      )
            );
            var data = accessor.getServerData();
            if (data.contains("Level")) tooltip.add(
                text("level", data.getInt("Level"), data.getInt("Health"), data.getInt("MaxHealth"))
            );
            if (data.contains("Owner")) tooltip.add(text("owner", data.getString("Owner")).withStyle(ChatFormatting.GRAY));
        }
    }
}
