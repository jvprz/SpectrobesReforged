package com.jvprz.spectrobesreforged.common.content.item;

import com.jvprz.spectrobesreforged.common.feature.fieldtools.FieldTools;
import com.jvprz.spectrobesreforged.common.network.PlayerRequestLimits;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Hand-held air tool, separate from the excavation table's virtual blower. A gust pushes mobs and blows away
 * grass, flowers and snow in a cone; the Blower S reaches farther and wider, also moves loose items, puts out
 * fires and works from a dispenser.
 */
public final class BlowerItem extends Item {

    public static final int DURABILITY = 256,
        INTERVAL = 5;
    public static final double RANGE = 5;
    private final boolean enhanced;

    public BlowerItem() {
        this(false);
    }

    public BlowerItem(boolean enhanced) {
        super(new Properties().durability(enhanced ? 512 : DURABILITY));
        this.enhanced = enhanced;
    }

    public boolean enhanced() {
        return enhanced;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<net.minecraft.network.chat.Component> lines, TooltipFlag flag) {
        FieldTools.describe(stack, lines);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!player.isAlive() || player.isSpectator()) return InteractionResultHolder.fail(stack);
        player.startUsingItem(hand);
        if (player instanceof ServerPlayer serverPlayer) pulse(serverPlayer, stack, hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        int elapsed = getUseDuration(stack, entity) - remaining;
        if (elapsed > 0 && elapsed % INTERVAL == 0 && entity instanceof ServerPlayer player) pulse(player, stack, player.getUsedItemHand());
    }

    private void pulse(ServerPlayer player, ItemStack stack, InteractionHand hand) {
        if (stack.isEmpty() || !player.isAlive() || player.isSpectator() || !PlayerRequestLimits.allow(player, "hand_blower", INTERVAL)) return;
        gust(player.serverLevel(), player.getEyePosition(), player.getLookAngle().normalize(), enhanced, player, stack);
        if (player.tickCount % 10 < INTERVAL) player.serverLevel().playSound(null, player.blockPosition(), ModSounds.fieldTool("blower"), SoundSource.PLAYERS, enhanced ? .6F : .45F, enhanced ? .85F : 1F);
        if (!player.isCreative()) stack.hurtAndBreak(enhanced ? 2 : 1, player, LivingEntity.getSlotForHand(hand));
        if (stack.isEmpty()) player.stopUsingItem();
    }

    /** A line-of-sight check; a dispenser has no entity, so it uses an empty collision context. */
    private static ClipContext clip(Vec3 from, Vec3 to, Entity viewer) {
        return viewer == null
            ? new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty())
            : new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, viewer);
    }

    /** Plants and snow layers a gust blows away. */
    public static boolean blowable(BlockState state) {
        return state.is(BlockTags.FLOWERS) || state.is(BlockTags.SAPLINGS) || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS) ||
            state.is(Blocks.FERN) || state.is(Blocks.LARGE_FERN) || state.is(Blocks.DEAD_BUSH) || state.is(Blocks.SNOW);
    }

    /**
     * One gust from {@code origin} along {@code direction}. With a player, block changes go through the usual
     * protection checks; from a dispenser ({@code player == null}) they act like any other dispenser output.
     */
    public static void gust(ServerLevel level, Vec3 origin, Vec3 direction, boolean enhanced, ServerPlayer player, ItemStack stack) {
        double range = enhanced ? 9 : RANGE, cone = enhanced ? .55 : .72;
        Entity viewer = player;
        for (var entity : level.getEntitiesOfClass(Entity.class, new net.minecraft.world.phys.AABB(origin, origin).inflate(range + 1),
            e -> e.isAlive() && e != player && !e.isSpectator() &&
                (e instanceof Mob || e instanceof Player || (enhanced && e instanceof ItemEntity)))) {
            Vec3 target = entity instanceof ItemEntity ? entity.position().add(0, .15, 0) : entity.getEyePosition();
            // Items lying right against the nozzle are measured from their closest point, so they are never missed.
            Vec3 offset = entity instanceof ItemEntity ? entity.getBoundingBox().getCenter().subtract(origin) : target.subtract(origin);
            double distance = offset.length();
            if (distance > range) continue;
            boolean close = distance < 1.5 && offset.dot(direction) > -.3;
            if (!close && (distance < .001 || offset.scale(1 / distance).dot(direction) < cone)) continue;
            if (!close && level.clip(clip(origin, target, viewer)).getType() != HitResult.Type.MISS) continue;
            double force = entity instanceof LivingEntity living ? 1 - Math.clamp(living.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0, 1) : 1;
            // Players feel the gust, but only a gentle nudge.
            if (entity instanceof Player) force *= .25;
            if (force <= 0) continue;
            Vec3 push = direction.scale((enhanced ? .8 : .55) * force);
            entity.push(push.x, Math.max((entity instanceof Player ? .03 : .08) * force, push.y * .4), push.z);
            entity.hurtMarked = true;
        }
        // Blow away plants and snow (and, for the Blower S, put out fires) inside the cone, along clear lines of sight.
        int reach = (int) Math.ceil(range);
        var center = BlockPos.containing(origin);
        for (var pos : BlockPos.betweenClosed(center.offset(-reach, -2, -reach), center.offset(reach, 1, reach))) {
            Vec3 point = Vec3.atCenterOf(pos), offset = point.subtract(origin);
            double distance = offset.length();
            if (distance > range || distance < .5 || offset.scale(1 / distance).dot(direction) < cone - .1) continue;
            var state = level.getBlockState(pos);
            boolean fire = enhanced && state.is(BlockTags.FIRE);
            if (!blowable(state) && !fire) continue;
            var sight = level.clip(clip(origin, point, viewer));
            if (sight.getType() != HitResult.Type.MISS && !sight.getBlockPos().equals(pos)) continue;
            var air = Blocks.AIR.defaultBlockState();
            if (player != null) FieldTools.replace(player, pos.immutable(), air, stack);
            else level.setBlock(pos, air, 3);
            level.sendParticles(fire ? ParticleTypes.SMOKE : ParticleTypes.POOF, point.x, point.y, point.z, 2, .2, .2, .2, .01);
        }
        for (double distance : new double[] { 1, 2.5, 4, enhanced ? 6.5 : 4 }) {
            Vec3 air = origin.add(direction.scale(distance));
            level.sendParticles(ParticleTypes.SMALL_GUST, air.x, air.y, air.z, 1, .12, .12, .12, 0);
        }
    }
}
