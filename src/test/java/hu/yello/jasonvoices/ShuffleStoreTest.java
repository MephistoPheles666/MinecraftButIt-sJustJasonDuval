package hu.yello.jasonvoices;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ShuffleStoreTest {
    @TempDir Path temp;
    @Test void worldFileRestoresSequenceAndIdenticalPoolsShareOneCycle() {
        var path=temp.resolve("shuffle.json");
        var items=List.of("first","second","third","fourth");
        var original=new ShuffleStore(path);
        for(int i=0;i<19;i++)original.next(items);
        original.save();
        var restored=new ShuffleStore(path);
        for(int i=0;i<100;i++) assertEquals(original.next(items),restored.next(List.copyOf(items)));
    }
}
