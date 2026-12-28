package com.jvprz.spectrobesreforged.common.feature.prizmod;
import static org.junit.jupiter.api.Assertions.*;
import com.jvprz.spectrobesreforged.common.feature.prizmod.trade.TradeOffers;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.*;
import java.util.*;
import org.junit.jupiter.api.Test;
class TradeOffersTest {
    private SpectrobeEntry entry() {return new SpectrobeEntry(UUID.randomUUID(),"komainu",0,"CHILD",1,120,120,65,55,0,0,0,0);}
    @Test void changesClearBothReadinessAndFinalConfirmationsAndStalePacketsCannotConfirm() {
        var t=new TradeOffers();t.offer(0,entry());t.offer(1,entry());int revision=t.revision();
        assertFalse(t.confirm(0,revision));t.ready(0,revision);t.ready(1,revision);
        assertFalse(t.confirm(0,revision));assertTrue(t.confirm(1,revision));
        t.offer(1,entry());assertFalse(t.bothReady());assertFalse(t.confirmed(0));assertFalse(t.confirmed(1));
        assertFalse(t.ready(0,revision));assertFalse(t.confirm(1,revision));
    }
    @Test void exchangePreservesTheExactIndividualAndOriginalAwakener() {
        var a=new PrizmodData();var b=new PrizmodData();var origin=UUID.randomUUID();
        var first=entry();first=first.withProgress(first.progress().withAwakener(origin,"Original"));var second=entry();
        a.addToBox(first);b.addToBox(second);
        assertTrue(TradeOffers.exchange(a,b,first,second));
        assertEquals(first,b.findInBox(first.id()).orElseThrow());assertEquals(second,a.findInBox(second.id()).orElseThrow());
        assertEquals("Original",b.findInBox(first.id()).orElseThrow().progress().awakenedByName());
        assertFalse(TradeOffers.exchange(a,b,first,second));assertEquals(1,a.getBox().size());assertEquals(1,b.getBox().size());
    }
    @Test void changedOfferOrActiveCompanionCannotBeTradedAndNeitherSideLosesAnything() {
        var a=new PrizmodData();var b=new PrizmodData();var first=entry();var second=entry();
        a.setBabySlot(first);b.addToBox(second);assertFalse(TradeOffers.exchange(a,b,first,second));
        a.setBabySlot(null);a.addToBox(first.withProgress(first.progress().withSeeds(1)));
        assertFalse(TradeOffers.exchange(a,b,first,second));assertEquals(1,a.getBox().size());assertEquals(1,b.getBox().size());
    }
    @Test void favoritesCannotBeExchangedAndNeitherSideLosesAnything() {
        var a=new PrizmodData();var b=new PrizmodData();var first=entry();var second=entry();
        a.addToBox(first);b.addToBox(second);a.layout().toggleFavorite(first.id());
        assertTrue(a.isFavorite(first.id()));
        assertFalse(TradeOffers.exchange(a,b,first,second));
        assertTrue(a.hasInBox(first.id()));assertTrue(b.hasInBox(second.id()));
        a.layout().toggleFavorite(first.id());assertTrue(TradeOffers.exchange(a,b,first,second));
    }
    @Test void everyProgressCopyPreservesOriginAndItCannotBeOverwritten() {
        var id=UUID.randomUUID();var p=SpectrobeProgress.EMPTY.withAwakener(id,"First");
        var next=p.withXp(2).withCrown().withCooperative().withSeeds(3).withBattles(2).won().withAwakener(UUID.randomUUID(),"Second");
        assertEquals(id.toString(),next.awakenedById());assertEquals("First",next.awakenedByName());
    }
}
