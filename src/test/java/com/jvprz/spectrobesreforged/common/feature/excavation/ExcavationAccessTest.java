package com.jvprz.spectrobesreforged.common.feature.excavation;
import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
class ExcavationAccessTest {
    @Test void tableStartsPrivateAndRequestsWaitForTheLeader() {
        var a=new ExcavationAccess();var owner=UUID.randomUUID();var guest=UUID.randomUUID();a.begin(owner);
        assertFalse(a.shared());assertFalse(a.join(guest),"A private table turns players away");
        assertNull(a.setShared(guest,true),"Only the leader opens the room");
        a.setShared(owner,true);assertTrue(a.join(guest));
        assertEquals(ExcavationAccess.REQUEST,a.role(guest));assertFalse(a.member(guest));
        assertFalse(a.accept(guest,guest));assertTrue(a.accept(owner,guest));assertTrue(a.member(guest));
    }
    @Test void threeOthersAtMostAndClosingSendsEveryoneAway() {
        var a=new ExcavationAccess();var owner=UUID.randomUUID();a.begin(owner);a.setShared(owner,true);
        var first=UUID.randomUUID();a.join(first);a.accept(owner,first);
        for(int i=0;i<2;i++)assertTrue(a.join(UUID.randomUUID()));assertFalse(a.join(UUID.randomUUID()));
        var removed=a.setShared(owner,false);
        assertEquals(3,removed.size());assertFalse(a.member(first));assertEquals(List.of(owner),a.order());
    }
    @Test void leaderLeavingHandsOverToTheFirstGuest() {
        var a=new ExcavationAccess();var owner=UUID.randomUUID();var guest=UUID.randomUUID();var asking=UUID.randomUUID();
        a.begin(owner);a.setShared(owner,true);a.join(guest);a.accept(owner,guest);a.join(asking);
        assertTrue(a.leave(owner).isEmpty());assertTrue(a.leader(guest));assertEquals(ExcavationAccess.REQUEST,a.role(asking));
        assertEquals(List.of(asking),a.leave(guest),"With nobody left to accept, requests are dropped");
    }
}
