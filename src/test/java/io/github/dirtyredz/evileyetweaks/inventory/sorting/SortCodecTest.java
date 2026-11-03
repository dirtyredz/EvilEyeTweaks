package io.github.dirtyredz.evileyetweaks.inventory.sorting;
import io.github.dirtyredz.evileyetweaks.inventory.actions.StorageTopology;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.core.RegistryAccess;
import io.netty.buffer.Unpooled;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class SortCodecTest {
    RegistryFriendlyByteBuf buffer(){return new RegistryFriendlyByteBuf(Unpooled.buffer(),RegistryAccess.EMPTY);}
    @Test void requestAndStateRoundTripThrough108(){
        assertEquals(108,StorageTopology.MAX_STORAGE_INDICES);
        for(int count:new int[]{27,45,54,81,108}){
            var indices=IntStream.range(0,count).boxed().toList();var b=buffer();
            try{
                var request=new SortRequestPayload(7,33L,false,indices);
                SortRequestPayload.STREAM_CODEC.encode(b,request);assertEquals(request,SortRequestPayload.STREAM_CODEC.decode(b));
                b.clear();var state=new SortStatePayload(7,33L,IntStream.range(count,count+27).boxed().toList(),indices);
                SortStatePayload.STREAM_CODEC.encode(b,state);assertEquals(state,SortStatePayload.STREAM_CODEC.decode(b));
            }finally{b.release();}
        }
    }
    @Test void bothDirectionsRejectOversizedLists(){
        var b=buffer();try{
            var oversized=IntStream.range(0,109).boxed().toList();
            assertThrows(IllegalArgumentException.class,()->SortRequestPayload.STREAM_CODEC.encode(b,new SortRequestPayload(7,33L,false,oversized)));
            for(boolean main:new boolean[]{false,true}){
                b.clear();
                assertThrows(IllegalArgumentException.class,()->SortStatePayload.STREAM_CODEC.encode(b,
                    new SortStatePayload(7,33L,main?oversized:java.util.List.of(),main?java.util.List.of():oversized)));
            }
            for(int invalid:new int[]{109,-1}){
                b.clear();b.writeVarInt(7);b.writeLong(33L);b.writeBoolean(false);b.writeVarInt(invalid);
                assertThrows(IllegalArgumentException.class,()->SortRequestPayload.STREAM_CODEC.decode(b));
                for(boolean main:new boolean[]{false,true}){
                    b.clear();b.writeVarInt(7);b.writeLong(33L);
                    if(!main)b.writeVarInt(0);
                    b.writeVarInt(invalid);
                    assertThrows(IllegalArgumentException.class,()->SortStatePayload.STREAM_CODEC.decode(b));
                }
            }
        }finally{b.release();}
    }
}
