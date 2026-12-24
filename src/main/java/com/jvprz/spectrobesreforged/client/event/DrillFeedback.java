package com.jvprz.spectrobesreforged.client.event;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.item.FieldMiningToolItem;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;

/** While the drill bores into a block it shakes in the hand, throws sparks and dust, and whirs instead of swinging. */
@EventBusSubscriber(modid = SpectrobesReforged.MODID, value = Dist.CLIENT)
public final class DrillFeedback {

    private static int ticks;

    private DrillFeedback() {}

    private static BlockHitResult drilling() {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null || !mc.gameMode.isDestroying()) return null;
        if (!(mc.player.getMainHandItem().getItem() instanceof FieldMiningToolItem tool) || tool.area()) return null;
        return mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK ? hit : null;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var hit = drilling();
        if (hit == null) {
            ticks = 0;
            return;
        }
        var mc = Minecraft.getInstance();
        var level = mc.level;
        var pos = hit.getBlockPos();
        var state = level.getBlockState(pos);
        if (ticks++ % 9 == 0) level.playLocalSound(pos, ModSounds.fieldTool("drill"), SoundSource.PLAYERS, .4F, .95F + level.random.nextFloat() * .1F, false);
        var at = hit.getLocation();
        var face = hit.getDirection();
        double x = at.x + face.getStepX() * .05, y = at.y + face.getStepY() * .05, z = at.z + face.getStepZ() * .05;
        if (!state.isAir()) level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), x, y, z, face.getStepX() * .1, .05, face.getStepZ() * .1);
        if (ticks % 2 == 0) level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, y, z, (level.random.nextDouble() - .5) * .3, .1, (level.random.nextDouble() - .5) * .3);
    }

    @SubscribeEvent
    public static void hand(RenderHandEvent event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || drilling() == null) return;
        var random = Minecraft.getInstance().player.getRandom();
        event.getPoseStack().translate((random.nextFloat() - .5F) * .02F, (random.nextFloat() - .5F) * .02F, 0);
    }
}
