package com.jvprz.spectrobesreforged.common.content.item;

import com.jvprz.spectrobesreforged.common.feature.spectrobe.parts.CustomParts;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A custom part: equip it on its Spectrobe from the Prizmod team. */
public final class CustomPartItem extends Item {

    private final String id;

    public CustomPartItem(String id) {
        super(new Properties().stacksTo(16));
        this.id = id;
    }

    public CustomParts.Part part() {
        return CustomParts.byId(id);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        var part = part();
        if (part == null) return;
        var species = Component.translatable("spectrobesreforged.spectrobe." + part.species());
        boolean attack = part.type() == CustomParts.Type.ATTACK;
        lines.add(
            Component.translatable(attack ? "tooltip.spectrobesreforged.part_attack" : "tooltip.spectrobesreforged.part_defense", species)
                .withStyle(attack ? ChatFormatting.RED : ChatFormatting.BLUE)
        );
        lines.add(Component.translatable("tooltip.spectrobesreforged.part_equip").withStyle(ChatFormatting.GRAY));
    }
}
