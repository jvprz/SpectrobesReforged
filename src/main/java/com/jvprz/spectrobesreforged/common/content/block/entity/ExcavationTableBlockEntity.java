package com.jvprz.spectrobesreforged.common.content.block.entity;

import com.jvprz.spectrobesreforged.common.content.item.data.ItemData;
import com.jvprz.spectrobesreforged.common.registry.ModComponents;
import com.jvprz.spectrobesreforged.common.content.item.data.ExcavationResult;
import com.jvprz.spectrobesreforged.common.feature.machine.GuardedMachine;
import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.item.*;
import com.jvprz.spectrobesreforged.common.feature.cube.PrismCube;
import com.jvprz.spectrobesreforged.common.feature.excavation.*;
import com.jvprz.spectrobesreforged.common.feature.excavation.CarriedTools;
import com.jvprz.spectrobesreforged.common.feature.progression.ModProgression;
import com.jvprz.spectrobesreforged.common.feature.progression.MultiplayerProgression;
import com.jvprz.spectrobesreforged.common.network.S2CExcavationCoop;
import com.jvprz.spectrobesreforged.common.registry.ModAttachments;
import com.jvprz.spectrobesreforged.common.registry.ModBlockEntities;
import com.jvprz.spectrobesreforged.common.registry.ModEffects;
import com.jvprz.spectrobesreforged.common.registry.ModMineralLoot;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import com.jvprz.spectrobesreforged.common.registry.ModVillagers;
import java.util.UUID;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class ExcavationTableBlockEntity extends BlockEntity implements net.minecraft.world.WorldlyContainer, MenuProvider, GuardedMachine {

    public static final int ROTATION_DATA = 19,
        HEADERS = 20,
        /** Container data carries only the headers; board cells travel in S2CExcavationBoard packets. */
        DATA_COUNT = HEADERS;
    private final NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);
    private ExcavationPuzzle puzzle;
    private int specimenRotation;
    private String specimenKey = "",
        resultPath = "";
    private UUID viewer, inputOwner, outputOwner;
    private final ExcavationAccess access=new ExcavationAccess();
    private int status, lastReward, feedback;
    /** Someone pressed Excavar on the current piece: the clock runs and the Inventario tab locks until it ends. */
    private boolean started;
    private final ExcavationCoop coop = new ExcavationCoop();
    private final ExcavationCursorSync cursorSync = new ExcavationCursorSync();
    private final java.util.Set<UUID> contributors = new java.util.HashSet<>();
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            ensurePuzzle();
            return switch (i) {
                case 0 -> status == 2 || puzzle == null ? 0 : puzzle.percent();
                case 1 -> puzzle == null ? 0 : puzzle.integrity();
                case 2 -> puzzle == null ? 0 : Math.min(32000, puzzle.elapsedTicks() / 20);
                case 3 -> !items.get(1).isEmpty() ? 3 : status;
                case 4 -> status != 1 || resultPath.isEmpty() ? 0 : BuiltInRegistries.ITEM.getId(result().getItem());
                case 5 -> puzzle == null ? 0 : puzzle.stress();
                case 6 -> puzzle == null ? 0 : puzzle.heat();
                case 7 -> puzzle == null ? 0 : puzzle.gas();
                case 8 -> puzzle == null ? 4 : puzzle.repairsLeft();
                case 9 -> puzzle == null ? 0 : puzzle.overburden();
                case 10 -> puzzle == null ? 0 : puzzle.terrain();
                case 11 -> progress() == null ? 1 : progress().level();
                case 12 -> progress() == null ? 0 : progress().progress();
                case 13 -> progress() != null && progress().knows(resultPath) ? 1 : 0;
                case 14 -> lastReward;
                case 15 -> puzzle != null && puzzle.automatic() ? 1 : 0;
                case 16 -> puzzle != null && puzzle.crowned() && resultPath.endsWith("_fossil") ? 1 : 0;
                case 17 -> feedback;
                case 18 -> puzzle == null ? 0 : puzzle.rock();
                case ROTATION_DATA -> specimenRotation;
                default -> 0;
            };
        }

        @Override
        public void set(int i, int value) {}

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };
    private ItemStack displayStack = ItemStack.EMPTY;
    /** The slot 0 stack that last failed to make a board; skipped until the slot holds another stack. */
    private ItemStack rejectedSpecimen;

    /** Copies the board as shown to viewers; {@link ExcavationMenu} diffs it and sends board packets. */
    public void copyBoard(byte[] out) {
        ensurePuzzle();
        boolean visible = status == 1 && puzzle != null;
        for (int i = 0; i < ExcavationPuzzle.CELLS; i++) out[i] = visible ? (byte) puzzle.cell(i) : 0;
    }

    /** Only the visible single item is synchronized to chunk watchers, never the excavation board. */
    private ItemStack visibleStack() {
        ItemStack source = items.get(1).isEmpty() ? items.get(0) : items.get(1);
        if (source.isEmpty()) return ItemStack.EMPTY;
        ItemStack copy = source.copyWithCount(1);
        // Nothing about the specimen either: what it holds is found by digging.
        ItemData.migrate(copy);
        copy.remove(ModComponents.EXCAVATION_BOARD.get());
        copy.remove(ModComponents.SPECIMEN.get());
        copy.remove(ModComponents.EXCAVATION_SITE.get());
        copy.remove(ModComponents.EXCAVATION_RESULT.get());
        return copy;
    }

    public ItemStack displayStack() {
        return level != null && level.isClientSide ? displayStack : visibleStack();
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (level != null && !level.isClientSide) {
            ItemStack visible = visibleStack();
            if (!ItemStack.matches(displayStack, visible)) {
                displayStack = visible;
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
            }
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ItemStack visible = visibleStack();
        // Chunk-load synchronization must seed the comparison cache too. Otherwise
        // collecting a loaded item compares EMPTY to EMPTY and leaves a ghost on clients.
        displayStack = visible.copy();
        if (!visible.isEmpty()) tag.put("DisplayItem", visible.save(registries));
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        displayStack = tag.contains("DisplayItem")
            ? ItemStack.parseOptional(registries, tag.getCompound("DisplayItem"))
            : ItemStack.EMPTY;
    }

    @Override
    public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(
        net.minecraft.network.Connection connection,
        net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet,
        HolderLookup.Provider registries
    ) {
        handleUpdateTag(packet.getTag(), registries);
    }

    public ExcavationTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.EXCAVATION_TABLE.get(), pos, state);
    }

    public ContainerData data() {
        return data;
    }

    private ExcavationProgress progress() {
        Player player = level == null || viewer == null ? null : level.getPlayerByUUID(viewer);
        return player == null ? null : player.getData(ModAttachments.EXCAVATION.get());
    }

    @Override
    public boolean claim(Player player) {
        if (level == null || !player.isAlive() || player.isSpectator() || !stillValid(player)) return false;
        UUID id = player.getUUID();
        if (coop.isEmpty()) {
            if ((inputOwner != null || outputOwner != null) && !id.equals(inputOwner) && !id.equals(outputOwner))
                return false;
            access.begin(id);
            if (!items.get(0).isEmpty() && inputOwner == null) inputOwner = id;
            if (!items.get(1).isEmpty() && outputOwner == null) outputOwner = id;
        } else if (!access.join(id)) return false;
        if (!coop.add(id, player.getGameProfile().getName())) {
            access.leave(id);
            return false;
        }
        if (viewer == null) viewer = player.getUUID();
        return true;
    }

    /** Why {@link #claim} turned this player away. */
    public Component denial(Player player) {
        var leader = access.leader() == null || level == null ? null : level.getPlayerByUUID(access.leader());
        if (!coop.isEmpty() && !access.shared() && leader != null)
            return Component.translatable("message.spectrobesreforged.excavation_private", leader.getGameProfile().getName());
        return Component.translatable("message.spectrobesreforged.excavation_busy");
    }

    @Override
    public void release(Player player) {
        flush();
        UUID id = player.getUUID();
        if (level != null && !level.isClientSide) handBack(player);
        coop.leave(id);
        cursorSync.forget(id);
        if (id.equals(viewer)) viewer = coop.viewers().stream().filter(access::member).filter(v -> !v.equals(id))
            .findFirst().orElse(coop.viewers().stream().findFirst().orElse(null));
        for (UUID dropped : access.leave(id)) sendAway(dropped, "excavation_closed");
    }

    /** Leader: opens the room (others may ask to join) or closes it, sending every guest away. */
    public boolean chooseAccess(Player player, boolean shared) {
        if (!coop.contains(player.getUUID()) || !stillValid(player)) return false;
        var removed = access.setShared(player.getUUID(), shared);
        if (removed == null) return false;
        for (UUID id : removed) sendAway(id, "excavation_closed");
        return true;
    }

    /** Leader: lets a pending player in. */
    public boolean accept(Player leader, UUID id) {
        return coop.contains(leader.getUUID()) && access.accept(leader.getUUID(), id);
    }

    /** Leader: turns down a request or expels a guest. */
    public boolean dismiss(Player leader, UUID id) {
        if (!coop.contains(leader.getUUID())) return false;
        boolean request = access.role(id) == ExcavationAccess.REQUEST;
        if (!access.remove(leader.getUUID(), id)) return false;
        sendAway(id, request ? "excavation_rejected" : "excavation_expelled");
        return true;
    }

    /** The leader's participant list as clients see it: leader, guests, then requests. */
    public java.util.List<UUID> participants() {
        return access.order().stream().filter(coop::contains).toList();
    }

    /**
     * Closes the table for a player who no longer belongs to the session and gives back the piece they left in it.
     */
    private void sendAway(UUID id, String message) {
        if (level == null) return;
        var player = level.getPlayerByUUID(id);
        coop.leave(id);
        cursorSync.forget(id);
        returnPiece(id, player);
        if (player instanceof ServerPlayer server) {
            server.displayClientMessage(Component.translatable("message.spectrobesreforged." + message), true);
            server.playNotifySound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BASS.value(),
                net.minecraft.sounds.SoundSource.PLAYERS, .6F, .8F);
            if (server.containerMenu instanceof ExcavationMenu menu && menu.table() == this) server.closeContainer();
        }
    }

    /** A piece left by {@code id} goes back to them raw (an expelled player never loses it), or drops at the table. */
    private void returnPiece(UUID id, Player player) {
        if (id.equals(inputOwner) && !items.get(0).isEmpty()) give(player, takeBackRaw(false));
        if (id.equals(outputOwner) && !items.get(1).isEmpty()) give(player, removeItem(1, items.get(1).getCount()));
    }

    /**
     * Closing the table works like a crafting table: the player's pieces come back. A dig left unfinished resets the
     * table and the piece returns raw; if it was already damaged it breaks instead, so leaving cannot dodge a bad dig.
     */
    private void handBack(Player player) {
        UUID id = player.getUUID();
        if (id.equals(inputOwner) && !items.get(0).isEmpty() && items.get(1).isEmpty()) {
            var back = takeBackRaw(true);
            if (back.isEmpty()) {
                if (level != null) level.playSound(null, worldPosition, ModSounds.sfx("excavation.shatter"), SoundSource.BLOCKS, .8F, 1F);
                player.displayClientMessage(Component.translatable("message.spectrobesreforged.excavation_abandoned_broken"), true);
            } else give(player, back);
        }
        if (id.equals(outputOwner) && !items.get(1).isEmpty()) give(player, removeItem(1, items.get(1).getCount()));
    }

    /**
     * Takes the raw piece out with its dig progress wiped. With {@code mayBreak}, a piece already damaged during the
     * dig is destroyed and this returns an empty stack.
     */
    private ItemStack takeBackRaw(boolean mayBreak) {
        ensurePuzzle();
        boolean worked = puzzle != null && (started || puzzle.state().strokes() > 0);
        boolean broken = mayBreak && worked && puzzle.integrity() < 100;
        var stack = items.get(0).copy();
        items.set(0, ItemStack.EMPTY);
        inputOwner = null;
        reset();
        setChanged();
        if (broken) return ItemStack.EMPTY;
        ItemData.migrate(stack);
        stack.remove(ModComponents.EXCAVATION_BOARD.get());
        return stack;
    }

    /** Breaking the table follows the same rule as leaving it, so it is no way round a damaged dig either. */
    public void prepareForRemoval() {
        if (!items.get(0).isEmpty() && items.get(1).isEmpty()) {
            var back = takeBackRaw(true);
            items.set(0, back);
        }
    }

    private void give(Player player, ItemStack stack) {
        if (stack.isEmpty()) return;
        if (player != null && player.getInventory().add(stack)) return;
        if (player != null) player.drop(stack, false);
        else if (level != null) net.minecraft.world.Containers.dropItemStack(level, worldPosition.getX() + .5,
            worldPosition.getY() + 1, worldPosition.getZ() + .5, stack);
    }

    public boolean canWork(Player player) {
        return access.member(player.getUUID()) && coop.contains(player.getUUID());
    }

    public boolean canTake(Player player, int slot) {
        UUID owner = slot == 0 ? inputOwner : outputOwner;
        return canWork(player) && !(slot == 0 && started && status == 1) && (owner == null || owner.equals(player.getUUID()));
    }

    public boolean canInsert(Player player) {
        return canWork(player) && items.get(1).isEmpty() && (items.get(0).isEmpty() || canTake(player, 0));
    }

    public void insertedBy(Player player) {
        if (!items.get(0).isEmpty()) {
            inputOwner = player.getUUID();
            setChanged();
        }
    }

    /** Excavar: starts the clock on the piece in the table. */
    public boolean start(Player player) {
        ensurePuzzle();
        if (!canWork(player) || !stillValid(player) || status != 1 || puzzle == null || !items.get(1).isEmpty())
            return false;
        started = true;
        return true;
    }

    /** The blast tool and the Giga tool are the leader's alone. */
    public boolean toolAllowed(Player player, int tool) {
        return (tool != ExcavationPuzzle.BLAST && tool != ExcavationPuzzle.GIGA) || access.leader(player.getUUID());
    }

    /** Bits: 2 leader, 4 room open, 8 may insert, 16/32 may take input/output, 64 started, 128 multiplayer, 256 waiting. */
    public int accessFlags(Player player) {
        return (access.leader(player.getUUID()) ? 2 : 0) | (access.shared() ? 4 : 0)
            | (level != null && level.getServer() != null && level.getServer().getPlayerList().getPlayerCount() > 1 ? 128 : 0)
            | (canInsert(player) ? 8 : 0) | (canTake(player, 0) ? 16 : 0) | (canTake(player, 1) ? 32 : 0)
            | (started && status == 1 ? 64 : 0)
            | (access.role(player.getUUID()) == ExcavationAccess.REQUEST ? 256 : 0);
    }

    public boolean hasProtectedItems() {
        return inputOwner != null || outputOwner != null;
    }

    @Override
    public boolean canBreak(Player player) {
        if (GuardedMachine.bypass(player)) return true;
        return (inputOwner == null || inputOwner.equals(player.getUUID()))
            && (outputOwner == null || outputOwner.equals(player.getUUID()))
            && (coop.isEmpty() || access.leader(player.getUUID()));
    }

    public void cursor(ServerPlayer player, int x, int y, int tool, boolean using) {
        if (level == null || !canWork(player) || !stillValid(player)) return;
        if (
            status != 1 ||
            !items.get(1).isEmpty() ||
            (tool == ExcavationPuzzle.GIGA && !player.getData(ModAttachments.EXCAVATION.get()).knows(resultPath)) ||
            !toolAllowed(player, tool) ||
            !CarriedTools.available(player, tool)
        ) using = false;
        coop.touch(player.getUUID(), x, y, tool, using, level.getGameTime());
    }

    public ContainerData dataFor(Player player) {
        return new ContainerData() {
            public int get(int index) {
                // Grid synchronization reads 1,024 entries: only skill headers need the attachment.
                return switch (index) {
                    case 11 -> player.getData(ModAttachments.EXCAVATION.get()).level();
                    case 12 -> player.getData(ModAttachments.EXCAVATION.get()).progress();
                    case 13 -> player.getData(ModAttachments.EXCAVATION.get()).knows(resultPath) ? 1 : 0;
                    default -> data.get(index);
                };
            }

            public void set(int index, int value) {}

            public int getCount() {
                return DATA_COUNT;
            }
        };
    }

    private boolean jobSiteChecked;

    @Override
    public void onLoad() {
        super.onLoad();
        jobSiteChecked = false;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ExcavationTableBlockEntity table) {
        // Old worlds may have saved this section as valid before the table became a POI.
        // Register missing sites once per load without replacing occupied tickets.
        if (!table.jobSiteChecked && level instanceof net.minecraft.server.level.ServerLevel server) {
            table.jobSiteChecked = true;
            var manager = server.getPoiManager();
            if (manager.getType(pos).isEmpty()) {
                var site = level
                    .registryAccess()
                    .registryOrThrow(net.minecraft.core.registries.Registries.POINT_OF_INTEREST_TYPE)
                    .getHolderOrThrow(
                        ModVillagers.EXCAVATION_SITE.getKey()
                    );
                manager.add(pos, site);
            }
        }
        // release() already persists a normal close. Persist a stale/disconnected final viewer once.
        if (table.coop.isEmpty()) return;
        for (var id : table.coop.viewers()) {
            var player = level.getPlayerByUUID(id);
            if (
                player == null ||
                !player.isAlive() ||
                !(player.containerMenu instanceof ExcavationMenu menu) ||
                menu.table() != table ||
                !table.stillValid(player)
            ) {
                table.coop.leave(id);
                table.cursorSync.forget(id);
                if (id.equals(table.viewer)) table.viewer = table.coop.viewers().stream().findFirst().orElse(null);
                for (UUID dropped : table.access.leave(id)) table.sendAway(dropped, "excavation_closed");
            }
        }
        if (table.coop.isEmpty()) {
            table.access.clear();
            table.flush();
            return;
        }
        table.ensurePuzzle();
        if (table.status == 1 && table.puzzle != null && table.items.get(1).isEmpty() && table.started) {
            table.puzzle.tick();
            // Keep the chunk marked for saving; the board is written into the item only when it leaves
            // the table, a viewer closes it or the world saves, so viewers are not resent the item every second.
            if (level.getGameTime() % 20 == 0) table.setChanged();
        }
        { // Cursor changes are delivered every tick; unchanged snapshots are still suppressed.
            var snapshot = table.coop.snapshot(level.getGameTime(), id -> table.access.role(id)
                | (id.equals(table.inputOwner) ? 4 : 0) | (id.equals(table.outputOwner) ? 8 : 0), table.access.order());
            for (var id : table.coop.viewers())
                if (
                    level.getPlayerByUUID(id) instanceof ServerPlayer player &&
                    player.containerMenu instanceof ExcavationMenu menu &&
                    table.cursorSync.shouldSend(id, menu.containerId, snapshot)
                ) net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(
                    player,
                    new S2CExcavationCoop(menu.containerId, snapshot)
                );
        }
    }

    private void ensurePuzzle() {
        if (
            !items.get(1).isEmpty() ||
            puzzle != null ||
            level == null ||
            level.isClientSide ||
            !ExcavationSpecimen.accepts(items.getFirst()) ||
            items.getFirst() == rejectedSpecimen
        ) return;
        var stack = items.getFirst();
        boolean fossil = stack.getItem() instanceof RawFossilItem;
        specimenKey = ItemData.specimen(stack).key();
        var board = ItemData.board(stack);
        var site = ItemData.site(stack);
        var candidates = ExcavationSpecimen.candidates(stack);
        // Keep started legacy boards, but migrate unopened legacy stat-food specimens.
        if (
            !fossil && board == null && specimenKey.matches("(power|defense|health)_(c|b|a|a_plus)")
        ) specimenKey = "";
        if (specimenKey.isEmpty()) {
            var normal = candidates
                .stream()
                .filter(key -> !key.endsWith("_s"))
                .toList();
            specimenKey = normal.get(level.random.nextInt(normal.size()));
        }
        // Both the result and element/grade must match this raw specimen, including edited item data.
        if (!candidates.contains(specimenKey)) {
            specimenKey = "";
            rejectedSpecimen = stack;
            return;
        }
        resultPath = specimenKey + (fossil ? "_fossil" : "");
        boolean[] mask = ExcavationMasks.get(specimenKey);
        if (mask == null || result().isEmpty()) {
            reset();
            rejectedSpecimen = stack;
            return;
        }
        try {
            if (board != null) {
                var saved = board;
                specimenRotation = Math.clamp(saved.getInt("Rotation"), 0, 3);
                puzzle = ExcavationPuzzle.restore(
                    new ExcavationPuzzle.State(
                        saved.getByteArray("Cells"),
                        saved.getInt("Integrity"),
                        saved.getInt("Ticks"),
                        saved.getBoolean("Damaged"),
                        saved.getInt("Stress"),
                        saved.getInt("Heat"),
                        saved.getInt("Gas"),
                        saved.getInt("Repairs"),
                        saved.getInt("Overburden"),
                        saved.getInt("Terrain"),
                        saved.getBoolean("Automatic"),
                        saved.getLong("Random"),
                        saved.getInt("Strokes"),
                        saved.getInt("Rock")
                    )
                );
            } else {
                int terrain = site.terrainOrZero();
                long seed = level.random.nextLong();
                specimenRotation = (int) (seed >>> 62);
                puzzle = new ExcavationPuzzle(
                    ExcavationMasks.place(ExcavationMasks.rotate(mask, specimenRotation), seed),
                    seed,
                    terrain,
                    ExcavationProfile.forSpecimen(specimenKey, terrain, site.rockOrZero())
                );
            }
        } catch (IllegalArgumentException invalid) {
            reset();
            rejectedSpecimen = stack;
            return;
        }
        var helpers = (board == null ? new CompoundTag() : board).getList("Contributors", net.minecraft.nbt.Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(helpers.size(), 64); i++) if (
            helpers.getCompound(i).hasUUID("Id")
        ) contributors.add(helpers.getCompound(i).getUUID("Id"));
        status = puzzle.integrity() > 0 ? 1 : 2;
        started = puzzle.state().strokes() > 0 || puzzle.elapsedTicks() > 0;
        flush();
    }

    private ItemStack result() {
        if (resultPath.isEmpty()) return ItemStack.EMPTY;
        return new ItemStack(
            BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, resultPath))
        );
    }

    public void flush() {
        if (writeBoardToItem()) setChanged();
    }

    /** Writes the board into the specimen item without marking the table dirty (safe during saves). */
    private boolean writeBoardToItem() {
        if (puzzle == null || items.getFirst().isEmpty()) return false;
        var state = puzzle.state();
        var saved = new CompoundTag();
        saved.putByteArray("Cells", state.cells());
        saved.putInt("Integrity", state.integrity());
        saved.putInt("Ticks", state.ticks());
        saved.putBoolean("Damaged", state.damaged());
        saved.putInt("Stress", state.stress());
        saved.putInt("Heat", state.heat());
        saved.putInt("Gas", state.gas());
        saved.putInt("Repairs", state.repairs());
        saved.putInt("Overburden", state.overburden());
        saved.putInt("Terrain", state.terrain());
        saved.putInt("Rock", state.rock());
        saved.putInt("Rotation", specimenRotation);
        saved.putBoolean("Automatic", state.automatic());
        saved.putLong("Random", state.randomState());
        saved.putInt("Strokes", state.strokes());
        var helpers = new net.minecraft.nbt.ListTag();
        for (UUID id : contributors) {
            var helper = new CompoundTag();
            helper.putUUID("Id", id);
            helpers.add(helper);
        }
        saved.put("Contributors", helpers);
        var input = items.getFirst();
        ItemData.migrate(input);
        input.set(ModComponents.SPECIMEN.get(), ItemData.specimen(input).withKey(specimenKey));
        input.set(ModComponents.EXCAVATION_BOARD.get(), saved);
        return true;
    }

    public void work(ServerPlayer player, int x, int y, int tool) {
        if (
            !canWork(player) ||
            !player.isAlive() ||
            player.isSpectator() ||
            !stillValid(player) ||
            level == null
        ) return;
        ensurePuzzle();
        if (
            !items.get(1).isEmpty() ||
            status != 1 ||
            puzzle == null ||
            x < 0 ||
            x >= ExcavationPuzzle.WIDTH ||
            y < 0 ||
            y >= ExcavationPuzzle.HEIGHT
        ) return;
        // Advanced tools only work while their real item is carried; blast and Giga are the leader's.
        if (!CarriedTools.available(player, tool) || !toolAllowed(player, tool)) return;
        started = true;
        var skill = player.getData(ModAttachments.EXCAVATION.get());
        if (tool == ExcavationPuzzle.GIGA && !skill.knows(resultPath)) {
            feedback = 1;
            return;
        }
        if (!coop.stroke(player.getUUID(), tool, level.getGameTime())) return;
        coop.touchStroke(player.getUUID(), x, y, tool, level.getGameTime());
        feedback = 0;
        int before = puzzle.integrity(),
            beforeOpening = puzzle.overburden();
        int integrityBefore = puzzle.integrity();
        if (!puzzle.work(x, y, tool, skill.level(), skill.knows(resultPath))) return;
        if (ModEffects.has(player, PrismCube.RHO)) puzzle.softenDamage(integrityBefore);
        if (contributors.size() < 64) contributors.add(player.getUUID());
        setChanged();
        if (puzzle.integrity() == 0) {
            items.set(0, ItemStack.EMPTY);
            inputOwner=null;
            status = 2;
            setChanged();
            level.playSound(null, worldPosition, ModSounds.sfx("excavation.shatter"), SoundSource.BLOCKS, .8F, 1F);
            player.displayClientMessage(Component.translatable("message.spectrobesreforged.excavation_broken"), true);
        } else if (beforeOpening > puzzle.overburden()) {
            // Each layer sounds a little higher as the board opens up.
            level.playSound(null, worldPosition, ModSounds.sfx("excavation.layer_break"), SoundSource.BLOCKS, .6F,
                .9F + (4 - beforeOpening) * .08F);
        } else if (tool == ExcavationPuzzle.RECOVERY) {
            ModProgression.award(player, "excavation_repair");
            level.playSound(null, worldPosition, ModSounds.sfx("excavation.repair"), SoundSource.BLOCKS, .6F, 1F);
        } else if (puzzle.integrity() < before) {
            level.playSound(null, worldPosition, ModSounds.sfx("excavation.crack"), SoundSource.BLOCKS, .6F, .95F + level.random.nextFloat() * .1F);
        } else if (tool == ExcavationPuzzle.BLAST) {
            level.playSound(null, worldPosition, ModSounds.sfx("excavation.blast"), SoundSource.BLOCKS, .7F, 1F);
        } else if (level.getGameTime() % 4 == 0) {
            boolean drill =
                tool == ExcavationPuzzle.DRILL ||
                tool == ExcavationPuzzle.FINE ||
                tool == ExcavationPuzzle.HEAVY ||
                tool == ExcavationPuzzle.PITON ||
                tool == ExcavationPuzzle.TAP;
            level.playSound(
                null,
                worldPosition,
                ModSounds.sfx(drill ? "excavation.dig_rock" : "excavation.dig_soil"),
                SoundSource.BLOCKS,
                .3F,
                .9F + level.random.nextFloat() * .2F
            );
        }
    }

    public boolean extract(Player player) {
        ensurePuzzle();
        if (
            !player.isAlive() ||
            player.isSpectator() ||
            !canWork(player) ||
            !stillValid(player) ||
            status != 1 ||
            puzzle == null ||
            !puzzle.canExtract() ||
            !(inputOwner == null || inputOwner.equals(player.getUUID())) ||
            !items.get(1).isEmpty() ||
            items.getFirst().isEmpty()
        ) return false;
        ItemStack reward = result();
        if (reward.isEmpty()) return false;
        // Now and then the specimen was a mystery stone all along: a skull for a raw fossil (keeping the fossil's
        // element for its upgrade), any other shape for a raw mineral. The player breaks it open by right-clicking.
        boolean stone = false;
        // Not on the game test server, where every extraction must give the specimen it checks.
        if (level != null && !(level.getServer() instanceof net.minecraft.gametest.framework.GameTestServer) &&
            level.random.nextFloat() < MysteryStoneItem.CHANCE) {
            var input = items.getFirst().getItem();
            if (input instanceof RawFossilItem fossil) {
                reward = new ItemStack(ModMineralLoot.LOOT.get("mystery_stone_skull").get());
                MysteryStoneItem.markElement(reward, fossil.element());
                stone = true;
            } else if (input instanceof RawMineralItem) {
                var shapes = MysteryStoneItem.MINERAL_SHAPES;
                reward = new ItemStack(ModMineralLoot.LOOT.get("mystery_stone_" + shapes.get(level.random.nextInt(shapes.size()))).get());
                stone = true;
            }
        }
        boolean crown = puzzle.crowned() && resultPath.endsWith("_fossil");
        if (!stone) reward.set(ModComponents.EXCAVATION_RESULT.get(), new ExcavationResult(
            contributors.size() >= 2 && !puzzle.automatic(),
            crown,
            puzzle.automatic(),
            puzzle.integrity(),
            puzzle.elapsedTicks() / 20
        ));
        // All rewards and catalogue updates occur only after extraction succeeds, never per click.
        outputOwner=inputOwner;
        inputOwner=null;
        items.set(0, ItemStack.EMPTY);
        items.set(1, reward);
        status = 3;
        started = false;
        lastReward = puzzle.experience();
        if (player instanceof ServerPlayer extractor) {
            var recipients = new java.util.LinkedHashMap<UUID, ServerPlayer>();
            if(contributors.contains(extractor.getUUID()))recipients.put(extractor.getUUID(), extractor);
            for (UUID id : contributors) {
                var helper = extractor.server.getPlayerList().getPlayer(id);
                if (helper != null && helper.level() == level && stillValid(helper)) recipients.put(id, helper);
            }
            if(!puzzle.automatic())MultiplayerProgression.excavation(
                    recipients.values(),crown);
            for(var worker:recipients.values())
                ModProgression.completedExcavation(
                    java.util.List.of(worker),resultPath,
                    worker.getUUID().equals(outputOwner)?lastReward:(lastReward==0?0:Math.max(1,lastReward/2)),
                    crown,puzzle.terrain());
        }
        setChanged();
        if (level != null) level.playSound(
            null,
            worldPosition,
            ModSounds.sfx(crown ? "excavation.perfect" : "excavation.complete"),
            SoundSource.BLOCKS,
            .7F,
            1F
        );
        player.displayClientMessage(
            Component.translatable(
                stone ? "message.spectrobesreforged.excavation_stone"
                    : crown ? "message.spectrobesreforged.excavation_perfect" : "message.spectrobesreforged.excavation_done"
            ),
            true
        );
        return true;
    }

    private void reset() {
        contributors.clear();
        coop.releaseAll();
        puzzle = null;
        specimenRotation = 0;
        specimenKey = "";
        resultPath = "";
        status = 0;
        lastReward = 0;
        feedback = 0;
        started = false;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.spectrobesreforged.excavation_table");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new ExcavationMenu(id, inventory, this, dataFor(player));
    }

    @Override
    public int getContainerSize() {
        return 2;
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (slot == 0) flush();
        var stack = ContainerHelper.removeItem(items, slot, amount);
        if(items.get(slot).isEmpty()) {if(slot==0)inputOwner=null;else outputOwner=null;}
        if (
            (slot == 0 && items.getFirst().isEmpty()) || (items.getFirst().isEmpty() && items.get(1).isEmpty())
        ) reset();
        if (!stack.isEmpty()) setChanged();
        return stack;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return removeItem(slot, 64);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        if(stack.isEmpty()) {if(slot==0)inputOwner=null;else outputOwner=null;}
        else if(slot==0 &&inputOwner==null)inputOwner=viewer;
        if (slot == 0 || (items.getFirst().isEmpty() && items.get(1).isEmpty())) reset();
        setChanged();
    }

    private static final int[] NO_AUTOMATION_SLOTS=new int[0];
    @Override public int[] getSlotsForFace(Direction side) {return NO_AUTOMATION_SLOTS;}
    @Override public boolean canPlaceItemThroughFace(int slot,ItemStack stack,Direction side) {return false;}
    @Override public boolean canTakeItemThroughFace(int slot,ItemStack stack,Direction side) {return false;}

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return false;
    }

    @Override
    public boolean canTakeItem(Container target,int slot,ItemStack stack) {
        return false;
    }
    @Override
    public boolean stillValid(Player player) {
        return (
            level != null &&
            level.getBlockEntity(worldPosition) == this &&
            player.distanceToSqr(worldPosition.getCenter()) <= 64
        );
    }

    @Override
    public void clearContent() {
        items.clear();
        inputOwner=null;outputOwner=null;
        reset();
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        writeBoardToItem();
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.putInt("ExcavationOutcome", status == 2 || status == 3 ? status : 0);
        tag.putInt("ExcavationReward", lastReward);
        if(inputOwner!=null)tag.putUUID("InputOwner",inputOwner);
        if(outputOwner!=null)tag.putUUID("OutputOwner",outputOwner);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        ContainerHelper.loadAllItems(tag, items, registries);
        reset();
        viewer = null;
        access.clear();
        inputOwner=tag.hasUUID("InputOwner") &&!items.get(0).isEmpty()?tag.getUUID("InputOwner"):null;
        outputOwner=tag.hasUUID("OutputOwner") &&!items.get(1).isEmpty()?tag.getUUID("OutputOwner"):null;
        coop.clear();
        cursorSync.clear();
        if (items.getFirst().isEmpty()) {
            int outcome = tag.getInt("ExcavationOutcome");
            if (outcome == 2 || outcome == 3) status = outcome;
            if (status == 3) lastReward = Math.max(0, tag.getInt("ExcavationReward"));
        }
    }
}
