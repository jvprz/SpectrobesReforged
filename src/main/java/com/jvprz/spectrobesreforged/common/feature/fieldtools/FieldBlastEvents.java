package com.jvprz.spectrobesreforged.common.feature.fieldtools;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.scanner.ScanTargets;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ExplosionEvent;

@EventBusSubscriber(modid = SpectrobesReforged.MODID)
public final class FieldBlastEvents {

    private FieldBlastEvents() {}

    /** An armed charge left alone beeps every second, faster in its last five seconds, and then goes off. */
    @SubscribeEvent
    public static void beep(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof net.minecraft.world.entity.item.PrimedTnt charge) || charge.level().isClientSide ||
            !charge.getPersistentData().getBoolean("SpectrobesFieldBlast")) return;
        int fuse = charge.getFuse();
        boolean last = fuse <= 100;
        if (fuse > 0 && fuse % (last ? 5 : 20) == 0) charge.level().playSound(null, charge.blockPosition(),
            com.jvprz.spectrobesreforged.common.registry.ModSounds.fieldTool("blast_arm"), net.minecraft.sounds.SoundSource.BLOCKS,
            last ? .5F : .3F, last ? 1.4F : 1F);
    }

    @SubscribeEvent
    public static void detonate(ExplosionEvent.Detonate event) {
        var source = event.getExplosion().getDirectSourceEntity();
        if (
            source == null ||
            !source.getPersistentData().getBoolean("SpectrobesFieldBlast") ||
            !(event.getLevel() instanceof ServerLevel level)
        ) return;
        var owner = source.getPersistentData();
        ServerPlayer player =
            source instanceof net.minecraft.world.entity.item.PrimedTnt tnt &&
            tnt.getOwner() instanceof ServerPlayer online
                ? online
                : owner.hasUUID("FieldBlastOwner")
                  ? level.getServer().getPlayerList().getPlayer(owner.getUUID("FieldBlastOwner"))
                  : null;
        if (player == null || player.isRemoved() || player.level() != level) {
            event.getAffectedBlocks().clear();
            event.getAffectedEntities().clear();
            return;
        }
        var tool = Items.IRON_PICKAXE.getDefaultInstance();
        var iterator = event.getAffectedBlocks().iterator();
        while (iterator.hasNext()) {
            var pos = iterator.next();
            if (pos.getCenter().distanceToSqr(source.position()) > 6.25 || !FieldTools.canBreak(player, pos, tool)) {
                iterator.remove();
                continue;
            }
            if (ScanTargets.kind(level.getBlockState(pos)) == null) continue;
            iterator.remove(); // This deposit is resolved once here, never by vanilla explosion loot.
            var raw = FieldTools.specimen(player, pos);
            if (!level.destroyBlock(pos, false, player)) continue;
            if (level.random.nextBoolean()) FieldTools.drop(
                player,
                pos,
                FieldTools.clean(raw, 40 + level.random.nextInt(41))
            );
        }
    }
}
