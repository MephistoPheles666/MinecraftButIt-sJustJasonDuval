package hu.yello.jasonvoices;

import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record VoicePayload(int entityId, UUID actor, String clip, double x, double y, double z, float volume, int source, int priority) implements CustomPacketPayload {
    public static final Type<VoicePayload> TYPE=new Type<>(JasonVoices.id("voice"));
    public static final StreamCodec<RegistryFriendlyByteBuf,VoicePayload> CODEC=new StreamCodec<>() {
        public VoicePayload decode(RegistryFriendlyByteBuf b) {
            return new VoicePayload(b.readVarInt(),b.readUUID(),b.readUtf(64),b.readDouble(),b.readDouble(),b.readDouble(),b.readFloat(),b.readVarInt(),b.readVarInt());
        }
        public void encode(RegistryFriendlyByteBuf b,VoicePayload p) {
            b.writeVarInt(p.entityId); b.writeUUID(p.actor); b.writeUtf(p.clip,64);
            b.writeDouble(p.x);b.writeDouble(p.y);b.writeDouble(p.z);b.writeFloat(p.volume);b.writeVarInt(p.source);b.writeVarInt(p.priority);
        }
    };
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
