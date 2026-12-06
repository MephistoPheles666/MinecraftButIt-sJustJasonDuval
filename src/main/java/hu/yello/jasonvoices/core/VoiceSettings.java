package hu.yello.jasonvoices.core;

import java.util.*;

public final class VoiceSettings {
    public boolean enabled=true;
    public boolean muteVanillaVoices=true;
    public double activityChance=0.10;
    public double hearingRange=32;
    public float mobVolume=0.85f;
    public float playerVolume=0.9f;
    public int maxNearbySpeakers=3;
    public int tradeCooldownTicks=50;
    public int activityCooldownTicks=160;
    public int mobIdleMinTicks=600;
    public int mobIdleMaxTicks=1800;
    public int playerIdleMinTicks=900;
    public int playerIdleMaxTicks=2400;
    public Map<String,Map<String,String>> entityPools=new TreeMap<>();
    public Map<String,List<String>> customPools=new TreeMap<>();
    public void validate() {
        activityChance=Double.isFinite(activityChance)?Math.clamp(activityChance,0,1):.10;
        hearingRange=Double.isFinite(hearingRange)?Math.clamp(hearingRange,4,32):32;
        mobVolume=Float.isFinite(mobVolume)?Math.clamp(mobVolume,0,2):.85f;
        playerVolume=Float.isFinite(playerVolume)?Math.clamp(playerVolume,0,2):.9f;
        maxNearbySpeakers=Math.clamp(maxNearbySpeakers,1,16);
        tradeCooldownTicks=Math.max(0,tradeCooldownTicks);
        activityCooldownTicks=Math.max(0,activityCooldownTicks);
        mobIdleMinTicks=Math.clamp(mobIdleMinTicks,20,72000);
        mobIdleMaxTicks=Math.clamp(mobIdleMaxTicks,mobIdleMinTicks,72000);
        playerIdleMinTicks=Math.clamp(playerIdleMinTicks,20,72000);
        playerIdleMaxTicks=Math.clamp(playerIdleMaxTicks,playerIdleMinTicks,72000);
        if(entityPools==null) entityPools=new TreeMap<>();
        if(customPools==null) customPools=new TreeMap<>();
        entityPools.replaceAll((id,map)->map==null?new TreeMap<>():new TreeMap<>(map));
        entityPools.values().forEach(map->map.entrySet().removeIf(entry->entry.getKey()==null||entry.getValue()==null));
        customPools.replaceAll((name,ids)->ids==null?List.of():ids.stream().filter(Objects::nonNull).distinct().toList());
    }
    public List<String> resolve(VoiceCatalog catalog, String entityType, String event, boolean player) {
        String fallback=(player?"player_":"mob_")+event;
        String name=entityPools.getOrDefault(entityType,Map.of()).getOrDefault(event,fallback);
        List<String> specified=customPools.containsKey(name)?customPools.get(name):catalog.pool(name);
        var ids=new ArrayList<>(specified==null?List.<String>of():specified);
        ids.removeIf(id->catalog.clip(id)==null);
        if(ids.size()<2) {
            for(String id:catalog.pool(fallback)) {
                if(!ids.contains(id)) ids.add(id);
                if(ids.size()>=3) break;
            }
        }
        return ids.stream().distinct().sorted().toList();
    }
    public boolean rollActivity(java.util.random.RandomGenerator random) { return random.nextDouble()<activityChance; }
}
