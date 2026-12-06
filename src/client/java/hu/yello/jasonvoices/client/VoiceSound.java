package hu.yello.jasonvoices.client;

import hu.yello.jasonvoices.*;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

public final class VoiceSound extends AbstractTickableSoundInstance {
    private final int entityId;
    private final UUID actor;
    private final int maximumTicks;
    private final ClientLevel level;
    private int age;
    public final int priority;
    public VoiceSound(VoicePayload payload,SoundSource source,boolean ownVoice) {
        super(JasonVoices.sound(payload.clip()),source,RandomSource.create());
        actor=payload.actor();entityId=payload.entityId();priority=payload.priority();
        level=Minecraft.getInstance().level;
        maximumTicks=(int)Math.ceil(JasonVoices.catalog.clip(payload.clip()).seconds()*20)+40;
        volume=Math.clamp(payload.volume(),0,2);pitch=1;
        relative=ownVoice;
        attenuation=ownVoice?SoundInstance.Attenuation.NONE:SoundInstance.Attenuation.LINEAR;
        if(!ownVoice) {x=payload.x();y=payload.y();z=payload.z();}
    }
    @Override public void tick() {
        if(++age>maximumTicks || Minecraft.getInstance().level!=level) {stop();return;}
        if(!relative && priority<3 && level!=null) {
            var entity=level.getEntity(entityId);
            if(entity!=null && actor.equals(entity.getUUID()) && !entity.isRemoved()) {
                x=entity.getX();y=entity.getEyeY();z=entity.getZ();
            }
        }
    }
    public void finish() { stop(); }
}
