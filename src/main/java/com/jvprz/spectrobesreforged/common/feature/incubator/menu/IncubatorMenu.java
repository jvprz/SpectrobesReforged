package com.jvprz.spectrobesreforged.common.feature.incubator.menu;

import com.jvprz.spectrobesreforged.common.content.item.FossilItem;
import com.jvprz.spectrobesreforged.common.content.block.entity.IncubatorBlockEntity;
import com.jvprz.spectrobesreforged.common.registry.ModMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;

public class IncubatorMenu extends AbstractContainerMenu {

    private static final int INCUBATOR_SLOT_COUNT = 1;
    private static final int PLAYER_INVENTORY_START = 1;
    private static final int PLAYER_INVENTORY_END = 28;
    private static final int HOTBAR_START = 28;
    private static final int HOTBAR_END = 37;
    public static final int START_BUTTON_ID = 0;
    public static final int STOP_BUTTON_ID = 1;
    public static final int MICROPHONE_START_BUTTON_ID = 2;
    public static final int MICROPHONE_LEVEL_BASE = 32;

    private final Container incubatorContainer;
    private final ContainerData data;
    private final net.minecraft.world.inventory.DataSlot microphoneOwner=new net.minecraft.world.inventory.DataSlot() {
        private int synced;
        @Override public int get() { return synced; }
        @Override public void set(int value) { synced=value; }
    };
    public boolean canUseMicrophone() { return microphoneOwner.get()!=0; }


    public IncubatorMenu(int id, Inventory inventory) {
        this(
                id,
                inventory,
                new SimpleContainer(INCUBATOR_SLOT_COUNT),
                new SimpleContainerData(7)
        );
    }

    public IncubatorMenu(
            int id,
            Inventory inventory,
            Container incubatorContainer,
            ContainerData data
    ) {
        super(ModMenus.INCUBATOR_MENU.get(), id);

        checkContainerSize(
                incubatorContainer,
                INCUBATOR_SLOT_COUNT
        );
        checkContainerDataCount(data, 7);

        this.viewerId=inventory.player.getUUID();
        this.incubatorContainer = incubatorContainer;
        this.data = data;
        this.addDataSlots(data);
        this.addDataSlot(microphoneOwner);
        if(incubatorContainer instanceof IncubatorBlockEntity incubator)
            microphoneOwner.set(inventory.player.getUUID().equals(incubator.getAwakeningPlayerUuid())?1:0);

        this.addSlot(new Slot(
                incubatorContainer,
                0,
                100,
                62
        ) {
            @Override public boolean mayPlace(ItemStack stack) {
                return !isAwakening()&&!isDelivering()&&stack.getItem() instanceof FossilItem;
            }
            @Override
            public boolean mayPickup(Player player) {
                return !isAwakening()&&!isDelivering();
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }

            @Override
            public int getMaxStackSize(ItemStack stack) {
                return 1;
            }
        });

        addPlayerInventory(inventory);
        addPlayerHotbar(inventory);
    }

    @Override public void broadcastChanges() {
        if(incubatorContainer instanceof IncubatorBlockEntity incubator)
            microphoneOwner.set(viewerId.equals(incubator.getAwakeningPlayerUuid())?1:0);
        super.broadcastChanges();
    }
    private java.util.UUID viewerId;
    public boolean isAwakening() {
        return this.data.get(0) != 0;
    }

    public int getAwakeningProgress() {
        return this.data.get(1);
    }

    public int getCapturedFrequency() {
        return this.data.get(2);
    }

    public int getSelectedColor() {
        return this.data.get(3);
    }

    public boolean isPowered(){return data.get(4)!=0;}
    public int getSignalSource(){return data.get(5);}
    public int getDeliveredFossilId() { return Math.max(0, data.get(6) - 1); }
    public boolean isDelivering(){return data.get(6)!=0;}
    public boolean canStart() {
        ItemStack fossilStack = this.getSlot(0).getItem();

        return !fossilStack.isEmpty()
                && fossilStack.getItem() instanceof FossilItem
                && !this.isAwakening()&&this.isPowered()&&!this.isDelivering();
    }

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if(!player.isAlive()||player.isSpectator()||!stillValid(player))return false;
        if(buttonId>=MICROPHONE_LEVEL_BASE && buttonId<=MICROPHONE_LEVEL_BASE+16) {
            return incubatorContainer instanceof IncubatorBlockEntity incubator
                    &&incubator.receiveMicrophone(player,buttonId-MICROPHONE_LEVEL_BASE);
        }
        if(buttonId==STOP_BUTTON_ID){
            if(incubatorContainer instanceof IncubatorBlockEntity incubator&&incubator.isAwakening()
                    &&incubator.getAwakeningProgress()<200&&player.getUUID().equals(incubator.getAwakeningPlayerUuid())){
                incubator.cancelAwakening();return true;
            }
            return false;
        }
        if (buttonId != START_BUTTON_ID && buttonId != MICROPHONE_START_BUTTON_ID) {
            return false;
        }

        if (!this.canStart()) {
            return false;
        }

        if (this.incubatorContainer instanceof IncubatorBlockEntity incubator) {
            if (!incubator.startAwakening(player)) {
                return false;
            }

            if(buttonId==MICROPHONE_START_BUTTON_ID)incubator.enableMicrophone();
            player.displayClientMessage(
                    Component.translatable(
                            "message.spectrobesreforged.incubator.start_test"
                    ),
                    false
            );

            return true;
        }

        return false;
    }

    private void addPlayerInventory(Inventory inventory) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                this.addSlot(new Slot(
                        inventory,
                        column + row * 9 + 9,
                        28 + column * 18,
                        166 + row * 18
                ));
            }
        }
    }

    private void addPlayerHotbar(Inventory inventory) {
        for (int column = 0; column < 9; column++) {
            this.addSlot(new Slot(
                    inventory,
                    column,
                    28 + column * 18,
                    224
            ));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return this.incubatorContainer.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot sourceSlot = this.slots.get(index);

        if (index == 0
                && this.incubatorContainer instanceof IncubatorBlockEntity incubator
                && incubator.isAwakening()) {
            return ItemStack.EMPTY;
        }

        if (!sourceSlot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack sourceStack = sourceSlot.getItem();
        ItemStack originalStack = sourceStack.copy();

        if (index == 0) {
            if (!this.moveItemStackTo(
                    sourceStack,
                    PLAYER_INVENTORY_START,
                    HOTBAR_END,
                    true
            )) {
                return ItemStack.EMPTY;
            }
        }

        else if (sourceStack.getItem() instanceof FossilItem) {
            if (!this.moveItemStackTo(
                    sourceStack,
                    0,
                    INCUBATOR_SLOT_COUNT,
                    false
            )) {
                return ItemStack.EMPTY;
            }
        }

        else if (index >= PLAYER_INVENTORY_START
                && index < PLAYER_INVENTORY_END) {

            if (!this.moveItemStackTo(
                    sourceStack,
                    HOTBAR_START,
                    HOTBAR_END,
                    false
            )) {
                return ItemStack.EMPTY;
            }
        }

        else if (index >= HOTBAR_START
                && index < HOTBAR_END) {

            if (!this.moveItemStackTo(
                    sourceStack,
                    PLAYER_INVENTORY_START,
                    PLAYER_INVENTORY_END,
                    false
            )) {
                return ItemStack.EMPTY;
            }
        }

        else {
            return ItemStack.EMPTY;
        }

        if (sourceStack.isEmpty()) {
            sourceSlot.setByPlayer(ItemStack.EMPTY);
        } else {
            sourceSlot.setChanged();
        }

        if (sourceStack.getCount() == originalStack.getCount()) {
            return ItemStack.EMPTY;
        }

        sourceSlot.onTake(player, sourceStack);
        return originalStack;
    }
}