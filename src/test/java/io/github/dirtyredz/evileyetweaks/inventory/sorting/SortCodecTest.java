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
    @Test void requestAndStateRoundTripAt108AndMaximum(){
        for(int count:new int[]{108,StorageTopology.MAX_STORAGE_INDICES}){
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
            assertThrows(IllegalArgumentException.class,()->SortRequestPayload.writeIndices(b,IntStream.rangeClosed(0,StorageTopology.MAX_STORAGE_INDICES).boxed().toList()));
            b.clear();b.writeVarInt(StorageTopology.MAX_STORAGE_INDICES+1);
            assertThrows(IllegalArgumentException.class,()->SortRequestPayload.readIndices(b));
            b.clear();b.writeVarInt(-1);assertThrows(IllegalArgumentException.class,()->SortRequestPayload.readIndices(b));
        }finally{b.release();}
    }
}
