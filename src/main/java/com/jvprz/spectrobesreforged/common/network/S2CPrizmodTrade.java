package com.jvprz.spectrobesreforged.common.network;
import java.util.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
public record S2CPrizmodTrade(int phase,UUID session,int revision,String partner,
        List<Peer> nearby,S2CPrizmodSnapshot.Entry own,S2CPrizmodSnapshot.Entry other,
        boolean ownReady,boolean otherReady,boolean ownConfirmed,boolean otherConfirmed,String message)
        implements CustomPacketPayload {
    public record Peer(UUID id,String name) {}
    public S2CPrizmodTrade {nearby=List.copyOf(nearby);if(nearby.size()>16)throw new IllegalArgumentException("Too many peers");}
    public static final Type<S2CPrizmodTrade> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("spectrobesreforged","prizmod_trade_state"));
    public static final StreamCodec<FriendlyByteBuf,S2CPrizmodTrade> STREAM_CODEC=StreamCodec.of((b,p)-> {
        b.writeVarInt(p.phase);b.writeUUID(p.session);b.writeVarInt(p.revision);b.writeUtf(p.partner,64);
        b.writeVarInt(p.nearby.size());for(var peer:p.nearby) {b.writeUUID(peer.id());b.writeUtf(peer.name(),64);}
        S2CPrizmodSnapshot.STREAM_CODEC.encode(b,new S2CPrizmodSnapshot(List.of(),List.of(),p.own));
        S2CPrizmodSnapshot.STREAM_CODEC.encode(b,new S2CPrizmodSnapshot(List.of(),List.of(),p.other));
        b.writeBoolean(p.ownReady);b.writeBoolean(p.otherReady);b.writeBoolean(p.ownConfirmed);b.writeBoolean(p.otherConfirmed);b.writeUtf(p.message,128);
    },b-> {
        int phase=b.readVarInt();UUID session=b.readUUID();int revision=b.readVarInt();String partner=b.readUtf(64);
        int count=b.readVarInt();if(count<0 ||count>16)throw new IllegalArgumentException("Invalid peers");
        var peers=new ArrayList<Peer>();for(int i=0;i<count;i++)peers.add(new Peer(b.readUUID(),b.readUtf(64)));
        var own=S2CPrizmodSnapshot.STREAM_CODEC.decode(b).baby();var other=S2CPrizmodSnapshot.STREAM_CODEC.decode(b).baby();
        return new S2CPrizmodTrade(phase,session,revision,partner,peers,own,other,b.readBoolean(),b.readBoolean(),b.readBoolean(),b.readBoolean(),b.readUtf(128));
    });
    @Override public Type<? extends CustomPacketPayload> type() {return TYPE;}
}
