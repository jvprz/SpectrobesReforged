package com.jvprz.spectrobesreforged.common.network;
import static org.junit.jupiter.api.Assertions.*;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.*;
import com.jvprz.spectrobesreforged.common.feature.prizmod.trade.TradeOffers;
import io.netty.buffer.Unpooled;
import java.util.*;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;
class PrizmodTradePacketTest {
    @Test void tradeSnapshotRoundTripsProvenanceAndBothPlayersConfirmationStates() {
        var entry=new S2CPrizmodSnapshot.Entry(UUID.randomUUID(),"spiko",2,"CHILD",1,65,65,75,30,3,0,0,0,
                SpectrobeProgress.EMPTY.withAwakener(UUID.randomUUID(),"Original"),"aurora");
        var state=new S2CPrizmodTrade(3,UUID.randomUUID(),12,"Partner",List.of(),entry,entry,true,true,true,false,"");
        var buf=new FriendlyByteBuf(Unpooled.buffer());
        try {S2CPrizmodTrade.STREAM_CODEC.encode(buf,state);assertEquals(state,S2CPrizmodTrade.STREAM_CODEC.decode(buf));assertEquals(0,buf.readableBytes());}
        finally {buf.release();}
    }
    @Test void requestRoundTripsSessionAndRevisionToRejectStaleConfirmations() {
        var request=new C2SPrizmodTrade(C2SPrizmodTrade.CONFIRM,UUID.randomUUID(),UUID.randomUUID(),19,UUID.randomUUID());
        var buf=new FriendlyByteBuf(Unpooled.buffer());
        try {C2SPrizmodTrade.STREAM_CODEC.encode(buf,request);assertEquals(request,C2SPrizmodTrade.STREAM_CODEC.decode(buf));}
        finally {buf.release();}
    }
    @Test void savedProgressAndLegacyProgressAreCompatible() {
        var original=SpectrobeProgress.EMPTY.withAwakener(UUID.randomUUID(),"Original").withCooperative();
        var encoded=SpectrobeProgress.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE,original).getOrThrow();
        assertEquals(original,SpectrobeProgress.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE,encoded).getOrThrow());
        var legacy=SpectrobeProgress.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE,new com.google.gson.JsonObject()).getOrThrow();
        assertEquals("",legacy.awakenedById());assertEquals("",legacy.awakenedByName());
    }
}
