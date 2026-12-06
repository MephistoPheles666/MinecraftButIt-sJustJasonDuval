package hu.yello.jasonvoices;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** A listener preference, never a request to change other players' settings. */
public record ClientEnabledPayload(boolean enabled) implements CustomPacketPayload {
    public static final Type<ClientEnabledPayload> TYPE=new Type<>(JasonVoices.id("client_enabled"));
    public static final StreamCodec<RegistryFriendlyByteBuf,ClientEnabledPayload> CODEC=new StreamCodec<>() {
        public ClientEnabledPayload decode(RegistryFriendlyByteBuf b) {return new ClientEnabledPayload(b.readBoolean());}
        public void encode(RegistryFriendlyByteBuf b,ClientEnabledPayload p) {b.writeBoolean(p.enabled());}
    };
    public Type<? extends CustomPacketPayload> type() {return TYPE;}
}
