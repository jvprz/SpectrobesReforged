package com.jvprz.spectrobesreforged.common.feature.prizmod.trade;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.*;
import java.util.Objects;
/** Revision-bound, two-stage acceptance; no items move until the atomic exchange. */
public final class TradeOffers {
    private final SpectrobeEntry[] offers=new SpectrobeEntry[2];
    private final boolean[] ready=new boolean[2], confirmed=new boolean[2];
    private int revision;
    public int revision() {return revision;}
    public SpectrobeEntry offer(int side) {return offers[side];}
    public boolean ready(int side) {return ready[side];}
    public boolean confirmed(int side) {return confirmed[side];}
    public boolean bothReady() {return ready[0] &&ready[1];}
    public void offer(int side,SpectrobeEntry entry) {
        if(Objects.equals(offers[side],entry))return;
        offers[side]=entry;revision++;
        ready[0]=ready[1]=confirmed[0]=confirmed[1]=false;
    }
    public boolean ready(int side,int expected) {
        if(expected!=revision ||offers[0]==null ||offers[1]==null)return false;
        ready[side]=true;return true;
    }
    public boolean confirm(int side,int expected) {
        if(expected!=revision ||!bothReady())return false;
        confirmed[side]=true;return confirmed[0] &&confirmed[1];
    }
    public static boolean exchange(PrizmodData a,PrizmodData b,SpectrobeEntry first,SpectrobeEntry second) {
        if(a==b ||first==null ||second==null ||first.id().equals(second.id())
            ||!a.findInBox(first.id()).filter(first::equals).isPresent()
            ||!b.findInBox(second.id()).filter(second::equals).isPresent()
            ||a.isFavorite(first.id()) ||b.isFavorite(second.id())
            ||a.findAnywhere(second.id()).isPresent() ||b.findAnywhere(first.id()).isPresent())return false;
        // Both collections are validated before either is changed; server handlers run serially.
        a.removeFromBox(first.id());b.removeFromBox(second.id());
        a.addToBox(second);b.addToBox(first);a.layout();b.layout();
        return true;
    }
}
