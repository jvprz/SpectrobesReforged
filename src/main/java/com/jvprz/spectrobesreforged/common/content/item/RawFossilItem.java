package com.jvprz.spectrobesreforged.common.content.item;

import com.jvprz.spectrobesreforged.common.content.item.data.ItemData;
import com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationMasks;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeSpecies;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeStage;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeType;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.SpectrobeSpeciesRegistry;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public final class RawFossilItem extends Item {

    private final SpectrobeType element;

    public RawFossilItem(SpectrobeType element, Properties properties) {
        super(properties.stacksTo(1));
        this.element = element;
    }

    public SpectrobeType element() {
        return element;
    }

    public List<String> candidates() {
        var loaded = SpectrobeSpeciesRegistry.all()
            .stream()
            .filter(
                species ->
                    species.type() == element &&
                    species.initialStage() ==
                        SpectrobeStage.CHILD
            )
            .map(SpectrobeSpecies::key)
            .filter(key -> ExcavationMasks.get(key) != null)
            .sorted()
            .toList();
        if (!loaded.isEmpty()) return loaded;
        // Only before species data loads; keep in sync with the Child species files, sorted like above.
        return switch (element) {
            case CORONA -> List.of("danawa", "dongor", "inkana", "komainu", "mesa", "tenkro", "vilar", "zoza");
            case AURORA -> List.of("bartor", "gejio", "grilda", "kubaku", "masetto", "segu", "spiko");
            case FLASH -> List.of("aoi", "harumi", "kasumi", "mossari", "nagu", "samukabu", "shakin");
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.spectrobesreforged.raw_fossil"));
        if (ItemData.hasBoard(stack)) lines.add(
            Component.translatable("tooltip.spectrobesreforged.excavation_saved")
        );
    }
}
