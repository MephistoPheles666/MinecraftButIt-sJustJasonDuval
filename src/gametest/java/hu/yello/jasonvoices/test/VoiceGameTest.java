package hu.yello.jasonvoices.test;

import hu.yello.jasonvoices.*;
import hu.yello.jasonvoices.client.JasonVoicesClient;
import hu.yello.jasonvoices.client.VoiceSettingsScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.resources.Identifier;
import com.google.gson.GsonBuilder;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.server.MinecraftServer;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

public final class VoiceGameTest implements FabricClientGameTest {
    private static void check(boolean condition,String message) {if(!condition)throw new AssertionError(message);}
    // TestServerContext.waitFor was added after the initial 26.3 API releases.
    // Keep the harness on the older computeOnServer/waitTick surface as well.
    private static void awaitServer(ClientGameTestContext client,TestServerContext server,Predicate<MinecraftServer> predicate) {
        awaitServer(client,server,predicate,200);
    }
    private static void awaitServer(ClientGameTestContext client,TestServerContext server,Predicate<MinecraftServer> predicate,int timeout) {
        for(int tick=0;tick<timeout;tick++) {
            if(server.computeOnServer(predicate::test)) return;
            client.waitTick();
        }
        throw new AssertionError("Server condition did not become true in "+timeout+" ticks");
    }
    @Override public void runTest(ClientGameTestContext context) {
        var report=new LinkedHashMap<String,Object>();
        report.put("fabric_api_runtime",FabricLoader.getInstance().getModContainer("fabric-api").orElseThrow().getMetadata().getVersion().getFriendlyString());
        var apiModules=new TreeMap<String,String>();
        FabricLoader.getInstance().getAllMods().forEach(mod->{
            if(mod.getMetadata().getId().startsWith("fabric-")) apiModules.put(mod.getMetadata().getId(),mod.getMetadata().getVersion().getFriendlyString());
        });
        report.put("fabric_api_modules",apiModules);
        try(var bytes=JasonVoices.class.getResourceAsStream("/hu/yello/jasonvoices/JasonVoices.class")) {
            check(bytes!=null,"Missing production class");
            report.put("production_main_sha256",HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes.readAllBytes())));
        } catch(Exception e) {throw new IllegalStateException(e);}
        try(var world=context.worldBuilder().create()) {
            context.waitFor(mc->mc.level!=null && mc.player!=null,600);
            context.waitTicks(20);
            context.waitFor(mc->JasonVoicesClient.connected(),600);
            context.runOnClient(mc->check(mc.getSoundManager().getSoundEvent(JasonVoices.id("voice.part2_030924"))!=null,"Bye cow sound is not resolved"));
            report.put("client_handshake_and_sound_resolution",true);
            context.runOnClient(mc->JasonVoicesClient.setEnabled(true));
            world.getServer().runOnServer(server->{
                var config=JasonVoices.settings;
                config.mobVolume=.01f;config.playerVolume=.01f;
                config.maxNearbySpeakers=16;config.activityChance=1;config.activityCooldownTicks=0;
                config.tradeCooldownTicks=0;
                config.mobIdleMinTicks=72000;config.mobIdleMaxTicks=72000;
                config.playerIdleMinTicks=72000;config.playerIdleMaxTicks=72000;
                config.entityPools.get("minecraft:iron_golem").put("hurt","mob_hurt");
                config.customPools.remove("test_rapid_hurt");
                JasonVoices.director.reload(config);
                check(config.entityPools.keySet().containsAll(BuiltInRegistries.ENTITY_TYPE.keySet().stream().map(Object::toString).toList()),"Missing entity profiles");
                for(var entry:config.entityPools.values()) for(var event:List.of("idle","hurt","death")) check(entry.containsKey(event),"Missing event category");
                report.put("entity_profiles",config.entityPools.size());
                server.getPlayerList().getPlayers().getFirst().gameMode.changeGameModeForPlayer(GameType.CREATIVE);
            });
            awaitServer(context,world.getServer(),s->JasonVoices.director.listenerEnabled(s.getPlayerList().getPlayers().getFirst().getUUID()));
            world.getServer().runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();
                JasonVoices.director.stopSpeaking(p);
                check(JasonVoices.director.speak(p,List.of(JasonVoices.catalog.clips().stream().max(Comparator.comparingDouble(hu.yello.jasonvoices.core.VoiceCatalog.Clip::seconds)).orElseThrow().id()),3),"Could not start toggle test voice");
            });
            context.waitFor(mc->JasonVoicesClient.activeVoiceCount()>0);
            context.getInput().pressKey(InputConstants.KEY_F8);
            context.waitForScreen(VoiceSettingsScreen.class);
            context.takeScreenshot("jasonvoices-settings");
            context.runOnClient(mc->check(JasonVoicesClient.activeVoiceCount()>0,"Toggle test voice ended before clicking off"));
            context.clickScreenButton("jasonvoices.voices_on");
            context.runOnClient(mc->{
                check(!JasonVoicesClient.enabled(),"Screen toggle did not disable voices");
                check(JasonVoicesClient.activeVoiceCount()==0,"Active voices did not stop immediately");
                check(!JasonVoicesClient.shouldMute(SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace("entity.cow.hurt")),1)),"Vanilla voices remained muted");
                try {
                    var stored=Files.readString(FabricLoader.getInstance().getConfigDir().resolve("jasonvoices-client.json"));
                    check(stored.contains("false"),"Disabled preference was not saved");
                } catch(Exception e) {throw new IllegalStateException(e);}
            });
            context.clickScreenButton("gui.done");
            awaitServer(context,world.getServer(),s->!JasonVoices.director.listenerEnabled(s.getPlayerList().getPlayers().getFirst().getUUID()));
            world.getServer().runOnServer(s->{
                var p=s.getPlayerList().getPlayers().getFirst();JasonVoices.director.stopSpeaking(p);
                check(!JasonVoices.director.speak(p,JasonVoices.catalog.pool("mob_hurt"),2),"Disabled listener still consumed a dialogue line");
            });
            context.getInput().pressKey(InputConstants.KEY_F8);
            context.waitForScreen(VoiceSettingsScreen.class);
            context.clickScreenButton("jasonvoices.voices_off");
            context.runOnClient(mc->{
                check(JasonVoicesClient.enabled(),"Screen toggle did not re-enable voices");
                check(JasonVoicesClient.shouldMute(SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace("entity.cow.hurt")),1)),"Vanilla voice replacement did not resume");
            });
            context.clickScreenButton("gui.done");
            awaitServer(context,world.getServer(),s->JasonVoices.director.listenerEnabled(s.getPlayerList().getPlayers().getFirst().getUUID()));
            report.put("live_toggle_key_screen_stop_restore_and_persistence",true);
            context.runOnClient(mc->mc.player.connection.sendCommand("jasonvoicesclient"));
            context.waitForScreen(VoiceSettingsScreen.class);
            context.clickScreenButton("gui.done");
            context.runOnClient(mc->mc.player.connection.sendCommand("jasonvoicesclient off"));
            context.waitFor(mc->!JasonVoicesClient.enabled());
            awaitServer(context,world.getServer(),s->!JasonVoices.director.listenerEnabled(s.getPlayerList().getPlayers().getFirst().getUUID()));
            context.runOnClient(mc->mc.player.connection.sendCommand("jasonvoicesclient on"));
            context.waitFor(mc->JasonVoicesClient.enabled());
            awaitServer(context,world.getServer(),s->JasonVoices.director.listenerEnabled(s.getPlayerList().getPlayers().getFirst().getUUID()));
            report.put("client_commands_open_and_toggle",true);
            boolean modMenu=FabricLoader.getInstance().isModLoaded("modmenu");
            report.put("modmenu_installed",modMenu);
            if(modMenu) {
                context.runOnClient(mc->{
                    try {
                        Class<?> api=Class.forName("com.terraformersmc.modmenu.api.ModMenuApi");
                        Class<?> factoryType=Class.forName("com.terraformersmc.modmenu.api.ConfigScreenFactory");
                        var integration=FabricLoader.getInstance().getEntrypoints("modmenu",Object.class).stream()
                            .filter(e->e.getClass().getName().equals("hu.yello.jasonvoices.client.ModMenuIntegration")).findFirst().orElseThrow();
                        var factory=api.getMethod("getModConfigScreenFactory").invoke(integration);
                        var screen=factoryType.getMethod("create",net.minecraft.client.gui.screens.Screen.class).invoke(factory,new Object[]{null});
                        check(screen instanceof VoiceSettingsScreen,"Wrong Mod Menu configuration screen");
                        mc.gui.setScreen((VoiceSettingsScreen)screen);
                    } catch(Exception e) {throw new IllegalStateException(e);}
                });
                context.waitForScreen(VoiceSettingsScreen.class);
                context.clickScreenButton("gui.done");
                report.put("optional_modmenu_factory",true);
            }
            long packets=context.computeOnClient(mc->JasonVoicesClient.receivedVoices());
            var golemId=new AtomicReference<UUID>();
            long hurtBefore=world.getServer().computeOnServer(s->JasonVoices.director.observedHurtEvents());
            world.getServer().runOnServer(server->{
                var player=server.getPlayerList().getPlayers().getFirst();
                var level=player.level();
                var golem=EntityTypes.IRON_GOLEM.create(level,EntitySpawnReason.COMMAND);
                check(golem!=null,"Golem creation failed");golem.setNoAi(true);
                golem.setPos(player.getX()+2,player.getY(),player.getZ());
                level.addFreshEntity(golem);golemId.set(golem.getUUID());
                golem.setHealth(golem.getHealth()-1); // Intentionally bypass damage hook.
            });
            awaitServer(context,world.getServer(),s->JasonVoices.director.observedHurtEvents()>hurtBefore);
            context.waitFor(mc->JasonVoicesClient.receivedVoices()>packets);
            report.put("hurt_fallback_for_mob_without_ambient_voice",true);
            // Use three long recordings so rapid real damage arrives well before
            // the previous recording could finish naturally. Reset only vanilla
            // invulnerability in the fixture, not the mod's admission/state.
            var rapidIds=JasonVoices.catalog.clips().stream()
                .sorted(Comparator.comparingDouble(hu.yello.jasonvoices.core.VoiceCatalog.Clip::seconds).reversed())
                .limit(3).map(hu.yello.jasonvoices.core.VoiceCatalog.Clip::id).toList();
            check(rapidIds.stream().allMatch(id->JasonVoices.catalog.clip(id).seconds()>10),"Rapid-hit recordings are too short");
            world.getServer().runOnServer(s->{
                var config=JasonVoices.settings;
                config.customPools.put("test_rapid_hurt",rapidIds);
                config.entityPools.get("minecraft:iron_golem").put("hurt","test_rapid_hurt");
                JasonVoices.director.reload(config);
                JasonVoices.director.stopSpeaking((LivingEntity)s.overworld().getEntity(golemId.get()));
            });
            context.waitFor(mc->JasonVoicesClient.activeVoice(golemId.get())==null);
            var rapidHeard=new ArrayList<String>();
            for(int hit=0;hit<4;hit++) {
                var previous=context.computeOnClient(mc->JasonVoicesClient.activeVoice(golemId.get()));
                if(previous!=null) context.runOnClient(mc->check(!previous.isStopped(),"Previous recording already ended before rapid hit"));
                world.getServer().runOnServer(s->{
                    var golem=(IronGolem)s.overworld().getEntity(golemId.get());
                    long before=JasonVoices.director.played("mob_hurt");
                    golem.damageCooldownTime=0;
                    check(golem.hurtServer(s.overworld(),golem.damageSources().generic(),1),"Damage was not applied");
                    check(JasonVoices.director.played("mob_hurt")==before+1,"Rapid hurt was suppressed or waited for a recording");
                });
                context.waitFor(mc->{var voice=JasonVoicesClient.activeVoice(golemId.get());return voice!=null && voice!=previous;});
                context.runOnClient(mc->{
                    if(previous!=null) check(previous.isStopped(),"Previous hurt voice still playing after replacement");
                    var current=JasonVoicesClient.activeVoice(golemId.get());
                    check(!current.isStopped(),"Replacement voice was not started");
                    String id=current.getIdentifier().getPath().substring("voice.".length());
                    check(rapidIds.contains(id),"Wrong rapid-hurt pool");
                    if(!rapidHeard.isEmpty()) check(!rapidHeard.getLast().equals(id),"Consecutive rapid hurt repeated a clip");
                    rapidHeard.add(id);
                });
            }
            check(new HashSet<>(rapidHeard.subList(0,3)).size()==3,"Rapid hits did not exhaust the pool before repeating");
            report.put("rapid_hurt_interrupts_active_sound_and_advances_shuffle",true);
            long deathBefore=world.getServer().computeOnServer(s->JasonVoices.director.observedDeaths());
            world.getServer().runOnServer(server->{
                var golem=(IronGolem)server.overworld().getEntity(golemId.get());
                check(golem!=null,"Golem disappeared");golem.setHealth(0);
            });
            awaitServer(context,world.getServer(),s->JasonVoices.director.observedDeaths()>deathBefore);
            context.waitTicks(25);
            world.getServer().runOnServer(s->check(JasonVoices.director.observedDeaths()==deathBefore+1,"Duplicate death event"));
            report.put("death_fallback_deduplicated",true);
            var villagerId=new AtomicReference<UUID>();
            world.getServer().runOnServer(server->{
                var player=server.getPlayerList().getPlayers().getFirst();
                var villager=EntityTypes.VILLAGER.create(player.level(),EntitySpawnReason.COMMAND);
                check(villager!=null,"Villager creation failed");villager.setNoAi(true);
                villager.setPos(player.getX()+2,player.getY(),player.getZ());
                player.level().addFreshEntity(villager);villagerId.set(villager.getUUID());
                villager.setTradingPlayer(player);
                villager.notifyTrade(new MerchantOffer(new ItemCost(Items.EMERALD,1),new ItemStack(Items.BREAD),10,1,.05f));
                check(JasonVoices.director.played("villager_trade")>0,"Trade mixin did not emit dialogue");
            });
            report.put("completed_trade_hook",true);
            for(String action:List.of("player_mine","player_mine_gold","player_chop")) {
                world.getServer().runOnServer(server->{
                    var player=server.getPlayerList().getPlayers().getFirst();
                    JasonVoices.director.stopSpeaking(player);
                    BlockPos pos=player.blockPosition().offset(1,0,0);
                    var block=action.equals("player_chop")?Blocks.OAK_LOG:action.equals("player_mine_gold")?Blocks.GOLD_ORE:Blocks.STONE;
                    player.level().setBlockAndUpdate(pos,block.defaultBlockState());
                    check(player.gameMode.destroyBlock(pos),"Block did not break: "+action);
                    check(JasonVoices.director.played(action)>0,"Missing block activity: "+action);
                });
                context.waitTicks(2);
                report.put(action,true);
            }
            world.getServer().runOnServer(server->{
                var player=server.getPlayerList().getPlayers().getFirst();
                JasonVoices.director.stopSpeaking(player);
                var cow=EntityTypes.COW.create(player.level(),EntitySpawnReason.COMMAND);
                check(cow!=null,"Cow creation failed");cow.setNoAi(true);
                cow.setPos(player.getX()+2,player.getY(),player.getZ());player.level().addFreshEntity(cow);
                cow.hurtServer(player.level(),player.damageSources().playerAttack(player),1000);
                check(JasonVoices.director.played("player_kill_cow")>0,"Cow kill context was not used");
            });
            report.put("player_kill_cow_context",true);
            var mannequinId=new AtomicReference<UUID>();
            long idleBefore=world.getServer().computeOnServer(s->JasonVoices.director.played("mob_idle"));
            world.getServer().runOnServer(server->{
                var player=server.getPlayerList().getPlayers().getFirst();
                var cfg=JasonVoices.settings;cfg.mobIdleMinTicks=20;cfg.mobIdleMaxTicks=20;
                var npc=EntityTypes.MANNEQUIN.create(player.level(),EntitySpawnReason.COMMAND);
                check(npc!=null && VoiceDirector.eligible(npc),"Mannequin is excluded from voices");
                npc.setPos(player.getX()+4,player.getY(),player.getZ());
                player.level().addFreshEntity(npc);mannequinId.set(npc.getUUID());
            });
            awaitServer(context,world.getServer(),s->JasonVoices.director.played("mob_idle")>idleBefore,400);
            long npcHurtBefore=world.getServer().computeOnServer(s->JasonVoices.director.played("mob_hurt"));
            world.getServer().runOnServer(server->{
                var player=server.getPlayerList().getPlayers().getFirst();
                var npc=(LivingEntity)player.level().getEntity(mannequinId.get());
                check(npc!=null,"Mannequin disappeared");
                JasonVoices.settings.mobIdleMinTicks=72000;JasonVoices.settings.mobIdleMaxTicks=72000;
                JasonVoices.director.stopSpeaking(npc);
                npc.hurtServer(player.level(),npc.damageSources().generic(),1);
            });
            awaitServer(context,world.getServer(),s->JasonVoices.director.played("mob_hurt")>npcHurtBefore);
            long npcDeathBefore=world.getServer().computeOnServer(s->JasonVoices.director.played("mob_death"));
            world.getServer().runOnServer(server->{
                var npc=(LivingEntity)server.overworld().getEntity(mannequinId.get());
                check(npc!=null,"Mannequin disappeared before death");npc.setHealth(0);
            });
            awaitServer(context,world.getServer(),s->JasonVoices.director.played("mob_death")>npcDeathBefore);
            report.put("mannequin_idle_hurt_death",true);
            world.getServer().runOnServer(server->{
                var player=server.getPlayerList().getPlayers().getFirst();
                var cfg=JasonVoices.settings;
                cfg.playerIdleMinTicks=20;cfg.playerIdleMaxTicks=20;
                JasonVoices.director.stopSpeaking(player);JasonVoices.director.busy(player);
            });
            awaitServer(context,world.getServer(),s->JasonVoices.director.played("player_idle")>0,400);
            report.put("player_idle",true);
            world.getServer().runOnServer(server->{
                var player=server.getPlayerList().getPlayers().getFirst();
                var cfg=JasonVoices.settings;
                cfg.playerIdleMinTicks=72000;cfg.playerIdleMaxTicks=72000;
                cfg.mobIdleMinTicks=20;cfg.mobIdleMaxTicks=20;
                JasonVoices.director.stopSpeaking(player);JasonVoices.director.busy(player);
                var cow=EntityTypes.COW.create(player.level(),EntitySpawnReason.COMMAND);
                check(cow!=null,"Idle cow creation failed");cow.setNoAi(true);
                cow.setPos(player.getX()+3,player.getY(),player.getZ());player.level().addFreshEntity(cow);
            });
            awaitServer(context,world.getServer(),s->JasonVoices.director.played("mob_idle")>0,400);
            report.put("mob_idle",true);
            context.takeScreenshot("jasonvoices-integration");
            world.getServer().runOnServer(server->{
                var player=server.getPlayerList().getPlayers().getFirst();
                JasonVoices.director.stopSpeaking(player);
                player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
                player.hurtServer(player.level(),player.damageSources().generic(),1);
            });
            awaitServer(context,world.getServer(),s->JasonVoices.director.played("player_hurt")>0);
            report.put("player_hurt",true);
            context.waitTicks(2);
            world.getServer().runOnServer(server->{
                var player=server.getPlayerList().getPlayers().getFirst();
                player.hurtServer(player.level(),player.damageSources().generic(),1000);
            });
            awaitServer(context,world.getServer(),s->JasonVoices.director.played("player_death")>0);
            context.waitTicks(3);
            report.put("player_death",true);
            report.put("voice_packets_received",context.computeOnClient(mc->JasonVoicesClient.receivedVoices())-packets);
            report.put("status","passed");
        }
        try {Files.writeString(FabricLoader.getInstance().getGameDir().resolve("jasonvoices-smoke-report.json"),new GsonBuilder().setPrettyPrinting().create().toJson(report));}
        catch(Exception e) {throw new IllegalStateException(e);}
    }
}
