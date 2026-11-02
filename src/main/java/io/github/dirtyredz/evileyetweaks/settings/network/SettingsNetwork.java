package io.github.dirtyredz.evileyetweaks.settings.network;
import io.github.dirtyredz.evileyetweaks.settings.SettingsRegistration;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

public final class SettingsNetwork {
    private static final AtomicLong messages=new AtomicLong();
    public static java.util.function.BiConsumer<Object,SettingsWireFormat.Chunk> clientReceiver=(connection,chunk)->{};
    private SettingsNetwork(){}
    public static void register(RegisterPayloadHandlersEvent event){
        var registrar=event.registrar("settings-1").optional();
        registrar.playToServer(SettingsRequestPayload.TYPE,SettingsRequestPayload.STREAM_CODEC,(payload,context)->
            context.enqueueWork(()->{if(context.connection().isConnected()&&context.player() instanceof ServerPlayer player)SettingsRegistration.receive(player,payload.chunk());}));
        registrar.playToClient(SettingsResponsePayload.TYPE,SettingsResponsePayload.STREAM_CODEC,(payload,context)->
            context.enqueueWork(()->clientReceiver.accept(context.connection(),payload.chunk())));
    }
    public static void writeChunk(RegistryFriendlyByteBuf buffer,SettingsWireFormat.Chunk chunk){
        buffer.writeLong(chunk.message());buffer.writeVarInt(chunk.index());buffer.writeVarInt(chunk.total());
        buffer.writeByteArray(chunk.data());
    }
    public static SettingsWireFormat.Chunk readChunk(RegistryFriendlyByteBuf buffer){
        return new SettingsWireFormat.Chunk(buffer.readLong(),buffer.readVarInt(),buffer.readVarInt(),buffer.readByteArray(SettingsWireFormat.CHUNK));
    }
    public static void send(ServerPlayer player,Map<String,Object> message){
        if(!player.connection.hasChannel(SettingsResponsePayload.TYPE))return;
        List<SettingsWireFormat.Chunk> chunks;
        try{chunks=SettingsWireFormat.chunks(messages.incrementAndGet(),message);}
        catch(IllegalArgumentException ex){chunks=SettingsWireFormat.chunks(messages.incrementAndGet(),
            Map.of("kind","unavailable","message","Unsupported size: settings exceed protocol limits"));}
        for(var chunk:chunks)PacketDistributor.sendToPlayer(player,new SettingsResponsePayload(chunk));
    }
}
