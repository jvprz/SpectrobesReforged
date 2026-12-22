package com.jvprz.spectrobesreforged.common.network;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
public record C2SPrizmodTrade(int action,UUID target,UUID session,int revision,UUID specimen) implements CustomPacketPayload {
    public static final UUID NONE=new UUID(0,0);
    public static final int LIST=0,INVITE=1,ACCEPT=2,OFFER=3,READY=4,CONFIRM=5,CANCEL=6;
    public static final Type<C2SPrizmodTrade> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("spectrobesreforged","prizmod_trade"));
    public static final StreamCodec<FriendlyByteBuf,C2SPrizmodTrade> STREAM_CODEC=StreamCodec.of((b,p)-> {
        b.writeVarInt(p.action);b.writeUUID(p.target);b.writeUUID(p.session);b.writeVarInt(p.revision);b.writeUUID(p.specimen);
    },b->new C2SPrizmodTrade(b.readVarInt(),b.readUUID(),b.readUUID(),b.readVarInt(),b.readUUID()));
    @Override public Type<? extends CustomPacketPayload> type() {return TYPE;}
    public static void handle(C2SPrizmodTrade p,net.minecraft.server.level.ServerPlayer player) {
        if(PlayerRequestLimits.allow(player,"prizmod_trade",2))
            com.jvprz.spectrobesreforged.common.feature.prizmod.trade.PrizmodTrades.handle(player,p);
    }
}
