package hu.yello.jasonvoices.core;

import com.google.gson.Gson;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class VoiceCatalog {
    public record Clip(String id, double seconds, String text, String category) {}
    private record Data(int schema, String hash, List<Clip> clips, Map<String,List<String>> pools) {}
    private final Map<String,Clip> clips;
    private final Map<String,List<String>> pools;
    public final String hash;
    public VoiceCatalog(InputStream input) throws IOException {
        if(input==null) throw new IOException("Missing voice catalog. Run tools/build_voice_assets.py before building.");
        Data data;
        try(var reader=new InputStreamReader(input,StandardCharsets.UTF_8)) { data=new Gson().fromJson(reader,Data.class); }
        if(data.schema()!=1 || data.hash()==null) throw new IOException("Unsupported voice catalog");
        hash=data.hash();
        var map=new LinkedHashMap<String,Clip>();
        for(var clip:data.clips()) {
            if(!clip.id().matches("part[12]_[0-9]{6}") || !Double.isFinite(clip.seconds()) || clip.seconds()<=0)
                throw new IOException("Invalid clip: "+clip.id());
            if(map.put(clip.id(),clip)!=null) throw new IOException("Duplicate clip: "+clip.id());
        }
        clips=Collections.unmodifiableMap(map);
        var checked=new LinkedHashMap<String,List<String>>();
        for(var entry:data.pools().entrySet()) {
            var ids=entry.getValue().stream().distinct().sorted().toList();
            if(!clips.keySet().containsAll(ids)) throw new IOException("Unknown clip in pool: "+entry.getKey());
            checked.put(entry.getKey(),ids);
        }
        pools=Collections.unmodifiableMap(checked);
    }
    public Clip clip(String id) { return clips.get(id); }
    public Collection<Clip> clips() { return clips.values(); }
    public Map<String,List<String>> pools() { return pools; }
    public List<String> pool(String name) { return pools.getOrDefault(name,List.of()); }
}
