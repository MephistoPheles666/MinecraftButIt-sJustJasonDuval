package hu.yello.jasonvoices;

import hu.yello.jasonvoices.core.*;
import java.util.*;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

public final class VoiceDirector {
    private final MinecraftServer server;
    private final VoiceCatalog catalog;
    private VoiceSettings config;
    private final ShuffleStore shuffle;
    private final Random random=new Random();
    private final Map<UUID,Actor> actors=new HashMap<>();
    private final Map<UUID,Active> active=new HashMap<>();
    private final Set<UUID> disabledListeners=new HashSet<>();
    public void setListenerEnabled(UUID player,boolean enabled) {
        if(enabled) disabledListeners.remove(player); else disabledListeners.add(player);
        // Do not leave an unheard line blocking the next event after re-enabling.
        if(!enabled) for(var voice:new ArrayList<>(active.values()))
            if(listeners(voice.level,voice.pos).isEmpty()) stop(voice);
    }
    public boolean listenerEnabled(UUID player) {return !disabledListeners.contains(player);}
    private final Map<String,List<String>> resolvedPools=new HashMap<>();
    private long observedHurtEvents,observedDeaths;
    private final Map<String,Long> played=new TreeMap<>();
    private record Active(UUID actor, ServerLevel level, Vec3 pos, int priority, long end) {}
    private static final class Actor {
        long idleAt,tradeAt,activityAt,seen;
        boolean died;
        float health;
    }
    public VoiceDirector(MinecraftServer server,VoiceCatalog catalog,VoiceSettings settings) {
        this.server=server;this.catalog=catalog;this.config=settings;
        shuffle=new ShuffleStore(server.getWorldPath(LevelResource.ROOT).resolve("data/jasonvoices-shuffle.json"));
        ensureProfiles();
    }
    private long now() { return server.overworld().getGameTime(); }
    public static boolean eligible(LivingEntity e) { return !(e instanceof ArmorStand); }
    private long idleDelay(boolean player) {
        int min=player?config.playerIdleMinTicks:config.mobIdleMinTicks;
        int max=player?config.playerIdleMaxTicks:config.mobIdleMaxTicks;
        return min+random.nextInt(max-min+1);
    }
    private Actor actor(LivingEntity e) {
        Actor value=actors.computeIfAbsent(e.getUUID(),id->{ var a=new Actor();a.health=e.getHealth();a.idleAt=now()+idleDelay(e instanceof ServerPlayer);return a; });
        value.seen=now();
        return value;
    }
    private void stimulated(LivingEntity e,Actor a) { a.idleAt=now()+idleDelay(e instanceof ServerPlayer); }
    public void busy(ServerPlayer player) { stimulated(player,actor(player)); }
    public long observedHurtEvents() { return observedHurtEvents; }
    public long observedDeaths() { return observedDeaths; }
    public long played(String event) { return played.getOrDefault(event,0L); }
    private void count(String event) {played.merge(event,1L,Long::sum);}
    public void stopSpeaking(LivingEntity e) {var value=active.get(e.getUUID());if(value!=null)stop(value);}
    public void track(LivingEntity e) { if(eligible(e)) actor(e); }
    public void unloaded(LivingEntity e) {
        if(eligible(e) && !e.isAlive()) death(e,lastDamage(e));
    }
    private DamageSource lastDamage(LivingEntity e) {
        DamageSource source=e.getLastDamageSource();
        return source==null?e.damageSources().generic():source;
    }
    private List<String> pool(LivingEntity e,String event) {
        String type=BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();
        return resolvedPools.computeIfAbsent(type+"/"+event,k->config.resolve(catalog,type,event,e instanceof ServerPlayer));
    }
    public void ensureProfiles() {
        for(var id:BuiltInRegistries.ENTITY_TYPE.keySet()) {
            boolean player=id.toString().equals("minecraft:player");
            var profile=config.entityPools.computeIfAbsent(id.toString(),k->new TreeMap<>());
            profile.putIfAbsent("idle",player?"player_idle":"mob_idle");
            profile.putIfAbsent("hurt",player?"player_hurt":"mob_hurt");
            profile.putIfAbsent("death",player?"player_death":"mob_death");
        }
        SettingsStore.save(config);
    }
    public void reload(VoiceSettings settings) {
        config=settings;resolvedPools.clear();ensureProfiles();
        for(var player:server.getPlayerList().getPlayers()) hello(player);
    }
    public void hello(ServerPlayer player) {
        if(ServerPlayNetworking.canSend(player,HelloPayload.TYPE))
            ServerPlayNetworking.send(player,new HelloPayload(catalog.hash,config.enabled,config.muteVanillaVoices));
    }
    public void hurt(LivingEntity e,boolean blocked,float baseDamage,float damage) {
        if(!eligible(e) || blocked || (baseDamage<=0 && damage<=0) || !e.isAlive()) return;
        Actor a=actor(e);a.health=e.getHealth();a.died=false;stimulated(e,a);observedHurtEvents++;
        if(speak(e,pool(e,"hurt"),2)) count(e instanceof ServerPlayer?"player_hurt":"mob_hurt");
    }
    public void death(LivingEntity e,DamageSource source) {
        if(!eligible(e)) return;
        Actor a=actor(e);
        if(a.died) return;
        a.died=true;stimulated(e,a);observedDeaths++;
        if(speak(e,pool(e,"death"),3)) count(e instanceof ServerPlayer?"player_death":"mob_death");
        LivingEntity credit=source.getEntity() instanceof LivingEntity living?living:e.getKillCredit();
        if(credit instanceof ServerPlayer player && !player.getUUID().equals(e.getUUID())) {
            String type=BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();
            activity(player,type.equals("minecraft:cow")||type.equals("minecraft:mooshroom")?"player_kill_cow":"player_kill");
        }
    }
    public void interact(LivingEntity e,ServerPlayer player) {
        busy(player);
        if(e instanceof AbstractVillager) {
            Actor a=actor(e);stimulated(e,a);
            if(now()>=a.tradeAt && speak(e,catalog.pool("villager_talk"),1)) {a.tradeAt=now()+config.tradeCooldownTicks;count("villager_talk");}
        } else if(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString().equals("minecraft:cow")) {
            activity(player,"player_interact_cow");
        }
    }
    public void trade(AbstractVillager e) {
        Actor a=actor(e);stimulated(e,a);
        if(now()>=a.tradeAt && speak(e,catalog.pool("villager_trade"),1)) {a.tradeAt=now()+config.tradeCooldownTicks;count("villager_trade");}
    }
    public void activity(ServerPlayer player,String poolName) {
        if(!player.isAlive() || player.isSpectator()) return;
        Actor a=actor(player);stimulated(player,a);
        if(now()<a.activityAt || !config.rollActivity(random)) return;
        if(speak(player,catalog.pool(poolName),1)) {a.activityAt=now()+config.activityCooldownTicks;count(poolName);}
    }
    public void tick() {
        long time=now();
        active.values().removeIf(v->v.end<=time);
        if(time%200==0) shuffle.save();
        if(time%600==0) actors.entrySet().removeIf(entry->time-entry.getValue().seen>600);
        if(!config.enabled) return;
        for(ServerLevel level:server.getAllLevels()) {
            for(Entity entity:level.getAllEntities()) {
                if(!(entity instanceof LivingEntity e) || !eligible(e)) continue;
                if(e instanceof ServerPlayer p && p.isSpectator()) continue;
                Actor a=actor(e);
                // Covers bosses and custom living mobs that bypass the normal
                // vanilla hurt/death hooks or have no native sound event.
                if(!e.isAlive()) {death(e,lastDamage(e));continue;}
                if(e.getHealth()<a.health) hurt(e,false,a.health-e.getHealth(),a.health-e.getHealth());
                a.health=e.getHealth();a.died=false;
                if(time%20!=0) continue;
                if(time<a.idleAt || e.isSleeping()) continue;
                if(e instanceof ServerPlayer && e.getDeltaMovement().horizontalDistanceSqr()>.0025) continue;
                if(e instanceof ServerPlayer p && (p.containerMenu!=p.inventoryMenu || p.isUsingItem())) continue;
                if(e instanceof Mob mob && mob.getTarget()!=null) continue;
                if(e instanceof AbstractVillager merchant && merchant.getTradingPlayer()!=null) continue;
                if(speak(e,pool(e,"idle"),0)) {a.idleAt=time+idleDelay(e instanceof ServerPlayer);count(e instanceof ServerPlayer?"player_idle":"mob_idle");}
                else a.idleAt=time+40+random.nextInt(80);
            }
        }
    }
    private List<ServerPlayer> listeners(ServerLevel level,Vec3 pos) {
        double radius=config.hearingRange*config.hearingRange;
        return level.players().stream().filter(p->listenerEnabled(p.getUUID()) && p.position().distanceToSqr(pos)<=radius && ServerPlayNetworking.canSend(p,VoicePayload.TYPE)).toList();
    }
    public boolean speak(LivingEntity e,List<String> ids,int priority) {
        if(!config.enabled || !(e.level() instanceof ServerLevel level) || ids.isEmpty()) return false;
        var hearers=listeners(level,e.position());
        if(hearers.isEmpty()) return false;
        long time=now();
        active.values().removeIf(v->v.end<=time);
        Active own=active.get(e.getUUID());
        // Every new damage event replaces the previous hurt line immediately.
        // Idle/trade repeats still wait; death retains priority over injury.
        if(own!=null && (own.priority>priority || (own.priority==priority && priority!=2))) return false;
        var nearby=active.values().stream().filter(v->v.level==level && !v.actor.equals(e.getUUID()) && v.pos.distanceToSqr(e.position())<config.hearingRange*config.hearingRange*4).toList();
        if(priority==0 && nearby.stream().anyMatch(v->v.priority==0)) return false;
        Active evict=null;
        if(nearby.size()>=config.maxNearbySpeakers) {
            evict=nearby.stream().min(Comparator.comparingInt(Active::priority).thenComparingLong(Active::end)).orElseThrow();
            if(evict.priority>=priority && priority<3) return false;
        }
        // Only consume the next line after admission. Dropped damage/idle events
        // cannot silently exhaust or reset the shuffle permutation.
        String id=shuffle.next(ids);
        if(id==null) return false;
        var clip=catalog.clip(id);
        if(evict!=null) stop(evict);
        if(own!=null) stop(own);
        float volume=e instanceof ServerPlayer?config.playerVolume:config.mobVolume;
        var payload=new VoicePayload(e.getId(),e.getUUID(),id,e.getX(),e.getEyeY(),e.getZ(),volume,e.getSoundSource().ordinal(),priority);
        for(var player:hearers) ServerPlayNetworking.send(player,payload);
        active.put(e.getUUID(),new Active(e.getUUID(),level,e.position(),priority,time+(long)Math.ceil(clip.seconds()*20)+4));
        return true;
    }
    private void stop(Active voice) {
        var stop=new VoicePayload(0,voice.actor,"",0,0,0,0,0,0);
        for(var player:voice.level.players()) if(ServerPlayNetworking.canSend(player,VoicePayload.TYPE)) ServerPlayNetworking.send(player,stop);
        active.remove(voice.actor);
    }
    public void save() { shuffle.save(); }
}
