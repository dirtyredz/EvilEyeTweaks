package io.github.dirtyredz.evileyetweaks.settings.network;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
public record SettingsRequestPayload(SettingsWireFormat.Chunk chunk) implements CustomPacketPayload {
    public static final Type<SettingsRequestPayload> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("evileye_tweaks","settings_request_v1"));
    public static final StreamCodec<RegistryFriendlyByteBuf,SettingsRequestPayload> STREAM_CODEC=StreamCodec.of(
        (b,v)->SettingsNetwork.writeChunk(b,v.chunk()),b->new SettingsRequestPayload(SettingsNetwork.readChunk(b)));
    @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
}

