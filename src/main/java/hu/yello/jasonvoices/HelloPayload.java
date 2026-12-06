package hu.yello.jasonvoices;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record HelloPayload(String catalogHash, boolean enabled, boolean muteVanilla) implements CustomPacketPayload {
    public static final Type<HelloPayload> TYPE=new Type<>(JasonVoices.id("hello"));
    public static final StreamCodec<RegistryFriendlyByteBuf,HelloPayload> CODEC=new StreamCodec<>() {
        public HelloPayload decode(RegistryFriendlyByteBuf b) { return new HelloPayload(b.readUtf(64),b.readBoolean(),b.readBoolean()); }
        public void encode(RegistryFriendlyByteBuf b,HelloPayload p) { b.writeUtf(p.catalogHash,64); b.writeBoolean(p.enabled);b.writeBoolean(p.muteVanilla); }
    };
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
