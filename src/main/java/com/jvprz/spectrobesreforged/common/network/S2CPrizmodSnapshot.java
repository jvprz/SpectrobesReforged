package com.jvprz.spectrobesreforged.common.network;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.PrizmodLayout;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.SpectrobeProgress;
import java.util.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record S2CPrizmodSnapshot(
    List<Entry> box,
    List<Entry> team,
    Entry baby,
    PrizmodLayout layout
) implements CustomPacketPayload {
    /** Largest box the layout can address; decoders reject anything bigger. */
    public static final int MAX_ENTRIES = PrizmodLayout.MAX_PAGES * PrizmodLayout.PAGE_SIZE;
    public static final Type<S2CPrizmodSnapshot> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "prizmod_snapshot")
    );

    public S2CPrizmodSnapshot(List<Entry> box, List<Entry> team, Entry baby) {
        this(box, team, baby, new PrizmodLayout());
    }

    public record Entry(
        UUID id,
        String species,
        int color,
        String stage,
        int level,
        int hp,
        int hpCur,
        int atk,
        int def,
        int mineralsFed,
        int mineralHpBonus,
        int mineralAtkBonus,
        int mineralDefBonus,
        SpectrobeProgress progress,
        String element
    ) {}

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    // Client and server always run the same protocol version (ModNetwork), so there is one wire format.
    public static final StreamCodec<FriendlyByteBuf, S2CPrizmodSnapshot> STREAM_CODEC = StreamCodec.of(
        (buf, value) -> {
            buf.writeVarInt(value.box.size());
            value.box.forEach(e -> writeEntry(buf, e));
            buf.writeVarInt(value.team.size());
            value.team.forEach(e -> {
                buf.writeBoolean(e != null);
                if (e != null) writeEntry(buf, e);
            });
            buf.writeBoolean(value.baby != null);
            if (value.baby != null) writeEntry(buf, value.baby);
            writeLayout(buf, value.layout);
        },
        buf -> {
            int count = readSize(buf, MAX_ENTRIES);
            List<Entry> box = new ArrayList<>(count);
            for (int i = 0; i < count; i++) box.add(readEntry(buf));
            int teamCount = readSize(buf, 6);
            List<Entry> team = new ArrayList<>(teamCount);
            for (int i = 0; i < teamCount; i++) team.add(buf.readBoolean() ? readEntry(buf) : null);
            Entry baby = buf.readBoolean() ? readEntry(buf) : null;
            return new S2CPrizmodSnapshot(box, team, baby, readLayout(buf));
        }
    );

    /** Reads one entry (shared with {@link S2CPrizmodDelta}). */
    public static Entry readEntry(FriendlyByteBuf buf) {
        UUID id = buf.readUUID();
        String species = buf.readUtf(256);
        int color = buf.readVarInt();
        String stage = buf.readUtf(32);
        int level = buf.readVarInt(), hp = buf.readVarInt(), cur = buf.readVarInt(), atk = buf.readVarInt(), def = buf.readVarInt();
        int fed = buf.readVarInt(), hb = buf.readVarInt(), ab = buf.readVarInt(), db = buf.readVarInt();
        var progress = new SpectrobeProgress(buf.readVarInt(), buf.readBoolean(), buf.readVarInt(), buf.readVarInt(),
            buf.readBoolean(), buf.readVarInt(), buf.readUtf(64), buf.readUtf(64)).withPart(buf.readUtf(64));
        return new Entry(id, species, color, stage, level, hp, cur, atk, def, fed, hb, ab, db, progress, buf.readUtf(32));
    }

    /** Writes one entry (shared with {@link S2CPrizmodDelta}). */
    public static void writeEntry(FriendlyByteBuf buf, Entry e) {
        buf.writeUUID(e.id());
        buf.writeUtf(e.species());
        buf.writeVarInt(e.color());
        buf.writeUtf(e.stage());
        buf.writeVarInt(e.level());
        buf.writeVarInt(e.hp());
        buf.writeVarInt(e.hpCur());
        buf.writeVarInt(e.atk());
        buf.writeVarInt(e.def());
        buf.writeVarInt(e.mineralsFed());
        buf.writeVarInt(e.mineralHpBonus());
        buf.writeVarInt(e.mineralAtkBonus());
        buf.writeVarInt(e.mineralDefBonus());
        buf.writeVarInt(e.progress().xp());
        buf.writeBoolean(e.progress().crown());
        buf.writeVarInt(e.progress().quality());
        buf.writeVarInt(e.progress().battles());
        buf.writeBoolean(e.progress().cooperative());
        buf.writeVarInt(e.progress().seeds());
        buf.writeUtf(e.progress().awakenedById(),64);
        buf.writeUtf(e.progress().awakenedByName(),64);
        buf.writeUtf(e.progress().part(), 64);
        buf.writeUtf(e.element());
    }

    static int readSize(FriendlyByteBuf buf, int max) {
        int count = buf.readVarInt();
        if (count < 0 || count > max) throw new IllegalArgumentException("Invalid Prizmod collection size");
        return count;
    }

    public static PrizmodLayout readLayout(FriendlyByteBuf buf) {
        int pageCount = readSize(buf, PrizmodLayout.MAX_PAGES);
        List<String> pages = new ArrayList<>(pageCount);
        for (int i = 0; i < pageCount; i++) pages.add(buf.readUtf(PrizmodLayout.MAX_NAME * 2));
        Map<UUID, Integer> positions = new LinkedHashMap<>();
        int positionCount = readSize(buf, MAX_ENTRIES);
        for (int i = 0; i < positionCount; i++) positions.put(buf.readUUID(), buf.readVarInt());
        int favoriteCount = readSize(buf, MAX_ENTRIES);
        List<UUID> favorites = new ArrayList<>(favoriteCount);
        for (int i = 0; i < favoriteCount; i++) favorites.add(buf.readUUID());
        return new PrizmodLayout(pages, positions, favorites);
    }

    public static void writeLayout(FriendlyByteBuf buf, PrizmodLayout layout) {
        var pages = layout.pages();
        buf.writeVarInt(pages.size());
        pages.forEach(page -> buf.writeUtf(page, PrizmodLayout.MAX_NAME * 2));
        var positions = layout.positions();
        buf.writeVarInt(positions.size());
        positions.forEach((id, slot) -> {
            buf.writeUUID(id);
            buf.writeVarInt(slot);
        });
        var favorites = layout.favorites();
        buf.writeVarInt(favorites.size());
        favorites.forEach(buf::writeUUID);
    }
}
