package com.jvprz.spectrobesreforged.common.feature.excavation;
import java.util.*;
/** Visual interpolation only. Tool work always uses the original server coordinates. */
public final class ExcavationCursorMotion {
    public record Point(double x,double y) {boolean visible() {return x>=0 &&y>=0;}}
    private record Sample(Point from,Point to,long since) {
        Point at(long now) {
            double t=Math.clamp((now-since)/50.0,0,1);
            return new Point(from.x()+(to.x()-from.x())*t,from.y()+(to.y()-from.y())*t);
        }
    }
    private final Map<UUID,Sample> samples=new HashMap<>();
    public void update(List<ExcavationCoop.Cursor> cursors,long now) {
        var present=new HashSet<UUID>();
        for(var cursor:cursors) {
            present.add(cursor.player());var target=new Point(cursor.x(),cursor.y());var old=samples.get(cursor.player());
            if(old==null ||!old.to().visible() ||!target.visible())samples.put(cursor.player(),new Sample(target,target,now));
            else if(!old.to().equals(target))samples.put(cursor.player(),new Sample(old.at(now),target,now));
        }
        samples.keySet().retainAll(present);
    }
    public Point position(UUID player,long now) {
        var sample=samples.get(player);return sample==null?new Point(-1,-1):sample.at(now);
    }
}
