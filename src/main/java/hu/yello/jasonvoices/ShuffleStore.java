package hu.yello.jasonvoices;

import hu.yello.jasonvoices.core.ShuffleBag;
import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;

public final class ShuffleStore {
    private final Path path;
    private final Map<String,ShuffleBag.State> saved=new HashMap<>();
    private final Map<String,ShuffleBag> bags=new HashMap<>();
    private final Map<List<String>,String> keys=new HashMap<>();
    private final Random random=new Random();
    public ShuffleStore(Path path) {
        this.path=path;
        if(Files.exists(path)) {
            try(var reader=Files.newBufferedReader(path)) {
                Map<String,ShuffleBag.State> states=new Gson().fromJson(reader,new TypeToken<Map<String,ShuffleBag.State>>(){}.getType());
                if(states!=null) saved.putAll(states);
            } catch(Exception e) { JasonVoices.LOG.warn("Cannot restore voice shuffle state",e); }
        }
    }
    public String next(List<String> pool) {
        if(pool.isEmpty()) return null;
        String key=keys.computeIfAbsent(pool,p->{
            try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(String.join("\n",p).getBytes(StandardCharsets.UTF_8))); }
            catch(NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
        });
        ShuffleBag bag=bags.computeIfAbsent(key,k->{
            var old=saved.get(k);
            return old==null?new ShuffleBag(pool,random.nextLong()):new ShuffleBag(pool,old);
        });
        return bag.next();
    }
    public void save() {
        bags.forEach((key,bag)->saved.put(key,bag.state()));
        try {
            Files.createDirectories(path.getParent());
            Path tmp=path.resolveSibling(path.getFileName()+".tmp");
            Files.writeString(tmp,new GsonBuilder().setPrettyPrinting().create().toJson(saved));
            Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING);
        } catch(Exception e) { JasonVoices.LOG.error("Cannot persist voice shuffle state",e); }
    }
}
