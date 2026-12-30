package com.jvprz.spectrobesreforged.common.content.item;

import com.jvprz.spectrobesreforged.common.content.item.data.ItemData;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeType;
import com.jvprz.spectrobesreforged.common.feature.training.MedalSprites;
import com.jvprz.spectrobesreforged.common.feature.training.SpectrobeLevels;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public class FossilItem extends Item {

    private final SpectrobeType type;

    public FossilItem(SpectrobeType type, Properties props) {
        super(props);
        this.type = type;
    }

    public SpectrobeType getType() {
        return type;
    }

    @Override
    public Component getName(ItemStack stack) {
        var name = Component.empty().append(super.getName(stack));
        if (ItemData.crowned(stack)) name.append(
            Component.literal(" ").append(MedalSprites.perfect())
        );
        if (ItemData.cooperative(stack)) name.append(
            Component.literal(" ").append(
                MedalSprites.cooperative()
            )
        );
        return name;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        var excavation = ItemData.result(stack);
        if (excavation == null) return;
        if (excavation.cooperative()) tooltip.add(
            Component.translatable("tooltip.spectrobesreforged.excavation_cooperative").withStyle(ChatFormatting.AQUA)
        );
        if (excavation.crown()) tooltip.add(
            Component.translatable("tooltip.spectrobesreforged.excavation_crown").withStyle(ChatFormatting.GOLD)
        );
        tooltip.add(
            Component.translatable("tooltip.spectrobesreforged.excavation_quality", excavation.integrity(), excavation.seconds())
        );
        tooltip.add(
            Component.translatable(
                "tooltip.spectrobesreforged.quality_bonus",
                SpectrobeLevels.qualityPercent(excavation.integrity())
            ).withStyle(ChatFormatting.AQUA)
        );
        // Línea vacía para el icono (tooltip image)
        tooltip.add(Component.empty());

        // Línea de texto para futuras stats: "Type: Aurora"
        tooltip.add(
            Component.translatable(
                "tooltip.spectrobesreforged.type_line",
                Component.translatable(type.translationKey()).withStyle(typeColor(type))
            )
        );
    }

    private static ChatFormatting typeColor(SpectrobeType t) {
        return switch (t) {
            case AURORA -> ChatFormatting.GREEN;
            case FLASH -> ChatFormatting.AQUA;
            case CORONA -> ChatFormatting.RED;
        };
    }
}
