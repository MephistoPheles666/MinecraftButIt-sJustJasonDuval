package hu.yello.jasonvoices.core;

import java.util.*;

/** A deterministic, persistable permutation, never random-with-replacement. */
public final class ShuffleBag {
    public record State(long seed, int cursor, String last) {}
    private final List<String> items;
    private long seed;
    private int cursor;
    private String last;
    private List<String> order;
    public ShuffleBag(List<String> items, long seed) { this(items, new State(seed,0,null)); }
    public ShuffleBag(List<String> items, State state) {
        this.items=items.stream().distinct().sorted().toList();
        this.seed=state.seed();
        this.cursor=Math.clamp(state.cursor(),0,this.items.size());
        this.last=state.last();
        this.order=permutation(seed);
    }
    private List<String> permutation(long value) {
        var result=new ArrayList<>(items);
        Collections.shuffle(result,new Random(value));
        return result;
    }
    public String next() {
        if(items.isEmpty() || (items.size()==1 && cursor>=1)) return null;
        if(cursor>=order.size()) {
            var previous=order;
            do {
                seed+=0x9e3779b97f4a7c15L;
                order=permutation(seed);
            } while(Objects.equals(order.getFirst(),last) || (items.size()>2 && order.equals(previous)));
            cursor=0;
        }
        last=order.get(cursor++);
        return last;
    }
    public State state() { return new State(seed,cursor,last); }
}
