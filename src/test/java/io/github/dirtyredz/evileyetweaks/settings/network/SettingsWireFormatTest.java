package io.github.dirtyredz.evileyetweaks.settings.network;
import org.junit.jupiter.api.Test;
import java.util.*;
import java.io.*;
import static org.junit.jupiter.api.Assertions.*;
class SettingsWireFormatTest {
    @Test void typedRoundTripAndChunkAssembly(){
        Map<String,Object> value=Map.of("integer",3,"long",5L,"double",0.25,"boolean",true,"list",List.of("a","b"),"nested",Map.of("text","hello"));
        assertEquals(value,SettingsWireFormat.decode(SettingsWireFormat.encode(value)));
        var large=new LinkedHashMap<String,Object>();for(int i=0;i<100;i++)large.put("key"+i,"x".repeat(1000));
        var chunks=SettingsWireFormat.chunks(1,large);assertTrue(chunks.size()>1);
        var assembly=new SettingsWireFormat.Assembly();Map<String,Object> result=null;
        for(var chunk:chunks)result=assembly.accept(chunk,1);
        assertEquals(large,result);
    }
    @Test void boundsMalformedDuplicateAndNonFiniteAreRejected()throws Exception{
        assertThrows(IllegalArgumentException.class,()->SettingsWireFormat.encode(Map.of("x","a".repeat(4097))));
        assertThrows(IllegalArgumentException.class,()->SettingsWireFormat.encode(Map.of("x",Collections.nCopies(1025,"a"))));
        assertThrows(IllegalArgumentException.class,()->SettingsWireFormat.encode(Map.of("x",Double.NaN)));
        assertThrows(IllegalArgumentException.class,()->SettingsWireFormat.decode(new byte[]{99}));
        var bytes=new ByteArrayOutputStream();var out=new DataOutputStream(bytes);
        out.writeByte(7);out.writeInt(2);
        for(int i=0;i<2;i++){out.writeInt(1);out.writeByte('x');out.writeByte(3);out.writeInt(i);}
        assertThrows(IllegalArgumentException.class,()->SettingsWireFormat.decode(bytes.toByteArray()));
        var oversized=new LinkedHashMap<String,Object>();for(int i=0;i<400;i++)oversized.put("k"+i,"x".repeat(4096));
        assertThrows(IllegalArgumentException.class,()->SettingsWireFormat.encode(oversized));
    }
    @Test void staleAndOutOfOrderChunksCannotComplete(){
        var assembly=new SettingsWireFormat.Assembly();
        assertThrows(IllegalArgumentException.class,()->assembly.accept(new SettingsWireFormat.Chunk(1,1,2,new byte[]{1}),0));
        assembly.accept(new SettingsWireFormat.Chunk(2,0,2,new byte[]{1}),0);
        assertThrows(IllegalArgumentException.class,()->assembly.accept(new SettingsWireFormat.Chunk(2,1,2,new byte[]{1}),10001));
        assertThrows(IllegalArgumentException.class,()->new SettingsWireFormat.Chunk(1,0,50,new byte[]{1}));
    }
}

