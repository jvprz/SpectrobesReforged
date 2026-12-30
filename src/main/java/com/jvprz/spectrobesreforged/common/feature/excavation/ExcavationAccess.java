package com.jvprz.spectrobesreforged.common.feature.excavation;

import java.util.*;

/**
 * Who may work at a table. The first player to open it leads the session and it starts private; once the leader
 * opens it, other players who open the table ask to join and wait until the leader accepts them. At most
 * {@link #MAX_OTHERS} players besides the leader, counting both guests and pending requests.
 */
public final class ExcavationAccess {

    public static final int MAX_OTHERS = 3;
    /** Roles as sent to clients. */
    public static final int LEADER = 0, GUEST = 1, REQUEST = 2, NONE = 3;

    private UUID leader;
    private boolean shared;
    private final Set<UUID> guests = new LinkedHashSet<>();
    private final Set<UUID> requests = new LinkedHashSet<>();

    public void begin(UUID id) {
        leader = id;
        shared = false;
        guests.clear();
        requests.clear();
    }

    public boolean leader(UUID id) {
        return Objects.equals(leader, id);
    }

    public UUID leader() {
        return leader;
    }

    public boolean shared() {
        return shared;
    }

    /** The leader or an accepted guest: may work at the table. */
    public boolean member(UUID id) {
        return leader(id) || guests.contains(id);
    }

    public int role(UUID id) {
        return leader(id) ? LEADER : guests.contains(id) ? GUEST : requests.contains(id) ? REQUEST : NONE;
    }

    /** Opening the table: members come back in, others queue a request while the table is shared. */
    public boolean join(UUID id) {
        if (member(id) || requests.contains(id)) return true;
        if (!shared || guests.size() + requests.size() >= MAX_OTHERS) return false;
        requests.add(id);
        return true;
    }

    public boolean accept(UUID by, UUID id) {
        if (!leader(by) || !requests.remove(id)) return false;
        guests.add(id);
        return true;
    }

    /** Removes a guest or a pending request; returns whether {@code id} was one. */
    public boolean remove(UUID by, UUID id) {
        if (!leader(by) || leader(id)) return false;
        return guests.remove(id) | requests.remove(id);
    }

    /** Opens or closes the room. Closing returns everyone who is not the leader, so they can be sent away. */
    public List<UUID> setShared(UUID by, boolean share) {
        if (!leader(by)) return null;
        shared = share;
        if (share) return List.of();
        var removed = new ArrayList<UUID>(guests);
        removed.addAll(requests);
        guests.clear();
        requests.clear();
        return removed;
    }

    /**
     * A player left. When the leader leaves, the longest-standing guest takes over; pending requests are dropped when
     * no guest remains, since nobody could accept them. Returns the requests that were dropped.
     */
    public List<UUID> leave(UUID id) {
        guests.remove(id);
        requests.remove(id);
        if (!leader(id)) return List.of();
        var next = guests.stream().findFirst().orElse(null);
        if (next == null) {
            var dropped = new ArrayList<>(requests);
            clear();
            return dropped;
        }
        guests.remove(next);
        leader = next;
        return List.of();
    }

    public void clear() {
        leader = null;
        shared = false;
        guests.clear();
        requests.clear();
    }

    /** Leader first, then guests and requests in the order they arrived. */
    public List<UUID> order() {
        var list = new ArrayList<UUID>();
        if (leader != null) list.add(leader);
        list.addAll(guests);
        list.addAll(requests);
        return list;
    }
}
