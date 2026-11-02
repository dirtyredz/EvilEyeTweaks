package io.github.dirtyredz.evileyetweaks.settings.network;

import java.io.*;
import java.nio.charset.*;
import java.util.*;

/** Bounded typed format. Sizes are checked before allocation; unknown tags and duplicate keys fail closed. */
public final class SettingsWireFormat {
    public static final int CHUNK=24*1024, MAX=1024*1024, ENTRIES=4096, LIST=1024, STRING=4096;
    private SettingsWireFormat() {}
    public static byte[] encode(Map<String,Object> value) {
        try {
            var bytes=new ByteArrayOutputStream();
            var out=new DataOutputStream(new FilterOutputStream(bytes){
                private int size;
                @Override public void write(int b)throws IOException{if(++size>MAX)throw new IOException("Unsupported size");out.write(b);}
                @Override public void write(byte[] b,int off,int len)throws IOException{if(size+len>MAX)throw new IOException("Unsupported size");size+=len;out.write(b,off,len);}
            });
            write(out,value,0);out.flush();return bytes.toByteArray();
        }catch(IOException ex){throw new IllegalArgumentException("Unsupported size or value",ex);}
    }
    @SuppressWarnings("unchecked")
    public static Map<String,Object> decode(byte[] bytes) {
        if(bytes.length>MAX)throw new IllegalArgumentException("Unsupported size");
        try {
            var in=new DataInputStream(new ByteArrayInputStream(bytes));
            Object value=read(in,0);
            if(!(value instanceof Map<?,?>)||in.available()!=0)throw new IOException("Invalid root or trailing bytes");
            return (Map<String,Object>)value;
        }catch(IOException ex){throw new IllegalArgumentException("Malformed settings message",ex);}
    }
    private static void string(DataOutputStream out,String value)throws IOException{
        byte[] bytes=value.getBytes(StandardCharsets.UTF_8);if(bytes.length>STRING)throw new IOException("String too long");
        out.writeInt(bytes.length);out.write(bytes);
    }
    private static String string(DataInputStream in)throws IOException{
        int size=bound(in.readInt(),STRING);
        byte[] bytes=in.readNBytes(size);if(bytes.length!=size)throw new EOFException();
        try{return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).decode(java.nio.ByteBuffer.wrap(bytes)).toString();}
        catch(CharacterCodingException ex){throw new IOException(ex);}
    }
    private static int bound(int size,int max)throws IOException{if(size<0||size>max)throw new IOException("Invalid size");return size;}
    private static void write(DataOutputStream out,Object value,int depth)throws IOException{
        if(depth>8)throw new IOException("Too deep");
        if(value instanceof String s){out.writeByte(1);string(out,s);}
        else if(value instanceof Boolean b){out.writeByte(2);out.writeBoolean(b);}
        else if(value instanceof Integer n){out.writeByte(3);out.writeInt(n);}
        else if(value instanceof Long n){out.writeByte(4);out.writeLong(n);}
        else if(value instanceof Double n){if(!Double.isFinite(n))throw new IOException("Non-finite");out.writeByte(5);out.writeDouble(n);}
        else if(value instanceof List<?> list){bound(list.size(),LIST);out.writeByte(6);out.writeInt(list.size());for(Object item:list)write(out,item,depth+1);}
        else if(value instanceof Map<?,?> map){bound(map.size(),ENTRIES);out.writeByte(7);out.writeInt(map.size());for(var e:map.entrySet()){string(out,(String)e.getKey());write(out,e.getValue(),depth+1);}}
        else throw new IOException("Unsupported value");
    }
    private static Object read(DataInputStream in,int depth)throws IOException{
        if(depth>8)throw new IOException("Too deep");
        return switch(in.readUnsignedByte()){
            case 1->string(in);
            case 2->{int b=in.readUnsignedByte();if(b>1)throw new IOException("Boolean");yield b==1;}
            case 3->in.readInt();
            case 4->in.readLong();
            case 5->{double n=in.readDouble();if(!Double.isFinite(n))throw new IOException("Non-finite");yield n;}
            case 6->{int size=bound(in.readInt(),LIST);List<Object> list=new ArrayList<>(size);for(int i=0;i<size;i++)list.add(read(in,depth+1));yield List.copyOf(list);}
            case 7->{int size=bound(in.readInt(),ENTRIES);Map<String,Object> map=new LinkedHashMap<>();for(int i=0;i<size;i++){
                String key=string(in);if(map.containsKey(key))throw new IOException("Duplicate path");map.put(key,read(in,depth+1));}yield Collections.unmodifiableMap(map);}
            default->throw new IOException("Unknown type");
        };
    }
    public record Chunk(long message,int index,int total,byte[] data) {
        public Chunk {
            if(index<0||total<1||total>(MAX+CHUNK-1)/CHUNK||index>=total||data.length<1||data.length>CHUNK)
                throw new IllegalArgumentException("Invalid chunk");
            data=data.clone();
        }
    }
    public static List<Chunk> chunks(long message,Map<String,Object> value) {
        byte[] bytes=encode(value);List<Chunk> chunks=new ArrayList<>();int total=(bytes.length+CHUNK-1)/CHUNK;
        for(int i=0;i<total;i++)chunks.add(new Chunk(message,i,total,Arrays.copyOfRange(bytes,i*CHUNK,Math.min(bytes.length,(i+1)*CHUNK))));
        return chunks;
    }
    public static final class Assembly {
        private long message=-1,started;
        private int index,total;
        private ByteArrayOutputStream bytes;
        public Map<String,Object> accept(Chunk chunk,long now) {
            if(bytes!=null&&now-started>10000)clear();
            if(chunk.index()==0){
                if(bytes!=null)throw new IllegalArgumentException("Overlapping message");
                message=chunk.message();total=chunk.total();index=0;started=now;bytes=new ByteArrayOutputStream();
            }
            if(bytes==null||message!=chunk.message()||index!=chunk.index()||total!=chunk.total()){
                clear();throw new IllegalArgumentException("Stale or unordered chunk");
            }
            if(bytes.size()+chunk.data().length>MAX){clear();throw new IllegalArgumentException("Unsupported size");}
            bytes.writeBytes(chunk.data());index++;
            if(index<total)return null;
            byte[] completed=bytes.toByteArray();clear();return decode(completed);
        }
        public void clear(){bytes=null;index=0;message=-1;}
    }
}

