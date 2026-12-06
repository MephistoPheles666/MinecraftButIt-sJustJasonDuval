package hu.yello.jasonvoices.core;

import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class ShuffleBagTest {
    @Test void consumesEveryLineExactlyOnceAndChangesPermutationWithoutBoundaryRepeat() {
        var values=List.of("a","b","c","d","e","f","g");
        var bag=new ShuffleBag(values,8271);
        List<String> previous=null;
        String last=null;
        for(int cycle=0;cycle<1000;cycle++) {
            var seen=new ArrayList<String>();
            for(int i=0;i<values.size();i++) {
                var line=bag.next();
                assertNotEquals(last,line,"Immediate repetition");
                assertFalse(seen.contains(line),"Repeated before exhausting a cycle");
                seen.add(line);last=line;
            }
            assertEquals(new HashSet<>(values),new HashSet<>(seen));
            if(previous!=null) assertNotEquals(previous,seen,"Identical next-cycle ordering");
            previous=seen;
        }
    }
    @Test void snapshotRestoresTheExactNextLineIncludingAcrossCycleBoundary() {
        var values=List.of("one","two","three","four");
        var uninterrupted=new ShuffleBag(values,4789);
        for(int i=0;i<67;i++) uninterrupted.next();
        var restored=new ShuffleBag(values,uninterrupted.state());
        for(int i=0;i<200;i++) assertEquals(uninterrupted.next(),restored.next());
    }
    @Test void twoItemsCannotImmediatelyRepeat() {
        var bag=new ShuffleBag(List.of("a","b"),37);
        String previous=null;
        for(int i=0;i<1000;i++) {String current=bag.next();assertNotEquals(previous,current);previous=current;}
    }
    @Test void singletonIsNeverRepeatedAndDuplicatesAreDeduplicated() {
        var bag=new ShuffleBag(List.of("only","only"),8);
        assertEquals("only",bag.next());assertNull(bag.next());assertNull(bag.next());
        assertNull(new ShuffleBag(List.of(),8).next());
    }
}
