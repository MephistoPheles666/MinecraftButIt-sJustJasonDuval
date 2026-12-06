package hu.yello.jasonvoices;

import com.google.gson.*;
import java.io.*;
import java.nio.file.*;
import net.fabricmc.loader.api.FabricLoader;
import hu.yello.jasonvoices.core.VoiceSettings;

public final class SettingsStore {
    private static final Gson GSON=new GsonBuilder().setPrettyPrinting().create();
    public static final Path PATH=FabricLoader.getInstance().getConfigDir().resolve("jasonvoices.json");
    public static VoiceSettings load() {
        VoiceSettings value=new VoiceSettings();
        if(Files.exists(PATH)) {
            try(var reader=Files.newBufferedReader(PATH)) {
                var parsed=GSON.fromJson(reader,VoiceSettings.class);
                if(parsed!=null) value=parsed;
            } catch(Exception e) {
                JasonVoices.LOG.warn("Invalid voice settings; preserving a backup and using defaults",e);
                try { Files.copy(PATH,PATH.resolveSibling("jasonvoices.invalid-"+System.currentTimeMillis()+".json")); }
                catch(IOException backup) { throw new IllegalStateException("Cannot preserve invalid settings",backup); }
            }
        }
        value.validate();
        return value;
    }
    public static void save(VoiceSettings settings) {
        try {
            Files.createDirectories(PATH.getParent());
            Path tmp=PATH.resolveSibling("jasonvoices.json.tmp");
            Files.writeString(tmp,GSON.toJson(settings));
            Files.move(tmp,PATH,StandardCopyOption.REPLACE_EXISTING);
        } catch(IOException e) { JasonVoices.LOG.error("Cannot save voice settings",e); }
    }
}
