package hu.yello.jasonvoices.client;

import com.google.gson.Gson;
import hu.yello.jasonvoices.JasonVoices;
import java.io.IOException;
import java.nio.file.*;
import net.fabricmc.loader.api.FabricLoader;

final class ClientPreferences {
    private static final Gson GSON=new Gson();
    static final Path PATH=FabricLoader.getInstance().getConfigDir().resolve("jasonvoices-client.json");
    boolean enabled=true;
    static ClientPreferences load() {
        if(Files.exists(PATH)) try(var reader=Files.newBufferedReader(PATH)) {
            var value=GSON.fromJson(reader,ClientPreferences.class);
            if(value!=null)return value;
        } catch(Exception e) {JasonVoices.LOG.warn("Cannot read client voice preference; using defaults",e);}
        return new ClientPreferences();
    }
    boolean save() {
        try {
            Files.createDirectories(PATH.getParent());
            var temp=PATH.resolveSibling("jasonvoices-client.json.tmp");
            Files.writeString(temp,GSON.toJson(this));
            Files.move(temp,PATH,StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch(IOException e) {JasonVoices.LOG.error("Cannot save client voice preference",e);return false;}
    }
}
