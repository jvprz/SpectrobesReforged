package com.jvprz.spectrobesreforged.client.feature.scanner;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;
class PixelRingOutlineTest {
    @Test void cachedOutlinesMatchEveryLegacyPixelAndItsOrder() {
        var cache=new PixelRingOutline();var random=new Random(58471);
        for(int test=0;test<90;test++) {
            double x=test%3==0?-78.5:random.nextDouble()*100-50;
            double z=test%4==0?-18.5:random.nextDouble()*100-50;
            double radius=test%5==0?.17:random.nextDouble()*20;
            double pixel=test%5==0?.03125:.0625;
            var expected=new ArrayList<Long>();var seen=new HashSet<Long>();
            int samples=Math.max(24,(int)Math.ceil(((Math.PI*2*radius)/pixel)*2));
            for(int i=0;i<samples;i++) {
                double angle=(i*Math.PI*2)/samples;
                int gx=(int)Math.floor((x+Math.cos(angle)*radius)/pixel);
                int gz=(int)Math.floor((z+Math.sin(angle)*radius)/pixel);
                long key=((long)gx<<32)^(gz&0xffffffffL);
                if(seen.add(key))expected.add(key);
            }
            assertArrayEquals(expected.stream().mapToLong(Long::longValue).toArray(),cache.points(x,z,radius,pixel));
            assertSame(cache.points(x,z,radius,pixel),cache.points(x,z,radius,pixel));
        }
        var before=cache.points(0,0,5,.0625);cache.clear();
        assertNotSame(before,cache.points(0,0,5,.0625));
        assertArrayEquals(before,cache.points(0,0,5,.0625));
    }
}
