package com.jvprz.spectrobesreforged.common.content.block.entity;

import com.jvprz.spectrobesreforged.common.feature.cube.CubeAuras;
import com.jvprz.spectrobesreforged.common.feature.cube.PrismCube;
import com.jvprz.spectrobesreforged.common.registry.ModBlockEntities;
import com.jvprz.spectrobesreforged.common.registry.ModEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** A placed prism cube: refreshes its effect on nearby players every few seconds, like a beacon without a pyramid. */
public final class PrismCubeBlockEntity extends BlockEntity {

    public PrismCubeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PRISM_CUBE.get(), pos, state);
    }

    public PrismCube cube() {
        return PrismCube.byId(BuiltInRegistries.BLOCK.getKey(getBlockState().getBlock()).getPath());
    }

    @Override
    public void onLoad() {
        super.onLoad();
        var cube = cube();
        if (level != null && !level.isClientSide && cube != null) CubeAuras.add(level, cube, worldPosition);
    }

    @Override
    public void setRemoved() {
        forget();
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        forget();
        super.onChunkUnloaded();
    }

    private void forget() {
        var cube = cube();
        if (level != null && !level.isClientSide && cube != null) CubeAuras.remove(level, cube, worldPosition);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, PrismCubeBlockEntity cube) {
        // Stagger cubes so a wall of them does not pulse on the same tick.
        if (Math.floorMod(level.getGameTime() + pos.asLong(), PrismCube.PULSE_TICKS) != 0) return;
        pulse(level, pos, cube);
    }

    /** Gives the cube's effect to every living player in reach. */
    public static void pulse(Level level, BlockPos pos, PrismCubeBlockEntity cube) {
        var kind = cube.cube();
        if (kind == null || !kind.obtainable()) return; // dormant cubes give nothing yet
        var area = new AABB(pos).inflate(PrismCube.RADIUS);
        for (var player : level.getEntitiesOfClass(net.minecraft.server.level.ServerPlayer.class, area, Player::isAlive)) {
            // Every cube adds its bonus to one shared "Prism cubes" effect instead of an icon of its own.
            com.jvprz.spectrobesreforged.common.feature.cube.CubeBonuses.refresh(player, kind);
            player.addEffect(new MobEffectInstance(ModEffects.PRISM_CUBES, PrismCube.EFFECT_TICKS, 0, true, true, true));
            com.jvprz.spectrobesreforged.common.feature.cube.CubeBonuses.update(player);
        }
    }
}
