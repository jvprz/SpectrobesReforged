package com.jvprz.spectrobesreforged.common.feature.excavation;
import static org.junit.jupiter.api.Assertions.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
class ExcavationAccessTest {
    @Test void reservationBlocksGuestsWhilePermissionChoiceIsPending() {
        var a=new ExcavationAccess();var owner=UUID.randomUUID();var guest=UUID.randomUUID();a.begin(owner,true);
        assertTrue(a.pending());assertFalse(a.join(guest));assertFalse(a.choose(guest,true));
        assertTrue(a.choose(owner,true));assertTrue(a.join(guest));assertFalse(a.pending());
    }
    @Test void privateSessionAndThreeGuestLimitAreEnforced() {
        var a=new ExcavationAccess();var owner=UUID.randomUUID();a.begin(owner,false);
        assertFalse(a.pending());assertFalse(a.join(UUID.randomUUID()));a.choose(owner,true);
        for(int i=0;i<3;i++)assertTrue(a.join(UUID.randomUUID()));assertFalse(a.join(UUID.randomUUID()));
    }
}
