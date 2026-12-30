package com.jvprz.spectrobesreforged.common.feature.excavation;

import java.util.*;

/** Session-only cursors and short tool leases. Never serialized onto the specimen. */
public final class ExcavationCoop {

    public static final int MAX_VIEWERS = 16,
        LEASE_TICKS = 10;

    /** {@code role & 3} is one of the {@link ExcavationAccess} roles; bit 4 owns the raw piece, bit 8 the clean one. */
    public record Cursor(UUID player, String name, int x, int y, int tool, boolean using, int role) {
        public Cursor(UUID player, String name, int x, int y, int tool, boolean using) {
            this(player, name, x, y, tool, using, ExcavationAccess.NONE);
        }
    }

    private record Lease(UUID player, long until) {}

    private final Map<UUID, Cursor> cursors = new LinkedHashMap<>();
    private final Map<Integer, Lease> leases = new HashMap<>();
    private final Map<UUID, Long> strokes = new HashMap<>();

    public boolean add(UUID id, String name) {
        if (!cursors.containsKey(id) && cursors.size() >= MAX_VIEWERS) return false;
        cursors.putIfAbsent(id, new Cursor(id, name, -1, -1, 0, false));
        return true;
    }

    public boolean isEmpty() {
        return cursors.isEmpty();
    }

    public boolean contains(UUID id) {
        return cursors.containsKey(id);
    }

    public Set<UUID> viewers() {
        return Set.copyOf(cursors.keySet());
    }

    public static boolean validTool(int tool) {
        return switch (tool) {
            case 0, 1, 4, 5, 6, 7, 8, 9, 12, 13, 14 -> true;
            default -> false;
        };
    }

    public UUID owner(int tool, long now) {
        var lease = leases.get(tool);
        return lease != null && lease.until() > now ? lease.player() : null;
    }

    public boolean acquire(UUID id, int tool, long now) {
        if (!cursors.containsKey(id) || !validTool(tool)) return false;
        leases.entrySet().removeIf(e -> e.getValue().player().equals(id) && e.getKey() != tool);
        UUID other = owner(tool, now);
        if (other != null && !other.equals(id)) return false;
        leases.put(tool, new Lease(id, now + LEASE_TICKS));
        return true;
    }

    public void touch(UUID id, int x, int y, int tool, boolean using, long now) {
        var old = cursors.get(id);
        if (old == null || !validTool(tool)) return;
        boolean inside =
            x >= 0 &&
            x < ExcavationPuzzle.WIDTH * ExcavationPuzzle.CELL_PIXELS &&
            y >= 0 &&
            y < ExcavationPuzzle.HEIGHT * ExcavationPuzzle.CELL_PIXELS;
        boolean active = inside && using && acquire(id, tool, now);
        if (!inside || !using) releaseTools(id);
        cursors.put(id, new Cursor(id, old.name(), inside ? x : -1, inside ? y : -1, tool, active));
    }

    public void touchStroke(UUID id,int cellX,int cellY,int tool,long now) {
        var old=cursors.get(id);int size=ExcavationPuzzle.CELL_PIXELS;
        boolean precise=old!=null &&old.x()>=0 &&old.y()>=0 &&old.x()/size==cellX &&old.y()/size==cellY;
        touch(id,precise?old.x():cellX*size+size/2,precise?old.y():cellY*size+size/2,tool,true,now);
    }

    public boolean stroke(UUID id, int tool, long now) {
        Long last = strokes.get(id);
        if (last != null && now >= last && now - last < 2) return false;
        if (!acquire(id, tool, now)) return false;
        strokes.put(id, now);
        return true;
    }

    public void releaseTools(UUID id) {
        leases.entrySet().removeIf(e -> e.getValue().player().equals(id));
    }

    public void leave(UUID id) {
        cursors.remove(id);
        strokes.remove(id);
        releaseTools(id);
    }

    public void releaseAll() {
        leases.clear();
    }

    public void clear() {
        cursors.clear();
        leases.clear();
        strokes.clear();
    }

    public List<Cursor> snapshot(long now) {
        return snapshot(now, id -> ExcavationAccess.NONE, List.of());
    }

    /** Cursors with each player's role, ordered as {@code order} (players missing from it go last). */
    public List<Cursor> snapshot(long now, java.util.function.ToIntFunction<UUID> role, List<UUID> order) {
        return cursors
            .values()
            .stream()
            .sorted(Comparator.comparingInt(c -> {
                int at = order.indexOf(c.player());
                return at < 0 ? Integer.MAX_VALUE : at;
            }))
            .map(c ->
                new Cursor(
                    c.player(),
                    c.name(),
                    c.x(),
                    c.y(),
                    c.tool(),
                    c.using() && c.player().equals(owner(c.tool(), now)),
                    role.applyAsInt(c.player())
                )
            )
            .toList();
    }
}
