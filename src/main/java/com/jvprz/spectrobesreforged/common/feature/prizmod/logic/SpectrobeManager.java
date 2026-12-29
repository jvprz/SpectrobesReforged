// src/main/java/com/jvprz/spectrobesreforged/common/feature/prizmod/logic/SpectrobeManager.java
package com.jvprz.spectrobesreforged.common.feature.prizmod.logic;

import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.SpectrobeEntry;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.ai.CompanionPlacement;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeSpecies;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeStage;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.SpectrobeSpeciesRegistry;
import com.jvprz.spectrobesreforged.common.feature.vortex.VortexEncounters;
import com.jvprz.spectrobesreforged.common.registry.ModAttachments;
import com.jvprz.spectrobesreforged.common.registry.ModEntities;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class SpectrobeManager {

    private SpectrobeManager() {}

    private static final String ACTIVE_COMPANION = "PrizmodActiveCompanion";

    private static boolean isBabyOf(SpectrobeEntity entity, UUID ownerId) {
        var tag = entity.getPersistentData();
        return (
            tag.getBoolean("PrizmodBaby") && tag.hasUUID("PrizmodOwner") && ownerId.equals(tag.getUUID("PrizmodOwner"))
        );
    }

    public static void despawnBabyEverywhere(MinecraftServer server, ServerPlayer owner) {
        discardOtherBabies(server, owner, null);
    }

    private static void discardOtherBabies(MinecraftServer server, ServerPlayer owner, UUID keep) {
        for (ServerLevel level : server.getAllLevels()) {
            // Collect first: discarding mutates the level's entity lookup.
            var companions = new java.util.ArrayList<SpectrobeEntity>();
            for (var entity : level.getAllEntities()) {
                if (
                    entity instanceof SpectrobeEntity companion &&
                    isBabyOf(companion, owner.getUUID()) &&
                    !companion.getUUID().equals(keep)
                ) {
                    companions.add(companion);
                }
            }
            companions.forEach(SpectrobeEntity::discard);
        }
    }

    public static boolean isStaleBaby(SpectrobeEntity companion, ServerLevel level) {
        var tag = companion.getPersistentData();
        if (!tag.getBoolean("PrizmodBaby") || !tag.hasUUID("PrizmodOwner")) return false;
        var owner = level.getServer().getPlayerList().getPlayer(tag.getUUID("PrizmodOwner"));
        return owner != null && (owner.serverLevel() != level || !matchesActiveSlot(companion, owner));
    }

    private static boolean matchesActiveSlot(SpectrobeEntity companion, ServerPlayer owner) {
        var entityData = companion.getPersistentData();
        var playerData = owner.getPersistentData();
        var entry = owner.getData(ModAttachments.PRIZMOD.get()).getBabySlot().orElse(null);
        return (
            entry != null &&
            entityData.hasUUID("SpectrobeId") &&
            entry.id().equals(entityData.getUUID("SpectrobeId")) &&
            (!playerData.hasUUID(ACTIVE_COMPANION) || companion.getUUID().equals(playerData.getUUID(ACTIVE_COMPANION)))
        );
    }

    /** The child may be out: its owner carries a Prizmod and no vortex raid is holding it back. */
    public static boolean companionAllowed(ServerPlayer owner) {
        return com.jvprz.spectrobesreforged.common.feature.prizmod.PrizmodAccess.carries(owner) &&
            !VortexEncounters.companionSuppressed(owner);
    }

    public static void recoverBaby(ServerPlayer owner, SpectrobeEntry entry) {
        if (!companionAllowed(owner) || entry.hpCur() <= 0) return;
        ServerLevel destination = owner.serverLevel();
        SpectrobeEntity previous = null;
        var playerData = owner.getPersistentData();
        if (playerData.hasUUID(ACTIVE_COMPANION)) {
            UUID activeId = playerData.getUUID(ACTIVE_COMPANION);
            for (ServerLevel level : owner.server.getAllLevels()) {
                if (
                    level.getEntity(activeId) instanceof SpectrobeEntity companion &&
                    isBabyOf(companion, owner.getUUID()) &&
                    matchesActiveSlot(companion, owner)
                ) {
                    previous = companion;
                    break;
                }
            }
        }

        if (previous != null && previous.level() == destination) {
            // Bring it back only onto a walkable spot beside a grounded owner. While the owner flies or
            // falls this waits instead of dropping the companion into the air every second.
            previous.stopRangePause();
            if (CompanionPlacement.teleportNear(previous, owner))
                discardOtherBabies(owner.server, owner, previous.getUUID());
            return;
        }

        ItemStack held =
            previous != null && previous.hasCarriedMineral() ? previous.getMainHandItem().copy() : ItemStack.EMPTY;
        if (!spawnBaby(destination, owner, entry)) return;
        if (!held.isEmpty()) {
            var replacement = findActiveBaby(destination, owner);
            if (replacement != null) {
                previous.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                replacement.setItemSlot(EquipmentSlot.MAINHAND, held);
                replacement.setDropChance(EquipmentSlot.MAINHAND, 0);
                replacement.resetCarriedWait();
            }
        }
        discardOtherBabies(owner.server, owner, playerData.getUUID(ACTIVE_COMPANION));
    }

    public static boolean spawnBaby(ServerLevel level, ServerPlayer owner, SpectrobeEntry entry) {
        if (!companionAllowed(owner)) return false;
        if (entry == null) return false;

        if (entry.hpCur() <= 0) return false;

        SpectrobeSpecies species = SpectrobeSpeciesRegistry.getByKey(entry.species());
        if (species == null) return false;

        SpectrobeEntity spectrobe = ModEntities.SPECTROBE.get().create(level);
        if (spectrobe == null) return false;

        Vec3 pos = findSafeSpawnNearPlayer(level, owner);

        spectrobe.moveTo(pos.x, pos.y, pos.z, owner.getYRot(), 0);
        spectrobe.setOwner(owner);

        spectrobe.setSpeciesKey(entry.species());
        spectrobe.setStage(parseStage(entry.stage()));
        spectrobe.setTextureVariant(entry.color());
        boolean crown =
            entry.crowned() ||
            owner
                .getData(com.jvprz.spectrobesreforged.common.registry.ModAttachments.EXCAVATION.get())
                .hasCrown(entry.id());
        spectrobe.setCustomName(
            com.jvprz.spectrobesreforged.common.feature.training.SpectrobeNames.name(
                entry.species(),
                crown,
                entry.cooperative()
            )
        );
        spectrobe.setCustomNameVisible(crown || entry.cooperative());

        var maxHpAttr = spectrobe.getAttribute(Attributes.MAX_HEALTH);
        if (maxHpAttr != null) {
            maxHpAttr.setBaseValue(Math.max(1, entry.hp()));
        }

        float hpNow = (float) Math.max(0, Math.min(entry.hpCur(), entry.hp()));
        spectrobe.setHealth(Math.max(1.0f, hpNow));

        spectrobe.refreshGoalsForCurrentStage();

        spectrobe.getPersistentData().putBoolean("PrizmodBaby", true);
        spectrobe.getPersistentData().putUUID("PrizmodOwner", owner.getUUID());
        spectrobe.getPersistentData().putUUID("SpectrobeId", entry.id());

        if (!level.addFreshEntity(spectrobe)) return false;
        owner.getPersistentData().putUUID(ACTIVE_COMPANION, spectrobe.getUUID());

        if (!level.noCollision(spectrobe)) {
            spectrobe.teleportTo(owner.getX(), owner.getY() + 0.2, owner.getZ());
        }

        return true;
    }

    public static SpectrobeEntity findActiveBaby(ServerLevel level, ServerPlayer owner) {
        var saved=owner.getPersistentData();
        if(saved.hasUUID(ACTIVE_COMPANION)
                &&level.getEntity(saved.getUUID(ACTIVE_COMPANION)) instanceof SpectrobeEntity companion
                &&!companion.isRemoved() &&isBabyOf(companion,owner.getUUID()) &&matchesActiveSlot(companion,owner)
                &&companion.getBoundingBox().intersects(owner.getBoundingBox().inflate(64)))return companion;
        return level
            .getEntitiesOfClass(
                SpectrobeEntity.class,
                owner.getBoundingBox().inflate(64),
                companion -> isBabyOf(companion, owner.getUUID()) && matchesActiveSlot(companion, owner)
            )
            .stream()
            .min(java.util.Comparator.comparingDouble(companion -> companion.distanceToSqr(owner)))
            .orElse(null);
    }

    private static SpectrobeStage parseStage(String raw) {
        if (raw == null || raw.isBlank()) {
            return SpectrobeStage.CHILD;
        }

        try {
            return SpectrobeStage.valueOf(raw.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException unknownStage) {
            return SpectrobeStage.CHILD;
        }
    }

    private static Vec3 findSafeSpawnNearPlayer(ServerLevel level, ServerPlayer player) {
        BlockPos base = player.blockPosition();

        int[] rs = { 1, 2, 3 };

        for (int r : rs) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx == 0 && dz == 0) continue;

                    BlockPos probe = base.offset(dx, 0, dz);

                    // Buscar una posición cómoda cerca de la altura actual del jugador
                    for (int dy = 2; dy >= -3; dy--) {
                        BlockPos feet = probe.offset(0, dy, 0);
                        BlockPos below = feet.below();
                        BlockPos head = feet.above();

                        BlockState belowState = level.getBlockState(below);
                        BlockState feetState = level.getBlockState(feet);
                        BlockState headState = level.getBlockState(head);

                        boolean hasFloor = belowState.isSolidRender(level, below);
                        boolean airFeet = feetState.getCollisionShape(level, feet).isEmpty();
                        boolean airHead = headState.getCollisionShape(level, head).isEmpty();

                        if (hasFloor && airFeet && airHead) {
                            // Evitar posiciones demasiado altas o bajas respecto al jugador
                            if (Math.abs(feet.getY() - base.getY()) <= 2) {
                                return Vec3.atBottomCenterOf(feet);
                            }
                        }
                    }
                }
            }
        }

        // Fallback: intenta cerca del jugador a su misma altura
        for (int dy = 2; dy >= -3; dy--) {
            BlockPos feet = base.offset(1, dy, 1);
            BlockPos below = feet.below();
            BlockPos head = feet.above();

            BlockState belowState = level.getBlockState(below);
            BlockState feetState = level.getBlockState(feet);
            BlockState headState = level.getBlockState(head);

            boolean hasFloor = belowState.isSolidRender(level, below);
            boolean airFeet = feetState.getCollisionShape(level, feet).isEmpty();
            boolean airHead = headState.getCollisionShape(level, head).isEmpty();

            if (hasFloor && airFeet && airHead) {
                return Vec3.atBottomCenterOf(feet);
            }
        }

        return player.position().add(1.0, 0.0, 1.0);
    }

    public static boolean hasBabyNearby(ServerLevel level, ServerPlayer owner) {
        var companion = findActiveBaby(level, owner);
        if (companion == null) return false;
        // Adopt one companion from saves created before the active entity was recorded.
        if (!owner.getPersistentData().hasUUID(ACTIVE_COMPANION)) {
            owner.getPersistentData().putUUID(ACTIVE_COMPANION, companion.getUUID());
        }
        return true;
    }
}
