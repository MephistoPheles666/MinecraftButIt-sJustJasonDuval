package hu.yello.jasonvoices.core;

import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class VoicePolicyTest {
    @Test void activityChanceHasCorrectBoundaryAndDefaultsToTenPercent() {
        var settings=new VoiceSettings();
        assertEquals(.10,settings.activityChance);
        var random=new Random(){@Override public double nextDouble(){return .099999;}};
        assertTrue(settings.rollActivity(random));
        assertFalse(settings.rollActivity(new Random(){@Override public double nextDouble(){return .10;}}));
        settings.activityChance=0; assertFalse(settings.rollActivity(new Random(5)));
        settings.activityChance=1; assertTrue(settings.rollActivity(new Random(5)));
    }
    @Test void muteOnlyEntityVocalizationsPreservingStepsAndWorldSound() {
        for(String event:List.of("entity.cow.hurt","entity.villager.trade","entity.player.hurt_drown","entity.wolf.growl","entity.zombie.death","entity.panda.worried_ambient","entity.fox.aggro"))
            assertTrue(VoiceMuteFilter.matches("minecraft",event),event);
        for(String event:List.of("entity.cow.step","entity.skeleton.shoot","block.stone.break","music.game"))
            assertFalse(VoiceMuteFilter.matches("minecraft",event),event);
        assertFalse(VoiceMuteFilter.matches("jasonvoices","voice.part2_030924"));
    }
    @Test void allDefaultsHaveSufficientUniqueClipsAndRealContextSpecificLines() throws Exception {
        var catalog=new VoiceCatalog(getClass().getResourceAsStream("/assets/jasonvoices/catalog.json"));
        assertEquals(49162,catalog.clips().size());
        for(var entry:catalog.pools().entrySet()) {
            assertTrue(entry.getValue().size()>=3,entry.getKey());
            assertEquals(entry.getValue().size(),new HashSet<>(entry.getValue()).size());
            for(var id:entry.getValue()) assertNotNull(catalog.clip(id));
        }
        assertEquals("Bye, cow.",catalog.clip("part2_030924").text());
        assertTrue(catalog.pool("player_kill_cow").contains("part2_030924"));
        assertFalse(catalog.pool("mob_death").contains("part2_030924"));
        var settings=new VoiceSettings();
        assertEquals(catalog.pool("mob_hurt"),settings.resolve(catalog,"mod:silent_living_mob","hurt",false));
        settings.entityPools.put("mod:silent_living_mob",Map.of("hurt","singleton"));
        settings.customPools.put("singleton",List.of("part2_030924"));
        assertTrue(settings.resolve(catalog,"mod:silent_living_mob","hurt",false).size()>=3);
    }
}
