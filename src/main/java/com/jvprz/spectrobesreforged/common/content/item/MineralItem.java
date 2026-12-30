package com.jvprz.spectrobesreforged.common.content.item;

import com.jvprz.spectrobesreforged.common.content.item.data.ItemData;
import com.jvprz.spectrobesreforged.common.config.Config;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.feature.cube.PrismCube;
import com.jvprz.spectrobesreforged.common.feature.prizmod.PrizmodSync;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.PrizmodData;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.SpectrobeEntry;
import com.jvprz.spectrobesreforged.common.feature.prizmod.trade.PrizmodTrades;
import com.jvprz.spectrobesreforged.common.feature.progression.ModProgression;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.ai.MineralFetch;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SaveKeys;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeSpecies;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.SpectrobeSpeciesRegistry;
import com.jvprz.spectrobesreforged.common.feature.training.MedalSprites;
import com.jvprz.spectrobesreforged.common.feature.training.SpectrobeLevels;
import com.jvprz.spectrobesreforged.common.feature.training.SpectrobeTraining;
import com.jvprz.spectrobesreforged.common.registry.ModAttachments;
import com.jvprz.spectrobesreforged.common.registry.ModEffects;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public class MineralItem extends Item {

    private final Integer health;
    private final Integer attack;
    private final Integer defense;

    private final boolean healthMax;
    private final boolean attackMax;
    private final boolean defenseMax;

    private final String description;

    public MineralItem(
        Properties properties,
        Integer health,
        boolean healthMax,
        Integer attack,
        boolean attackMax,
        Integer defense,
        boolean defenseMax,
        String description
    ) {
        super(properties);
        this.health = health;
        this.attack = attack;
        this.defense = defense;

        this.healthMax = healthMax;
        this.attackMax = attackMax;
        this.defenseMax = defenseMax;

        this.description = description;
    }

    @Override
    public InteractionResult interactLivingEntity(
        ItemStack stack,
        Player player,
        LivingEntity target,
        InteractionHand hand
    ) {
        if (player.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }

        if (!(player instanceof ServerPlayer sp) || !(player.level() instanceof ServerLevel)) {
            return InteractionResult.PASS;
        }

        if (!(target instanceof SpectrobeEntity spectrobe)) {
            return InteractionResult.PASS;
        }

        var owner = spectrobe.getOwner().orElse(null);
        if (owner == null || !owner.getUUID().equals(sp.getUUID())) {
            sp.displayClientMessage(
                Component.translatable("message.spectrobesreforged.not_your_spectrobe").withStyle(ChatFormatting.RED),
                true
            );
            return InteractionResult.CONSUME;
        }

        if (!spectrobe.isFromPrizmod()) {
            sp.displayClientMessage(
                Component.translatable("message.spectrobesreforged.not_linked").withStyle(ChatFormatting.RED),
                true
            );
            return InteractionResult.CONSUME;
        }

        UUID spectrobeId = spectrobe.entryId();

        feedTo(sp, spectrobeId, stack, spectrobe);
        return InteractionResult.CONSUME;
    }

    public boolean feedTo(ServerPlayer sp, UUID spectrobeId, ItemStack stack, SpectrobeEntity spectrobe) {
        if(PrizmodTrades.isTrading(sp))return false;
        if (stack.isEmpty() || stack.getItem() != this) return false;
        PrizmodData data = sp.getData(ModAttachments.PRIZMOD.get());
        var found = data.findAnywhere(spectrobeId);
        if (found.isEmpty()) {
            sp.displayClientMessage(
                Component.translatable("message.spectrobesreforged.data_not_found").withStyle(ChatFormatting.RED),
                true
            );
            return false;
        }

        SpectrobeEntry entry = found.get();
        SpectrobeSpecies species = SpectrobeSpeciesRegistry.getByKey(entry.species());
        if (species == null) {
            sp.displayClientMessage(
                Component.translatable("message.spectrobesreforged.unknown_species", entry.species()).withStyle(
                    ChatFormatting.RED
                ),
                true
            );
            return false;
        }

        int xpGain = SpectrobeLevels.mineralXp(
            entry,
            SpectrobeLevels.mineralPercent(
                net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(this).getPath()
            )
        );
        int oldHp = entry.hp();
        int oldAtk = entry.atk();
        int oldDef = entry.def();

        int baseHp = oldHp - entry.mineralHpBonus();
        int baseAtk = oldAtk - entry.mineralAtkBonus();
        int baseDef = oldDef - entry.mineralDefBonus();

        int newHp = applyStat(
            oldHp,
            SpectrobeLevels.boosted(
                species.stats().hp().base(),
                entry.excavationQuality()
            ),
            SpectrobeLevels.boosted(
                species.stats().hp().max(),
                entry.excavationQuality()
            ),
            health,
            healthMax
        );

        int newAtk = applyStat(
            oldAtk,
            SpectrobeLevels.boosted(
                species.stats().attack().base(),
                entry.excavationQuality()
            ),
            SpectrobeLevels.boosted(
                species.stats().attack().max(),
                entry.excavationQuality()
            ),
            attack,
            attackMax
        );

        int newDef = applyStat(
            oldDef,
            SpectrobeLevels.boosted(
                species.stats().defense().base(),
                entry.excavationQuality()
            ),
            SpectrobeLevels.boosted(
                species.stats().defense().max(),
                entry.excavationQuality()
            ),
            defense,
            defenseMax
        );

        int newHpBonus = newHp - baseHp;
        int newAtkBonus = newAtk - baseAtk;
        int newDefBonus = newDef - baseDef;

        boolean changed = newHp != oldHp || newAtk != oldAtk || newDef != oldDef;

        if (!changed && xpGain == 0) {
            sp.displayClientMessage(
                Component.translatable("message.spectrobesreforged.no_effect").withStyle(ChatFormatting.YELLOW),
                true
            );
            return false;
        }

        int hpDelta = newHp - oldHp;
        int newHpCur = entry.isDead() ? 0 : clamp(entry.hpCur() + hpDelta, 0, newHp);

        SpectrobeEntry updated = new SpectrobeEntry(
            entry.id(),
            entry.species(),
            entry.color(),
            entry.stage(),
            entry.level(),
            newHp,
            newHpCur,
            newAtk,
            newDef,
            entry.mineralsFed() + 1,
            newHpBonus,
            newAtkBonus,
            newDefBonus,
            entry.progress()
        );

        updated = SpectrobeLevels.award(updated, xpGain, species);
        return finishFeeding(sp, entry, updated, stack, spectrobe);
    }

    protected boolean finishFeeding(
        ServerPlayer sp,
        SpectrobeEntry entry,
        SpectrobeEntry updated,
        ItemStack stack,
        SpectrobeEntity spectrobe
    ) {
        if(PrizmodTrades.isTrading(sp))return false;
        if (ModEffects.has(sp, PrismCube.GAMMA)) {
            long gained = SpectrobeLevels.totalXp(updated)
                - SpectrobeLevels.totalXp(entry);
            if (gained >= 5) updated = SpectrobeLevels.award(
                updated, (int) Math.min(Integer.MAX_VALUE, gained / 5),
                SpectrobeSpeciesRegistry.getByKey(updated.species()));
        }
        var data = sp.getData(ModAttachments.PRIZMOD.get());
        data.replaceEntry(entry.id(), updated);
        if (spectrobe != null && Config.livingCompanions()) {
            MineralFetch.react(spectrobe, true);
            spectrobe.reactToCare(true);
        }
        ModProgression.award(sp, "feed");

        SpectrobeTraining.syncActive(sp, updated);
        double fx = spectrobe == null ? sp.getX() : spectrobe.getX(),
            fy = spectrobe == null ? sp.getY() : spectrobe.getY(),
            fz = spectrobe == null ? sp.getZ() : spectrobe.getZ();
        if (sp.level() instanceof ServerLevel sl) {
            // sonido de comer
            float pitch = 1.15F + sl.random.nextFloat() * 0.2F;

            sl.playSound(null, sp.blockPosition(), ModSounds.sfx("mineral.feed"), SoundSource.PLAYERS, 0.9F, pitch);

            // partículas del mineral
            sl.sendParticles(
                new ItemParticleOption(ParticleTypes.ITEM, stack.copyWithCount(1)),
                fx,
                fy + 0.7,
                fz,
                10,
                0.2,
                0.2,
                0.2,
                0.02
            );

            // pequeño brillo mágico
            sl.sendParticles(ParticleTypes.GLOW, fx, fy + 0.8, fz, 4, 0.25, 0.25, 0.25, 0.01);
        }

        boolean kept = ModEffects.has(sp, PrismCube.BETA) && sp.getRandom().nextInt(10) == 0;
        if (!sp.getAbilities().instabuild && !kept) {
            stack.shrink(1);
        }
        if (kept && sp.level() instanceof ServerLevel keptLevel)
            keptLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, fx, fy + 0.9, fz, 6, 0.25, 0.2, 0.25, 0.01);

        PrizmodSync.sync(sp, data);
        SpectrobeTraining.levelled(sp, entry, updated);
        return true;
    }

    private static int applyStat(int currentValue, int baseValue, int maxValue, Integer delta, boolean setToMax) {
        if (setToMax) {
            return Math.max(currentValue, maxValue);
        }

        if (delta == null) {
            return currentValue;
        }

        return clamp(currentValue + delta, baseValue, Math.max(maxValue, currentValue));
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override
    public Component getName(ItemStack stack) {
        var name = Component.empty().append(super.getName(stack));
        if (ItemData.cooperative(stack)) name.append(
            Component.literal(" ").append(
                MedalSprites.cooperative()
            )
        );
        return name;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (ItemData.cooperative(stack)) tooltip.add(
            Component.translatable("tooltip.spectrobesreforged.excavation_cooperative").withStyle(ChatFormatting.AQUA)
        );

        addStatLine(tooltip, health, healthMax, "tooltip.spectrobesreforged.minergy.health", ChatFormatting.GREEN);
        addStatLine(tooltip, attack, attackMax, "tooltip.spectrobesreforged.minergy.attack", ChatFormatting.RED);
        addStatLine(tooltip, defense, defenseMax, "tooltip.spectrobesreforged.minergy.defense", ChatFormatting.BLUE);

        int xpPercent = SpectrobeLevels.mineralPercent(
            net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(this).getPath()
        );
        if (xpPercent > 0) tooltip.add(
            Component.translatable("tooltip.spectrobesreforged.training_xp", xpPercent).withStyle(ChatFormatting.AQUA)
        );
        tooltip.add(Component.empty());
        tooltip.add(Component.translatable(description).withStyle(ChatFormatting.GRAY));

        super.appendHoverText(stack, context, tooltip, flag);
    }

    private static void addStatLine(
        List<Component> tooltip,
        Integer value,
        boolean isMax,
        String label,
        ChatFormatting positiveColor
    ) {
        if (value == null && !isMax) return;

        if (isMax) {
            tooltip.add(
                Component.translatable(
                    "tooltip.spectrobesreforged.mineral_max",
                    Component.translatable(label)
                ).withStyle(ChatFormatting.GOLD)
            );
            return;
        }

        if (value == 0) return;

        String sign = value > 0 ? "+" : "";
        ChatFormatting color = value > 0 ? positiveColor : ChatFormatting.DARK_GRAY;

        tooltip.add(
            Component.translatable(
                "tooltip.spectrobesreforged.mineral_delta",
                sign + value,
                Component.translatable(label)
            ).withStyle(color)
        );
    }
}
