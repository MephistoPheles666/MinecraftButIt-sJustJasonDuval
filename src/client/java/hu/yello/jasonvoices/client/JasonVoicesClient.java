package hu.yello.jasonvoices.client;

import hu.yello.jasonvoices.*;
import hu.yello.jasonvoices.core.VoiceMuteFilter;
import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;

public final class JasonVoicesClient implements ClientModInitializer {
    private static boolean serverEnabled;
    private static boolean muteVanilla;
    private static final Map<UUID,VoiceSound> active=new HashMap<>();
    private static long receivedVoices;
    private static ClientPreferences preferences;
    private static boolean openRequested;
    public static boolean enabled() {return preferences.enabled;}
    public static int activeVoiceCount() {return active.size();}
    public static VoiceSound activeVoice(UUID actor) {return active.get(actor);}
    public static void setEnabled(boolean enabled) {
        preferences.enabled=enabled;
        if(!enabled) stopAll();
        if(!preferences.save()) {
            var player=Minecraft.getInstance().player;
            if(player!=null) player.sendSystemMessage(Component.translatable("jasonvoices.save_failed"));
        }
        sendPreference();
    }
    private static void sendPreference() {
        if(ClientPlayNetworking.canSend(ClientEnabledPayload.TYPE))
            ClientPlayNetworking.send(new ClientEnabledPayload(preferences.enabled));
    }
    public static boolean connected() {return serverEnabled;}
    public static long receivedVoices() {return receivedVoices;}
    @Override public void onInitializeClient() {
        preferences=ClientPreferences.load();
        var menuKey=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.jasonvoices.menu",InputConstants.KEY_F8,
            KeyMapping.Category.register(JasonVoices.id("controls"))));
        ClientCommandRegistrationCallback.EVENT.register((dispatcher,registry)->dispatcher.register(
            ClientCommands.literal("jasonvoicesclient").executes(ctx->{openRequested=true;return 1;})
                .then(ClientCommands.literal("on").executes(ctx->{setEnabled(true);ctx.getSource().sendFeedback(Component.translatable("jasonvoices.toggle",Component.translatable("options.on")));return 1;}))
                .then(ClientCommands.literal("off").executes(ctx->{setEnabled(false);ctx.getSource().sendFeedback(Component.translatable("jasonvoices.toggle",Component.translatable("options.off")));return 1;}))
                .then(ClientCommands.literal("toggle").executes(ctx->{setEnabled(!enabled());ctx.getSource().sendFeedback(Component.translatable("jasonvoices.toggle",Component.translatable(enabled()?"options.on":"options.off")));return 1;}))
        ));
        ClientPlayNetworking.registerGlobalReceiver(HelloPayload.TYPE,(payload,context)->{
            boolean matching=JasonVoices.catalog.hash.equals(payload.catalogHash());
            serverEnabled=matching && payload.enabled();
            muteVanilla=serverEnabled && payload.muteVanilla();
            if(!serverEnabled) stopAll();
            sendPreference();
            if(!matching) {
                JasonVoices.LOG.error("Voice catalog mismatch; custom voices disabled for this connection.");
                context.player().sendSystemMessage(Component.literal("Jason Voices: eltérő hangcsomag a szerveren; a saját hangok kikapcsolva."));
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(VoicePayload.TYPE,(payload,context)->receive(payload,context.client()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler,client)->{stopAll();serverEnabled=false;muteVanilla=false;});
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            active.values().removeIf(VoiceSound::isStopped);
            while(menuKey.consumeClick()) openRequested=true;
            if(openRequested) {openRequested=false;client.gui.setScreen(new VoiceSettingsScreen(client.gui.screen()));}
        });
    }
    public static boolean shouldMute(SoundInstance sound) {
        if(!enabled() || !serverEnabled || !muteVanilla || !JasonVoices.settings.enabled || !JasonVoices.settings.muteVanillaVoices) return false;
        var id=sound.getIdentifier();
        return VoiceMuteFilter.matches(id.getNamespace(),id.getPath());
    }
    private static void receive(VoicePayload p,Minecraft client) {
        if(p.clip().isEmpty()) { stop(p.actor());return; }
        if(!enabled() || !serverEnabled || !JasonVoices.settings.enabled || client.level==null || client.player==null || JasonVoices.catalog.clip(p.clip())==null) return;
        if(!Double.isFinite(p.x())||!Double.isFinite(p.y())||!Double.isFinite(p.z())||!Float.isFinite(p.volume())) return;
        if(Math.abs(p.x())>30_000_100 || Math.abs(p.z())>30_000_100) return;
        receivedVoices++;
        var previous=active.get(p.actor());
        if(previous!=null && !previous.isStopped() && previous.priority>p.priority()) return;
        stop(p.actor());
        SoundSource[] sources=SoundSource.values();
        SoundSource source=p.source()>=0 && p.source()<sources.length?sources[p.source()]:SoundSource.NEUTRAL;
        var sound=new VoiceSound(p,source,client.player.getUUID().equals(p.actor()));
        if(client.getSoundManager().play(sound)!=SoundEngine.PlayResult.NOT_STARTED) active.put(p.actor(),sound);
    }
    private static void stop(UUID actor) {
        var sound=active.remove(actor);
        if(sound!=null) {sound.finish();Minecraft.getInstance().getSoundManager().stop(sound);}
    }
    private static void stopAll() { for(var id:new ArrayList<>(active.keySet())) stop(id); }
}

