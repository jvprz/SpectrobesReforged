package com.jvprz.spectrobesreforged.common.feature.progression;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
/** World-level latch: opening LAN alone is insufficient and leaving never resets it. */
public final class MultiplayerDiscovery extends SavedData {
    private static final Factory<MultiplayerDiscovery> FACTORY=new Factory<>(MultiplayerDiscovery::new,MultiplayerDiscovery::load,null);
    private boolean unlocked;
    public static MultiplayerDiscovery get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY,"spectrobesreforged_multiplayer");
    }
    public boolean unlocked() {return unlocked;}
    public boolean observe(int onlinePlayers) {
        if(!unlocked &&onlinePlayers>=2) {unlocked=true;setDirty();}
        return unlocked;
    }
    public static MultiplayerDiscovery load(CompoundTag tag,HolderLookup.Provider registries) {
        var state=new MultiplayerDiscovery();state.unlocked=tag.getBoolean("Unlocked");return state;
    }
    @Override public CompoundTag save(CompoundTag tag,HolderLookup.Provider registries) {
        tag.putBoolean("Unlocked",unlocked);return tag;
    }
}
