package com.jvprz.spectrobesreforged.common.feature.excavation;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;
class ExcavationCursorMotionTest {
    private ExcavationCoop.Cursor cursor(UUID id,int x,int y) {return new ExcavationCoop.Cursor(id,"A",x,y,0,false);}
    @Test void movementIsInterpolatedBetweenTwentyHertzSamplesWithoutOvershooting() {
        var m=new ExcavationCursorMotion();var id=UUID.randomUUID();m.update(List.of(cursor(id,10,20)),0);
        m.update(List.of(cursor(id,30,40)),50);
        assertEquals(10,m.position(id,50).x(),.001);assertEquals(20,m.position(id,75).x(),.001);
        assertEquals(30,m.position(id,100).x(),.001);assertEquals(30,m.position(id,200).x(),.001);
    }
    @Test void leavingBoardAndLeavingSessionHideImmediatelyAndReenteringDoesNotSweepFromMinusOne() {
        var m=new ExcavationCursorMotion();var id=UUID.randomUUID();m.update(List.of(cursor(id,10,20)),0);
        m.update(List.of(cursor(id,-1,-1)),5);assertEquals(-1,m.position(id,5).x());
        m.update(List.of(cursor(id,90,80)),10);assertEquals(90,m.position(id,10).x());
        m.update(List.of(),20);assertEquals(-1,m.position(id,20).x());
    }
    @Test void frequentOtherCursorUpdatesDoNotRestartTheSameDestination() {
        var m=new ExcavationCursorMotion();var a=UUID.randomUUID();var b=UUID.randomUUID();
        m.update(List.of(cursor(a,0,0),cursor(b,0,0)),0);m.update(List.of(cursor(a,50,0),cursor(b,0,0)),50);
        m.update(List.of(cursor(a,50,0),cursor(b,20,0)),75);assertEquals(50,m.position(a,100).x(),.001);
    }
}
