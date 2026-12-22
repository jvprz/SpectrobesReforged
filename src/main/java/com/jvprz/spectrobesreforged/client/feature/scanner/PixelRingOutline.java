package com.jvprz.spectrobesreforged.client.feature.scanner;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Exact legacy pixel sampling, with bounded caches for repeated outlines and unit circles.
 * Callers that animate the radius should snap it to the pixel grid so outlines can be reused.
 */
public final class PixelRingOutline {
    private record Key(double x,double z,double radius,double pixel) {}
    private final Map<Key,long[]> outlines=bounded(768);
    private final Map<Integer,double[]> directions=bounded(128);
    private static <K,V> Map<K,V> bounded(int limit) {
        return new LinkedHashMap<>(16,.75F,true) {
            @Override protected boolean removeEldestEntry(Map.Entry<K,V> eldest) { return size()>limit; }
        };
    }
    public long[] points(double x,double z,double radius,double pixel) {
        var key=new Key(x,z,radius,pixel);
        var cached=outlines.get(key);
        if(cached!=null)return cached;
        int samples=Math.max(24,(int)Math.ceil(((Math.PI*2*radius)/pixel)*2));
        var unit=directions.computeIfAbsent(samples,count->{
            double[] values=new double[count*2];
            for(int i=0;i<count;i++) {
                double angle=(i*Math.PI*2)/count;
                values[i*2]=Math.cos(angle);values[i*2+1]=Math.sin(angle);
            }
            return values;
        });
        var seen=new LongOpenHashSet(samples);
        var points=new LongArrayList(samples);
        for(int i=0;i<samples;i++) {
            int gx=(int)Math.floor((x+unit[i*2]*radius)/pixel);
            int gz=(int)Math.floor((z+unit[i*2+1]*radius)/pixel);
            long position=((long)gx<<32)^(gz&0xffffffffL);
            if(seen.add(position))points.add(position);
        }
        var result=points.toLongArray();outlines.put(key,result);return result;
    }
    public void clear() { outlines.clear();directions.clear(); }
}
