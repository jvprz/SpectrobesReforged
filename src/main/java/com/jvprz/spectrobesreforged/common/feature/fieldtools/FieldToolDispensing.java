package com.jvprz.spectrobesreforged.common.feature.fieldtools;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.item.BlowerItem;
import com.jvprz.spectrobesreforged.common.registry.ModItems;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

/** A Blower S in a dispenser blows in the direction it faces: one gust per pulse, or nonstop while powered. */
@EventBusSubscriber(modid = SpectrobesReforged.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class FieldToolDispensing {

    /** Ticks between gusts while the dispenser stays powered. */
    public static final int CONTINUOUS_INTERVAL = 5;

    private FieldToolDispensing() {}

    @SubscribeEvent
    public static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> DispenserBlock.registerBehavior(ModItems.EXCAVATION_TOOLS.get("blower_s").get(), new DefaultDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource source, ItemStack stack) {
                var level = source.level();
                var facing = source.state().getValue(DispenserBlock.FACING);
                Vec3 direction = new Vec3(facing.getStepX(), facing.getStepY(), facing.getStepZ());
                Vec3 origin = source.center().add(direction.scale(.6));
                BlowerItem.gust(level, origin, direction, true, null, stack);
                level.playSound(null, source.pos(), ModSounds.fieldTool("blower"), SoundSource.BLOCKS, .6F, .85F);
                stack.hurtAndBreak(2, level, null, item -> {});
                // Unlike other dispenser items it keeps blowing while powered: another gust every few ticks
                // until the signal goes away or the blower breaks.
                var pos = source.pos();
                if (!stack.isEmpty() && (level.hasNeighborSignal(pos) || level.hasNeighborSignal(pos.above())))
                    level.scheduleTick(pos, source.state().getBlock(), CONTINUOUS_INTERVAL);
                return stack;
            }

            @Override
            protected void playSound(BlockSource source) {}
        }));
    }
}
