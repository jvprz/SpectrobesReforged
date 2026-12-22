package com.jvprz.spectrobesreforged.common.feature.excavation;
import java.util.*;
/** A session is reserved before its leader makes the privacy decision. */
public final class ExcavationAccess {
    private UUID leader;
    private boolean pending, shared;
    private final Set<UUID> guests=new HashSet<>();
    public void begin(UUID id,boolean multiplayer) {leader=id;pending=multiplayer;shared=false;guests.clear();}
    public boolean leader(UUID id) {return Objects.equals(leader,id);}
    public boolean pending() {return pending;}
    public boolean shared() {return shared;}
    public boolean join(UUID id) {
        if(leader(id))return true;
        if(pending ||!shared)return false;
        return guests.contains(id) ||guests.size()<3 &&guests.add(id);
    }
    public boolean choose(UUID id,boolean share) {
        if(!leader(id) ||(!pending &&shared))return false;
        pending=false;shared=share;return true;
    }
    public void leave(UUID id,UUID next) {
        guests.remove(id);
        if(leader(id)) {leader=next;guests.remove(next);}
        if(next==null)clear();
    }
    public void clear() {leader=null;pending=false;shared=false;guests.clear();}
}
