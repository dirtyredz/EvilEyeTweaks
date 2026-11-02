package io.github.dirtyredz.evileyetweaks.settings.network;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
public record SettingsResponsePayload(SettingsWireFormat.Chunk chunk) implements CustomPacketPayload {
    public static final Type<SettingsResponsePayload> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("evileye_tweaks","settings_response_v1"));
    public static final StreamCodec<RegistryFriendlyByteBuf,SettingsResponsePayload> STREAM_CODEC=StreamCodec.of(
        (b,v)->SettingsNetwork.writeChunk(b,v.chunk()),b->new SettingsResponsePayload(SettingsNetwork.readChunk(b)));
    @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
}

