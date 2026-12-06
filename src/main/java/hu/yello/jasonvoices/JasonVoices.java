package hu.yello.jasonvoices;

import hu.yello.jasonvoices.core.*;
import java.io.IOException;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.event.player.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.commands.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import org.slf4j.*;

public final class JasonVoices implements ModInitializer {
    public static final String MOD_ID="jasonvoices";
    public static final Logger LOG=LoggerFactory.getLogger(MOD_ID);
    public static VoiceCatalog catalog;
    public static volatile VoiceSettings settings;
    public static VoiceDirector director;
    public static Identifier id(String path) { return Identifier.fromNamespaceAndPath(MOD_ID,path); }
    public static SoundEvent sound(String clip) { return SoundEvent.createVariableRangeEvent(id("voice."+clip)); }
    @Override public void onInitialize() {
        try { catalog=new VoiceCatalog(JasonVoices.class.getResourceAsStream("/assets/jasonvoices/catalog.json")); }
        catch(IOException e) { throw new IllegalStateException("Cannot load Jason Voices",e); }
        settings=SettingsStore.load();
        // Individual clips are client sound resources, selected through the small
        // custom payload below. They do not bloat Minecraft's synchronized registry.
        PayloadTypeRegistry.clientboundPlay().register(VoicePayload.TYPE,VoicePayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(HelloPayload.TYPE,HelloPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ClientEnabledPayload.TYPE,ClientEnabledPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ClientEnabledPayload.TYPE,(payload,context)->{
            if(director!=null) director.setListenerEnabled(context.player().getUUID(),payload.enabled());
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler,server)->{
            if(director!=null) director.setListenerEnabled(handler.player.getUUID(),true);
        });
        ServerLifecycleEvents.SERVER_STARTED.register(server->director=new VoiceDirector(server,catalog,settings));
        ServerLifecycleEvents.SERVER_STOPPING.register(server->{ if(director!=null) director.save(); });
        ServerLifecycleEvents.SERVER_STOPPED.register(server->director=null);
        ServerTickEvents.END_SERVER_TICK.register(server->{ if(director!=null) director.tick(); });
        ServerEntityEvents.ENTITY_LOAD.register((entity,level)->{if(entity instanceof LivingEntity e && director!=null) director.track(e);});
        ServerEntityEvents.ENTITY_UNLOAD.register((entity,level)->{if(entity instanceof LivingEntity e && director!=null) director.unloaded(e);});
        ServerPlayConnectionEvents.JOIN.register((handler,sender,server)->{ if(director!=null) director.hello(handler.player); });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity,source,base,damage,blocked)->{
            if(director!=null) {
                director.hurt(entity,blocked,base,damage);
                if(source.getEntity() instanceof ServerPlayer player) director.busy(player);
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity,source)->{ if(director!=null) director.death(entity,source); });
        UseEntityCallback.EVENT.register((player,level,hand,entity,hit)->{
            if(hand==InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && entity instanceof LivingEntity living && director!=null)
                director.interact(living,p);
            return InteractionResult.PASS;
        });
        AttackBlockCallback.EVENT.register((player,level,hand,pos,direction)->{
            if(player instanceof ServerPlayer p && director!=null) director.busy(p);
            return InteractionResult.PASS;
        });
        UseBlockCallback.EVENT.register((player,level,hand,hit)->{
            if(player instanceof ServerPlayer p && director!=null) director.busy(p);
            return InteractionResult.PASS;
        });
        PlayerBlockBreakEvents.AFTER.register((level,player,pos,state,blockEntity)->{
            if(player instanceof ServerPlayer p && director!=null) {
                if(state.is(BlockTags.LOGS)) director.activity(p,"player_chop");
                else if(state.is(BlockTags.GOLD_ORES)) director.activity(p,"player_mine_gold");
                else if(state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.ORES)) director.activity(p,"player_mine");
            }
        });
        CommandRegistrationCallback.EVENT.register((dispatcher,registry,selection)->dispatcher.register(
            Commands.literal("jasonvoices")
              .then(Commands.literal("status").executes(ctx->{ctx.getSource().sendSuccess(()->Component.literal("Jason Voices: "+catalog.clips().size()+" clips; "+catalog.pools().size()+" pools; server="+(director!=null)),false);return 1;}))
              .then(Commands.literal("reload").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).executes(ctx->{
                  settings=SettingsStore.load(); if(director!=null) director.reload(settings);
                  ctx.getSource().sendSuccess(()->Component.literal("Jason Voices settings reloaded."),false);return 1;}))
              .then(Commands.literal("test").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.argument("pool",StringArgumentType.word()).suggests((ctx,builder)->SharedSuggestionProvider.suggest(catalog.pools().keySet(),builder)).executes(ctx->{
                    String pool=StringArgumentType.getString(ctx,"pool");
                    return director!=null && director.speak(ctx.getSource().getPlayerOrException(),catalog.pool(pool),3)?1:0;})))
              .then(Commands.literal("line").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.argument("id",StringArgumentType.word()).executes(ctx->{
                    String clip=StringArgumentType.getString(ctx,"id");
                    if(catalog.clip(clip)==null) {ctx.getSource().sendFailure(Component.literal("Unknown clip."));return 0;}
                    var player=ctx.getSource().getPlayerOrException();
                    if(ServerPlayNetworking.canSend(player,VoicePayload.TYPE)) ServerPlayNetworking.send(player,new VoicePayload(player.getId(),player.getUUID(),clip,player.getX(),player.getEyeY(),player.getZ(),1,player.getSoundSource().ordinal(),3));
                    return 1;})))
        ));
        LOG.info("Loaded {} voice clips and {} event pools for Minecraft 26.3",catalog.clips().size(),catalog.pools().size());
    }
}
