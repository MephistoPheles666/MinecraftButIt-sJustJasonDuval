package hu.yello.jasonvoices.client;

import com.terraformersmc.modmenu.api.ModMenuApi;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;

/** Loaded through Mod Menu's optional entrypoint only. */
public final class ModMenuIntegration implements ModMenuApi {
    @Override public ConfigScreenFactory<?> getModConfigScreenFactory() {return VoiceSettingsScreen::new;}
}
