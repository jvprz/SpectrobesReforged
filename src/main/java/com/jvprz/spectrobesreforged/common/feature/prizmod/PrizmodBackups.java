package com.jvprz.spectrobesreforged.common.feature.prizmod;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.PrizmodData;
import com.jvprz.spectrobesreforged.common.registry.ModAttachments;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Rolling copies of each player's Prizmod, so an admin can undo a lost collection. A copy is written on login, on
 * logout and every 30 minutes of play, only when the collection changed since the last one; the newest
 * {@link #KEEP} per player are kept under {@code <world>/spectrobesreforged/prizmod_backups/<uuid>/}.
 */
@EventBusSubscriber(modid = SpectrobesReforged.MODID)
public final class PrizmodBackups {

    private PrizmodBackups() {}

    /** Copies kept per player. */
    public static final int KEEP = 5;
    /** Ticks of play between periodic copies (30 minutes). */
    public static final int INTERVAL = 30 * 60 * 20;
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    /** Backup file names: a time stamp, with a counter when two land in the same second. */
    private static final Pattern NAME = Pattern.compile("\\d{8}-\\d{6}(-\\d+)?\\.nbt");

    /** The last saved copy per player, so unchanged collections are not written again. */
    private static final Map<UUID, CompoundTag> LAST = new HashMap<>();
    /** Server tick of each player's next periodic copy. */
    private static final Map<UUID, Integer> NEXT = new HashMap<>();

    /** The Prizmod as saved NBT, using the attachment's own codec. */
    public static CompoundTag encode(PrizmodData data) {
        var tag = new CompoundTag();
        tag.put("Prizmod", PrizmodData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow());
        return tag;
    }

    /** Reads a copy written by {@link #encode}; empty when it cannot be read. */
    public static Optional<PrizmodData> decode(CompoundTag tag) {
        if (!tag.contains("Prizmod")) return Optional.empty();
        return PrizmodData.CODEC.parse(NbtOps.INSTANCE, tag.get("Prizmod")).result();
    }

    /** Whether a file name looks like one of our copies (also guards restore against path tricks). */
    public static boolean validName(String name) {
        return name != null && NAME.matcher(name).matches();
    }

    /** Names to delete so only the newest {@code keep} remain; names sort oldest first. */
    public static List<String> excess(List<String> names, int keep) {
        var sorted = names.stream().filter(PrizmodBackups::validName).sorted(BY_AGE).toList();
        return sorted.size() <= keep ? List.of() : sorted.subList(0, sorted.size() - keep);
    }

    /** Oldest first: by time stamp, then by same-second counter. */
    private static final Comparator<String> BY_AGE = Comparator
        .comparing((String n) -> n.substring(0, 15))
        .thenComparingInt(n -> n.length() > 19 ? Integer.parseInt(n.substring(16, n.length() - 4)) : 0);

    public static Path folder(MinecraftServer server, UUID player) {
        return server.getWorldPath(LevelResource.ROOT).resolve(SpectrobesReforged.MODID).resolve("prizmod_backups")
            .resolve(player.toString());
    }

    /** The player's copies, newest first. */
    public static List<String> list(MinecraftServer server, UUID player) {
        var dir = folder(server, player);
        if (!Files.isDirectory(dir)) return List.of();
        try (var files = Files.list(dir)) {
            var names = new ArrayList<>(files.map(p -> p.getFileName().toString()).filter(PrizmodBackups::validName).toList());
            names.sort(BY_AGE.reversed());
            return names;
        } catch (IOException e) {
            SpectrobesReforged.LOGGER.warn("Could not list Prizmod backups of {}", player, e);
            return List.of();
        }
    }

    /** Reads one copy, or empty when it is missing or unreadable. */
    public static Optional<PrizmodData> read(MinecraftServer server, UUID player, String name) {
        if (!validName(name)) return Optional.empty();
        return readTag(folder(server, player).resolve(name)).flatMap(PrizmodBackups::decode);
    }

    private static Optional<CompoundTag> readTag(Path file) {
        if (!Files.isRegularFile(file)) return Optional.empty();
        try {
            return Optional.of(NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()));
        } catch (IOException | RuntimeException e) {
            SpectrobesReforged.LOGGER.warn("Could not read Prizmod backup {}", file, e);
            return Optional.empty();
        }
    }

    /**
     * Writes a copy of the player's Prizmod if it changed since the last one ({@code force} writes anyway).
     * Returns the file name, or empty when nothing was written. Never throws.
     */
    public static Optional<String> backup(ServerPlayer player, boolean force) {
        try {
            var tag = encode(player.getData(ModAttachments.PRIZMOD.get()));
            UUID id = player.getUUID();
            var last = LAST.computeIfAbsent(id, uuid -> newest(player.server, uuid).orElse(null));
            if (!force && tag.equals(last)) return Optional.empty();
            var dir = folder(player.server, id);
            Files.createDirectories(dir);
            String stamp = LocalDateTime.now().format(STAMP), name = stamp + ".nbt";
            for (int n = 1; Files.exists(dir.resolve(name)); n++) name = stamp + "-" + n + ".nbt";
            NbtIo.writeCompressed(tag, dir.resolve(name));
            LAST.put(id, tag);
            for (var old : excess(list(player.server, id), KEEP)) Files.deleteIfExists(dir.resolve(old));
            return Optional.of(name);
        } catch (IOException | RuntimeException e) {
            SpectrobesReforged.LOGGER.warn("Could not back up the Prizmod of {}", player.getGameProfile().getName(), e);
            return Optional.empty();
        }
    }

    private static Optional<CompoundTag> newest(MinecraftServer server, UUID player) {
        var names = list(server, player);
        return names.isEmpty() ? Optional.empty() : readTag(folder(server, player).resolve(names.get(0)));
    }

    @SubscribeEvent
    public static void loggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        backup(player, false);
        NEXT.put(player.getUUID(), player.server.getTickCount() + INTERVAL);
    }

    @SubscribeEvent
    public static void loggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        backup(player, false);
        LAST.remove(player.getUUID());
        NEXT.remove(player.getUUID());
    }

    @SubscribeEvent
    public static void periodic(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        int now = player.server.getTickCount();
        Integer next = NEXT.get(player.getUUID());
        if (next == null || now < next) return;
        NEXT.put(player.getUUID(), now + INTERVAL);
        backup(player, false);
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        LAST.clear();
        NEXT.clear();
    }
}
