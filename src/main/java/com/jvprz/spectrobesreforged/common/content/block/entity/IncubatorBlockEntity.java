package com.jvprz.spectrobesreforged.common.content.block.entity;

import com.jvprz.spectrobesreforged.common.feature.machine.GuardedMachine;
import com.jvprz.spectrobesreforged.common.content.block.IncubatorBlock;
import com.jvprz.spectrobesreforged.common.feature.cube.CubeAuras;
import com.jvprz.spectrobesreforged.common.feature.cube.PrismCube;
import com.jvprz.spectrobesreforged.common.feature.incubator.logic.AwakenedSpectrobes;
import com.jvprz.spectrobesreforged.common.feature.incubator.logic.AwakeningSignal;
import com.jvprz.spectrobesreforged.common.feature.incubator.logic.IncubatorAcoustics;
import com.jvprz.spectrobesreforged.common.feature.incubator.logic.IncubatorDelivery;
import com.jvprz.spectrobesreforged.common.feature.incubator.logic.IncubatorEffects;
import com.jvprz.spectrobesreforged.common.feature.incubator.logic.IncubatorListener;
import com.jvprz.spectrobesreforged.common.feature.incubator.menu.IncubatorMenu;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeSpecies;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.SpectrobeSpeciesRegistry;
import com.jvprz.spectrobesreforged.common.registry.ModBlockEntities;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.BlockPositionSource;
import net.minecraft.world.level.gameevent.DynamicGameEventListener;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventListener;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The incubator awakens a fossil into a Spectrobe.
 *
 * <p>Lifecycle: {@link #startAwakening} → {@value #MAX_PROGRESS} powered ticks listening to sound
 * (game vibrations, a nearby jukebox or the owner's microphone) → the Spectrobe is added to the
 * owner's Prizmod → a short transfer animation → idle. The sound captured on the last tick picks
 * the color variant.
 *
 * <p>What it hears is {@link IncubatorListener} (rules in {@link IncubatorAcoustics} / {@link AwakeningSignal}),
 * particles are {@link IncubatorEffects}, and handing the Spectrobe to its owner is {@link IncubatorDelivery}.
 */
public class IncubatorBlockEntity extends BlockEntity implements MenuProvider, net.minecraft.world.WorldlyContainer, GuardedMachine {

    private static final int FOSSIL_SLOT = 0;
    private static final int INVENTORY_SIZE = 1;

    private static final int MAX_PROGRESS = 200;

    private static final int SOUND_LISTENER_RADIUS = 16;

    /** Awakening notes are intentionally sparse so the incubator is not visually overloaded. */
    private static final int AWAKENING_PARTICLE_INTERVAL = 12;

    /** The final transfer lasts 30 ticks, about 1.5 seconds. */
    private static final int DELIVERY_DURATION_TICKS = 30;

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);

    // Awakening state (saved)
    @Nullable
    private UUID awakeningPlayerUuid;

    private boolean awakening = false;
    private int awakeningProgress = 0;
    private int capturedFrequency = 0;
    private int selectedColor = 0;

    // Delivery animation state (saved)
    private boolean deliveringSpectrobe = false;
    private int deliveryTicks = 0;
    private int deliveredFossilId;

    @Nullable
    private UUID deliveryPlayerUuid;
    private UUID viewerUuid;

    /** What it hears while awakening; only its microphone mode is saved. */
    private final IncubatorListener listener;

    private final DynamicGameEventListener<GameEventListener> dynamicGameEventListener = new DynamicGameEventListener<>(
        new SoundListener()
    );

    /** Synced to the menu: 0 awakening, 1 progress, 2 frequency, 3 color, 4 powered, 5 source, 6 delivered fossil + 1. */
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> awakening ? 1 : 0;
                case 1 -> awakeningProgress;
                case 2 -> capturedFrequency;
                case 3 -> selectedColor;
                case 4 -> energized(getBlockState()) ? 1 : 0;
                case 5 -> listener.source();
                case 6 -> deliveringSpectrobe ? deliveredFossilId + 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> awakening = value != 0;
                case 1 -> awakeningProgress = value;
                case 2 -> capturedFrequency = value;
                case 3 -> selectedColor = value;
                default -> {
                }
            }
        }

        @Override
        public int getCount() {
            return 7;
        }
    };

    public IncubatorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.INCUBATOR.get(), pos, state);
        this.listener = new IncubatorListener(pos);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level instanceof ServerLevel serverLevel) {
            this.dynamicGameEventListener.add(serverLevel);
        }
    }

    @Override
    public void setRemoved() {
        if (this.level instanceof ServerLevel serverLevel) {
            this.dynamicGameEventListener.remove(serverLevel);
        }
        super.setRemoved();
    }

    private static boolean isPowered(BlockState state) {
        return state.hasProperty(IncubatorBlock.POWERED) && state.getValue(IncubatorBlock.POWERED);
    }

    /** Redstone power, or a placed Iota cube nearby, which runs incubators without it. */
    private boolean energized(BlockState state) {
        return isPowered(state) || iotaCubeNear();
    }

    /** Same check the block uses before opening the menu. */
    public boolean isEnergized() {
        return energized(getBlockState());
    }

    private boolean iotaCubeNear() {
        return level != null && CubeAuras.near(level, worldPosition, PrismCube.IOTA);
    }

    // ---------------------------------------------------------------------------------------------
    // Ticking
    // ---------------------------------------------------------------------------------------------

    public static void tick(Level level, BlockPos pos, BlockState state, IncubatorBlockEntity incubator) {
        if (level.isClientSide) {
            return;
        }
        if(incubator.viewerUuid!=null) {
            var viewer=level.getPlayerByUUID(incubator.viewerUuid);
            if(viewer==null ||!viewer.isAlive() ||viewer.isSpectator() ||!incubator.stillValid(viewer)
                    ||!(viewer.containerMenu instanceof IncubatorMenu menu) ||menu.incubator()!=incubator)
                incubator.viewerUuid=null;
        }
        // The transfer animation runs on its own, independently of awakening and power.
        if (incubator.deliveringSpectrobe) {
            incubator.tickSpectrobeDelivery(level);
            return;
        }
        if (!incubator.awakening || !incubator.energized(state)) {
            return;
        }
        // Finished: keep retrying delivery every tick (e.g. while the owner is offline).
        if (incubator.awakeningProgress >= MAX_PROGRESS) {
            incubator.tryDeliverAwakenedSpectrobe(level);
            return;
        }

        // A placed Alpha cube nearby makes awakening 50% faster (one extra step every other tick).
        boolean alpha = CubeAuras.near(level, pos, PrismCube.ALPHA);
        incubator.awakeningProgress += alpha && incubator.awakeningProgress % 2 == 0 ? 2 : 1;
        incubator.setCapturedFrequency(incubator.listener.hear(level));

        if (
            level instanceof ServerLevel serverLevel && incubator.awakeningProgress % AWAKENING_PARTICLE_INTERVAL == 0
        ) {
            IncubatorEffects.awakeningNotes(serverLevel, incubator.getIncubatorCenter(), incubator.capturedFrequency);
        }

        if (incubator.awakeningProgress >= MAX_PROGRESS) {
            incubator.awakeningProgress = MAX_PROGRESS;
            // Lock the final color with the exact frequency captured on the last tick.
            incubator.selectedColor = IncubatorAcoustics.colorForFrequency(incubator.capturedFrequency);
            incubator.tryDeliverAwakenedSpectrobe(level);
            incubator.setChanged();
        } else if (level.getGameTime() % 20 == 0) {
            // Progress is saved about once a second instead of marking the chunk dirty every tick.
            incubator.setChanged();
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Delivery
    // ---------------------------------------------------------------------------------------------

    /**
     * Creates the Spectrobe and adds it to the owner's Prizmod. Returns false and leaves the
     * finished process waiting if the owner is offline; aborts if the fossil is not valid.
     */
    private boolean tryDeliverAwakenedSpectrobe(Level level) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return false;
        }
        if (this.awakeningPlayerUuid == null) {
            this.abortInvalidAwakening(null);
            return false;
        }
        ServerPlayer player = serverLevel.getServer().getPlayerList().getPlayer(this.awakeningPlayerUuid);
        // Never consume the fossil while the owner is offline.
        if (player == null) {
            return false;
        }

        ItemStack fossilStack = this.getItem(FOSSIL_SLOT);
        String speciesKey = AwakenedSpectrobes.speciesKey(fossilStack);
        SpectrobeSpecies species = speciesKey == null ? null : SpectrobeSpeciesRegistry.getByKey(speciesKey);
        if (species == null) {
            this.abortInvalidAwakening(player);
            return false;
        }

        IncubatorDelivery.award(player, species, this.selectedColor, fossilStack);
        // Consume the fossil only once the Spectrobe is safely in the Prizmod.
        this.items.set(FOSSIL_SLOT, ItemStack.EMPTY);
        IncubatorDelivery.announce(player, serverLevel, this.worldPosition, this.getIncubatorCenter(), species, this.selectedColor);
        this.deliveredFossilId = BuiltInRegistries.ITEM.getId(fossilStack.getItem());
        this.startSpectrobeDelivery(player);
        return true;
    }

    /** Stops without consuming the fossil when its species cannot be resolved. */
    private void abortInvalidAwakening(@Nullable ServerPlayer player) {
        if (player != null) {
            player.displayClientMessage(
                Component.translatable("message.spectrobesreforged.incubator.invalid_fossil"),
                false
            );
        }
        this.resetToIdle();
    }

    private void startSpectrobeDelivery(ServerPlayer player) {
        this.awakening = false;
        this.awakeningProgress = MAX_PROGRESS;
        this.deliveringSpectrobe = true;
        this.deliveryTicks = 0;
        this.deliveryPlayerUuid = player.getUUID();
        this.listener.reset();
        this.setChanged();
    }

    /** One step of the moving transfer packet from the incubator to the owner. */
    private void tickSpectrobeDelivery(Level level) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        // The Spectrobe is already in the Prizmod: if the owner left, just end the effect.
        ServerPlayer player =
            this.deliveryPlayerUuid == null
                ? null
                : serverLevel.getServer().getPlayerList().getPlayer(this.deliveryPlayerUuid);
        if (player == null || player.serverLevel() != serverLevel) {
            this.resetToIdle();
            return;
        }

        Vec3 start = this.getIncubatorCenter();
        Vec3 end = player.position().add(0.0, player.getBbHeight() * 0.65, 0.0);
        IncubatorEffects.transferPacket(
            serverLevel,
            IncubatorEffects.transferPosition(start, end, this.deliveryTicks, DELIVERY_DURATION_TICKS)
        );
        if (this.deliveryTicks == 0) {
            IncubatorEffects.transferLaunch(serverLevel, start);
        }

        this.deliveryTicks++;
        if (this.deliveryTicks > DELIVERY_DURATION_TICKS) {
            IncubatorEffects.transferArrival(serverLevel, end);
            this.resetToIdle();
            return;
        }
        this.setChanged();
    }

    // ---------------------------------------------------------------------------------------------
    // Sound input
    // ---------------------------------------------------------------------------------------------

    public void enableMicrophone() {
        listener.enableMicrophone();
        this.setChanged();
    }

    /** Accepts a microphone reading from the owner while awakening in microphone mode (throttled). */
    public boolean receiveMicrophone(Player player, int value) {
        if (
            !this.awakening ||
            this.awakeningProgress >= MAX_PROGRESS ||
            this.level == null ||
            !player.getUUID().equals(this.awakeningPlayerUuid)
        ) {
            return false;
        }
        return listener.receiveMicrophone(this.level.getGameTime(), value);
    }

    private void setCapturedFrequency(int frequency) {
        int clamped = IncubatorAcoustics.clampFrequency(frequency);
        if (this.capturedFrequency == clamped) {
            return;
        }
        this.capturedFrequency = clamped;
        this.selectedColor = IncubatorAcoustics.colorForFrequency(clamped);
        this.setChanged();
    }

    private Vec3 getIncubatorCenter() {
        BlockState state = this.getBlockState();
        return state.hasProperty(IncubatorBlock.FACING)
            ? IncubatorEffects.center(this.worldPosition, state.getValue(IncubatorBlock.FACING))
            : IncubatorEffects.center(this.worldPosition);
    }

    /** Feeds nearby vibrations into the signal while the powered incubator is awakening. */
    private final class SoundListener implements GameEventListener {

        private final PositionSource source = new BlockPositionSource(IncubatorBlockEntity.this.worldPosition);

        @Override
        public PositionSource getListenerSource() {
            return this.source;
        }

        @Override
        public int getListenerRadius() {
            return SOUND_LISTENER_RADIUS;
        }

        @Override
        public boolean handleGameEvent(
            ServerLevel level,
            Holder<GameEvent> gameEvent,
            GameEvent.Context context,
            Vec3 emitterPosition
        ) {
            // Only listen while awakening and powered, and stop once waiting for delivery.
            if (!awakening || awakeningProgress >= MAX_PROGRESS || !energized(getBlockState())) {
                return false;
            }
            // Opening this machine or changing its own redstone must not feed its meter.
            if (level.getBlockState(BlockPos.containing(emitterPosition)).getBlock() instanceof IncubatorBlock) {
                return false;
            }
            int frequency = IncubatorAcoustics.vibrationFrequency(
                VibrationSystem.getGameEventFrequency(gameEvent),
                emitterPosition.distanceTo(getIncubatorCenter()),
                SOUND_LISTENER_RADIUS
            );
            if (frequency <= 0) {
                return false;
            }
            listener.receiveImpulse(frequency, level.getGameTime());
            return true;
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Public state
    // ---------------------------------------------------------------------------------------------

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.spectrobesreforged.incubator");
    }

    public boolean isAwakening() {
        return this.awakening;
    }

    public int getAwakeningProgress() {
        return this.awakeningProgress;
    }

    /** Awakening progress from 0 to 100. */
    public int getAwakeningPercent() {
        return Math.clamp(this.awakeningProgress * 100 / MAX_PROGRESS, 0, 100);
    }

    public int getCapturedFrequency() {
        return this.capturedFrequency;
    }

    public int getSelectedColor() {
        return this.selectedColor;
    }

    @Nullable
    public UUID getAwakeningPlayerUuid() {
        return this.awakeningPlayerUuid;
    }

    @Override
    public boolean claim(Player player) {
        if(level==null ||level.isClientSide ||!player.isAlive() ||player.isSpectator() ||!stillValid(player))return false;
        UUID id=player.getUUID();
        if(viewerUuid!=null &&!viewerUuid.equals(id))return false;
        if(awakening &&!id.equals(awakeningPlayerUuid))return false;
        if(deliveringSpectrobe &&!id.equals(deliveryPlayerUuid))return false;
        viewerUuid=id;return true;
    }
    @Override
    public void release(Player player) {
        if(player.getUUID().equals(viewerUuid))viewerUuid=null;
    }
    public boolean canUse(Player player) {
        UUID id=player.getUUID();
        return player.isAlive() &&!player.isSpectator() &&stillValid(player) &&id.equals(viewerUuid)
                &&(!awakening ||id.equals(awakeningPlayerUuid))
                &&(!deliveringSpectrobe ||id.equals(deliveryPlayerUuid));
    }
    public boolean reserved() {return viewerUuid!=null ||awakening ||deliveringSpectrobe;}
    @Override
    public boolean canBreak(Player player) {
        if(GuardedMachine.bypass(player))return true;
        UUID owner=awakening?awakeningPlayerUuid:deliveringSpectrobe?deliveryPlayerUuid:viewerUuid;
        return owner==null ||owner.equals(player.getUUID());
    }

    public boolean startAwakening(Player player) {
        if (this.awakening || this.deliveringSpectrobe || this.getItem(FOSSIL_SLOT).isEmpty()) {
            return false;
        }
        if(!claim(player))return false;
        this.resetToIdle();
        this.awakening = true;
        this.awakeningPlayerUuid = player.getUUID();
        return true;
    }

    public void cancelAwakening() {
        this.resetToIdle();
    }

    /** Clears awakening, delivery and sound state; the fossil slot is left untouched. */
    private void resetToIdle() {
        this.awakening = false;
        this.awakeningProgress = 0;
        this.capturedFrequency = 0;
        this.selectedColor = 0;
        this.awakeningPlayerUuid = null;
        this.deliveringSpectrobe = false;
        this.deliveryTicks = 0;
        this.deliveryPlayerUuid = null;
        this.deliveredFossilId = 0;
        this.listener.reset();
        this.setChanged();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return claim(player)?new IncubatorMenu(containerId, inventory, this, this.data):null;
    }

    // ---------------------------------------------------------------------------------------------
    // Container
    // ---------------------------------------------------------------------------------------------

    @Override
    public int getContainerSize() {
        return INVENTORY_SIZE;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : this.items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return this.items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack removed = ContainerHelper.removeItem(this.items, slot, amount);
        if (!removed.isEmpty()) {
            this.setChanged();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack removed = ContainerHelper.takeItem(this.items, slot);
        if (!removed.isEmpty()) {
            this.setChanged();
        }
        return removed;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        // The fossil slot holds a single item.
        if (slot == FOSSIL_SLOT && stack.getCount() > 1) {
            stack = stack.copyWithCount(1);
        }
        this.items.set(slot, stack);
        this.setChanged();
    }

    private static final int[] NO_AUTOMATION_SLOTS=new int[0];
    @Override public int[] getSlotsForFace(net.minecraft.core.Direction side) {return NO_AUTOMATION_SLOTS;}
    @Override public boolean canPlaceItemThroughFace(int slot,ItemStack stack,net.minecraft.core.Direction side) {return false;}
    @Override public boolean canTakeItemThroughFace(int slot,ItemStack stack,net.minecraft.core.Direction side) {return false;}
    @Override public boolean canPlaceItem(int slot,ItemStack stack) {return false;}
    @Override public boolean canTakeItem(Container target,int slot,ItemStack stack) {return false;}

    @Override
    public boolean stillValid(Player player) {
        if (this.level == null || this.level.getBlockEntity(this.worldPosition) != this) {
            return false;
        }
        return (
            player.distanceToSqr(
                this.worldPosition.getX() + 0.5,
                this.worldPosition.getY() + 0.5,
                this.worldPosition.getZ() + 0.5
            ) <= 64.0
        );
    }

    @Override
    public void clearContent() {
        this.items.clear();
        this.setChanged();
    }

    // ---------------------------------------------------------------------------------------------
    // Persistence (tag names are part of the save format: do not rename)
    // ---------------------------------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("MicrophoneMode", this.listener.microphoneMode());
        if (this.deliveredFossilId > 0) {
            tag.putString(
                "DeliveredFossil",
                BuiltInRegistries.ITEM.getKey(Item.byId(this.deliveredFossilId)).toString()
            );
        }
        ContainerHelper.saveAllItems(tag, this.items, registries);
        if (this.awakeningPlayerUuid != null) {
            tag.putUUID("AwakeningPlayer", this.awakeningPlayerUuid);
        }
        tag.putBoolean("Awakening", this.awakening);
        tag.putInt("AwakeningProgress", this.awakeningProgress);
        tag.putInt("CapturedFrequency", this.capturedFrequency);
        tag.putInt("SelectedColor", this.selectedColor);
        tag.putBoolean("DeliveringSpectrobe", this.deliveringSpectrobe);
        tag.putInt("DeliveryTicks", this.deliveryTicks);
        if (this.deliveryPlayerUuid != null) {
            tag.putUUID("DeliveryPlayer", this.deliveryPlayerUuid);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        var fossilId = ResourceLocation.tryParse(tag.getString("DeliveredFossil"));
        this.deliveredFossilId =
            fossilId == null ? 0 : BuiltInRegistries.ITEM.getId(BuiltInRegistries.ITEM.get(fossilId));

        this.items.clear();
        ContainerHelper.loadAllItems(tag, this.items, registries);

        this.awakeningPlayerUuid = tag.hasUUID("AwakeningPlayer") ? tag.getUUID("AwakeningPlayer") : null;
        this.awakening = tag.getBoolean("Awakening");
        this.awakeningProgress = tag.getInt("AwakeningProgress");
        this.capturedFrequency = tag.getInt("CapturedFrequency");
        this.selectedColor = tag.getInt("SelectedColor");
        this.deliveringSpectrobe = tag.getBoolean("DeliveringSpectrobe");
        this.deliveryTicks = tag.getInt("DeliveryTicks");
        this.deliveryPlayerUuid = tag.hasUUID("DeliveryPlayer") ? tag.getUUID("DeliveryPlayer") : null;

        // Sound impulses and the jukebox reference are runtime-only and recalculated after loading.
        this.listener.restore(tag.getBoolean("MicrophoneMode"));
    }
}
