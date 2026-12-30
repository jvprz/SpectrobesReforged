package com.jvprz.spectrobesreforged.common.feature.excavation;

import com.jvprz.spectrobesreforged.common.content.block.entity.ExcavationTableBlockEntity;
import com.jvprz.spectrobesreforged.common.content.item.RawFossilItem;
import com.jvprz.spectrobesreforged.common.network.S2CExcavationBoard;
import com.jvprz.spectrobesreforged.common.registry.ModMenus;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

public final class ExcavationMenu extends AbstractContainerMenu {

    private final Container container;
    private final ContainerData data;
    private final Player viewer;
    private final DataSlot access=DataSlot.standalone();
    /** Button ids sent to {@link #clickMenuButton}; participant buttons add the participant's index. */
    public static final int EXTRACT = 0, START = 2, CLOSE_ROOM = 10, OPEN_ROOM = 11, ACCEPT = 20, DISMISS = 30;
    /** The synced access bits; see ExcavationTableBlockEntity.accessFlags. */
    public int access() {return access.get();}
    public boolean sessionLeader() {return (access.get()&2)!=0;}
    public boolean multiplayer() {return (access.get()&128)!=0;}
    public boolean shared() {return (access.get()&4)!=0;}
    /** A piece is being dug: the Inventario tab stays locked until it is extracted or breaks. */
    public boolean started() {return (access.get()&64)!=0;}
    /** This player asked to join and waits for the leader. */
    public boolean waiting() {return (access.get()&256)!=0;}
    private boolean allowed(int bit) {return (access.get()&bit)!=0;}
    @Override public void broadcastChanges() {
        if(table()!=null)access.set(table().accessFlags(viewer));
        super.broadcastChanges();
        syncBoard();
    }
    @Override public void sendAllDataToRemote() {
        super.sendAllDataToRemote();
        boardSent=false;
        syncBoard();
    }

    /** Server: the board last sent to this viewer. Client: the board received from the server. */
    private final byte[] cells=new byte[ExcavationPuzzle.CELLS];
    private byte[] current;
    private int[] changed;
    private boolean boardSent;
    /** Beyond this many changed cells a full board is smaller than index/value pairs. */
    private static final int FULL_BOARD_THRESHOLD=ExcavationPuzzle.CELLS/3;

    private void syncBoard() {
        var table=table();
        if(table==null ||!(viewer instanceof ServerPlayer player))return;
        if(current==null) {current=new byte[ExcavationPuzzle.CELLS];changed=new int[ExcavationPuzzle.CELLS];}
        table.copyBoard(current);
        if(!boardSent) {
            System.arraycopy(current,0,cells,0,cells.length);
            boardSent=true;
            PacketDistributor.sendToPlayer(player,S2CExcavationBoard.full(containerId,cells.clone()));
            return;
        }
        int count=0;
        for(int i=0;i<cells.length;i++)if(current[i]!=cells[i]) {cells[i]=current[i];changed[count++]=i;}
        if(count==0)return;
        if(count>FULL_BOARD_THRESHOLD) {
            PacketDistributor.sendToPlayer(player,S2CExcavationBoard.full(containerId,cells.clone()));
            return;
        }
        int[] indices=java.util.Arrays.copyOf(changed,count);
        byte[] values=new byte[count];
        for(int i=0;i<count;i++)values[i]=cells[indices[i]];
        PacketDistributor.sendToPlayer(player,S2CExcavationBoard.delta(containerId,indices,values));
    }

    /** Client: applies a board packet from the server. */
    public void applyBoard(S2CExcavationBoard packet) {
        if(packet.full())for(int i=0;i<cells.length;i++)applyCell(i,packet.values()[i]&255);
        else for(int i=0;i<packet.indices().length;i++)applyCell(packet.indices()[i],packet.values()[i]&255);
    }

    /** Client: a changed buried silhouette invalidates the cached specimen bounds. */
    public void applyCell(int index,int value) {
        if(((cells[index]^value)&ExcavationPuzzle.FOSSIL)!=0)specimenRevision++;
        if(cells[index]!=(byte)value)boardRevision++;
        cells[index]=(byte)value;
    }
    private long boardRevision;
    /** Client: bumps whenever any cell changes, so the board picture is redrawn only then. */
    public long boardRevision() { return boardRevision; }
    private long specimenRevision;
    public long specimenRevision() { return specimenRevision; }
    private boolean playerInventoryVisible = true;
    private java.util.List<ExcavationCoop.Cursor> coop = java.util.List.of();
    private final ExcavationCursorMotion cursorMotion=new ExcavationCursorMotion();
    public ExcavationCursorMotion.Point cursorPosition(java.util.UUID player) {
        return cursorMotion.position(player,net.minecraft.Util.getMillis());
    }

    public void setCoop(java.util.List<ExcavationCoop.Cursor> cursors) {
        coop = java.util.List.copyOf(cursors);
        cursorMotion.update(coop,net.minecraft.Util.getMillis());
    }

    public java.util.List<ExcavationCoop.Cursor> coop() {
        return coop;
    }

    public ExcavationCoop.Cursor toolOwner(int tool) {
        return coop
            .stream()
            .filter(c -> c.using() && c.tool() == tool)
            .findFirst()
            .orElse(null);
    }

    public void showPlayerInventory(boolean visible) {
        playerInventoryVisible = visible;
    }

    public boolean playerInventoryVisible() {
        return playerInventoryVisible;
    }

    public ExcavationMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(2), new SimpleContainerData(ExcavationTableBlockEntity.DATA_COUNT));
    }

    public ExcavationMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(ModMenus.EXCAVATION_MENU.get(), id);
        this.container = container;
        this.viewer=inventory.player;
        if(table()!=null)access.set(table().accessFlags(viewer));
        this.data = data;
        checkContainerSize(container, 2);
        checkContainerDataCount(data, ExcavationTableBlockEntity.DATA_COUNT);
        addSlot(
            new Slot(container, 0, 124, 40) {
                @Override public boolean isActive() {return playerInventoryVisible &&container.getItem(1).isEmpty();}
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return (table()!=null?table().canInsert(viewer):allowed(8)) &&ExcavationSpecimen.accepts(stack);
                }
                @Override public boolean mayPickup(Player player) {
                    return table()!=null?table().canTake(player,0):allowed(16);
                }
                @Override public void setByPlayer(ItemStack stack,ItemStack previous) {
                    super.setByPlayer(stack,previous);
                    if(table()!=null &&!stack.isEmpty())table().insertedBy(viewer);
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            }
        );
        addSlot(
            new Slot(container, 1, 124, 40) {
                @Override public boolean isActive() {return playerInventoryVisible &&!container.getItem(1).isEmpty();}
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
                @Override public boolean mayPickup(Player player) {
                    return table()!=null?table().canTake(player,1):allowed(32);
                }
            }
        );
        for (int row = 0; row < 3; row++) for (int column = 0; column < 9; column++) addSlot(
            new Slot(inventory, column + row * 9 + 9, 52 + column * 18, 109 + row * 18) {
                @Override
                public boolean isActive() {
                    return playerInventoryVisible;
                }
            }
        );
        for (int column = 0; column < 9; column++) addSlot(
            new Slot(inventory, column, 52 + column * 18, 167) {
                @Override
                public boolean isActive() {
                    return playerInventoryVisible;
                }
            }
        );
        addDataSlots(data);
        addDataSlot(access);
    }

    /** The table this player is working at through the menu with this id, or null if that menu is not open. */
    public static ExcavationTableBlockEntity tableOf(ServerPlayer player, int containerId) {
        return player.containerMenu instanceof ExcavationMenu menu && menu.containerId == containerId &&
            menu.stillValid(player) ? menu.table() : null;
    }

    public ExcavationTableBlockEntity table() {
        return container instanceof ExcavationTableBlockEntity table ? table : null;
    }

    public int value(int index) {
        return data.get(index);
    }

    public int cell(int index) {
        return index>=0 &&index<cells.length?cells[index]&255:0;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (table() != null) table().release(player);
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (!player.isAlive() || player.isSpectator() || !stillValid(player)) return false;
        if(table()==null)return false;
        var table=table();
        if(button==CLOSE_ROOM ||button==OPEN_ROOM)return table.chooseAccess(player,button==OPEN_ROOM);
        if(button==START)return table.start(player);
        if(button>=ACCEPT &&button<DISMISS+10) {
            var list=table.participants();int index=button%10;
            if(index>=list.size())return false;
            return button<DISMISS?table.accept(player,list.get(index)):table.dismiss(player,list.get(index));
        }
        return button == EXTRACT &&table.extract(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if(index<0 ||index>=slots.size())return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if(!slot.mayPickup(player))return ItemStack.EMPTY;
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack original = slot.getItem();
        if (index == 0 && table() != null) table().flush();
        ItemStack copy = original.copy();
        if (index < 2) {
            if (!moveItemStackTo(original, 2, slots.size(), true)) return ItemStack.EMPTY;
        } else if (ExcavationSpecimen.accepts(original)) {
            if (!moveItemStackTo(original, 0, 1, false)) return ItemStack.EMPTY;
        } else return ItemStack.EMPTY;
        if (original.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, original);
        return copy;
    }
}
