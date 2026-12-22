package com.jvprz.spectrobesreforged.common.network;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.core.RegistryAccess;
import io.netty.buffer.Unpooled;
class ScanCooldownPacketTest {
    @Test void rechargeRoundTripsAndRejectsImpossibleValues() {
        var buf=new RegistryFriendlyByteBuf(Unpooled.buffer(),RegistryAccess.EMPTY);
        try {
            var packet=new S2CScanCooldown(94,160);
            S2CScanCooldown.STREAM_CODEC.encode(buf,packet);
            assertEquals(packet,S2CScanCooldown.STREAM_CODEC.decode(buf));
            assertThrows(IllegalArgumentException.class,()->new S2CScanCooldown(-1,160));
            assertThrows(IllegalArgumentException.class,()->new S2CScanCooldown(161,160));
            assertThrows(IllegalArgumentException.class,()->new S2CScanCooldown(1,1201));
        } finally { buf.release(); }
    }
}
