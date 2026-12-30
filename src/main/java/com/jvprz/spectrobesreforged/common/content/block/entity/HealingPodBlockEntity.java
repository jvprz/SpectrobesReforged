package com.jvprz.spectrobesreforged.common.content.block.entity;

import com.jvprz.spectrobesreforged.common.content.block.HealingPodBlock;
import com.jvprz.spectrobesreforged.common.feature.prizmod.PrizmodAccess;
import com.jvprz.spectrobesreforged.common.feature.team.TeamDeploy;
import com.jvprz.spectrobesreforged.common.registry.ModBlockEntities;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** One healing cycle at a time: who started it and how long is left, and who is standing on the pod. */
public final class HealingPodBlockEntity extends BlockEntity {

    /** Length of a healing cycle: three seconds. */
    public static final int CYCLE_TICKS = 60;
    /** The user must stay this close for the cycle to finish. */
    static final double RANGE = 6;

    /** How long a player must stand on the pod before it starts: one second. */
    public static final int STAND_TICKS = 20;

    private UUID user;
    private int remaining;
    /** The player standing on the pod and for how many ticks; not saved. */
    private UUID standing;
    private int standTicks;

    public HealingPodBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HEALING_POD.get(), pos, state);
    }

    /** Whether this player may start a cycle: carrying the Prizmod, with a hurt or fainted team member. */
    public static boolean canHeal(ServerPlayer player) {
        return PrizmodAccess.carries(player) && TeamDeploy.needsHealing(player);
    }

    /** Starts a cycle for this player; false when one is running or the player cannot heal. */
    public boolean start(ServerPlayer player) {
        if (remaining > 0 || !canHeal(player)) return false;
        user = player.getUUID();
        remaining = CYCLE_TICKS;
        setHealing(true);
        level.playSound(null, worldPosition, ModSounds.sfx("heal.pod_start"), SoundSource.BLOCKS, 0.9F, 1F);
        setChanged();
        return true;
    }

    /** Follows who stands on the pod; after a second there, and once a second after that, it tries to start. */
    private void watch(Level level, BlockPos pos) {
        var top = new AABB(pos.getX(), pos.getY() + .4, pos.getZ(), pos.getX() + 1, pos.getY() + 1.2, pos.getZ() + 1);
        // There are far fewer players than entity sections to search, and this runs every tick.
        ServerPlayer on = null;
        for (var player : level.players())
            if (player instanceof ServerPlayer sp && !sp.isSpectator() && sp.isAlive() && sp.getBoundingBox().intersects(top)) {
                on = sp;
                break;
            }
        if (on == null) {
            standing = null;
            standTicks = 0;
            return;
        }
        if (!on.getUUID().equals(standing)) {
            standing = on.getUUID();
            standTicks = 0;
        }
        standTicks++;
        if (standTicks >= STAND_TICKS && standTicks % STAND_TICKS == 0) start(on);
    }

    public boolean isHealing() {
        return remaining > 0;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, HealingPodBlockEntity pod) {
        if (pod.remaining <= 0) {
            if (state.getValue(HealingPodBlock.HEALING)) pod.setHealing(false);
            pod.watch(level, pos);
            return;
        }
        pod.remaining--;
        if (level instanceof ServerLevel server && pod.remaining % 4 == 0) {
            double y = pos.getY() + 0.55 + (CYCLE_TICKS - pod.remaining) / (double) CYCLE_TICKS * 0.95;
            server.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, y, pos.getZ() + 0.5, 3, 0.22, 0.08, 0.22, 0);
        }
        if (pod.remaining > 0) return;
        var player = level.getServer() == null ? null : level.getServer().getPlayerList().getPlayer(pod.user);
        boolean near = player != null && player.level() == level && player.distanceToSqr(pos.getCenter()) <= RANGE * RANGE;
        if (near && TeamDeploy.healTeam(player)) {
            player.displayClientMessage(Component.translatable("message.spectrobesreforged.team_healed").withStyle(ChatFormatting.GREEN), true);
            level.playSound(null, pos, ModSounds.sfx("heal.team_healed"), SoundSource.BLOCKS, 1.0F, 1F);
        } else if (player != null && !near) {
            player.displayClientMessage(Component.translatable("message.spectrobesreforged.healing_pod.too_far"), true);
        }
        pod.user = null;
        pod.setHealing(false);
        pod.setChanged();
    }

    private void setHealing(boolean on) {
        if (level != null && getBlockState().getValue(HealingPodBlock.HEALING) != on) {
            level.setBlock(worldPosition, getBlockState().setValue(HealingPodBlock.HEALING, on), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (user != null && remaining > 0) {
            tag.putUUID("User", user);
            tag.putInt("Remaining", remaining);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        user = tag.hasUUID("User") ? tag.getUUID("User") : null;
        remaining = user == null ? 0 : tag.getInt("Remaining");
    }
}
