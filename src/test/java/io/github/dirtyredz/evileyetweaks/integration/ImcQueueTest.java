package io.github.dirtyredz.evileyetweaks.integration;
import net.neoforged.fml.InterModComms;
import net.neoforged.neoforge.common.ModConfigSpec;
import io.github.dirtyredz.evileyetweaks.integration.client.*;
import io.github.dirtyredz.evileyetweaks.integration.settings.SettingsClientBridge;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ImcQueueTest {
    @Test @SuppressWarnings("unchecked") void consumingQueueDispatchesAllContractsExactlyOnce() throws Exception {
        var field=InterModComms.class.getDeclaredField("containerQueues");field.setAccessible(true);
        var queues=(Map<String,ConcurrentLinkedQueue<InterModComms.IMCMessage>>)field.get(null);
        var queue=new ConcurrentLinkedQueue<InterModComms.IMCMessage>();queues.put("evileye_tweaks",queue);
        var spec=new ModConfigSpec.Builder();spec.define("enabled",true);
        var provider=Map.of("spec",spec.build(),"validate",(Function<Map<String,Object>,String>)v->"",
            "activation",(Function<String,String>)v->"Live","effective",(Supplier<Map<String,Object>>)Map::of,"reconcile",(Runnable)()->{});
        Map<String,Object> values=new LinkedHashMap<>();
        values.put("settings_provider_v1",provider);
        values.put("equipment_screen_v1",(Function<Object,Object>)v->null);
        values.put("settings_sink_v1",(Consumer<Object>)v->{});
        values.put("pickup_receipts",(Consumer<Object>)v->{});
        values.put("food_snapshots",(BiConsumer<Object,Object>)(a,b)->{});
        values.put("cosmetic_armor_display_v1",(BiConsumer<Object,Object>)(a,b)->{});
        values.put("recipe_fill_status_v1",(Consumer<Object>)v->{});
        var supplied=new AtomicInteger();
        queue.add(new InterModComms.IMCMessage("unknown","evileye_tweaks","settings_sink_v1",()->{fail("unknown sender evaluated");return null;}));
        queue.add(new InterModComms.IMCMessage("evileye_client","evileye_tweaks","settings_provider_v1",()->{fail("client cannot supply server provider");return null;}));
        queue.add(new InterModComms.IMCMessage("evileye_essentials","evileye_tweaks","equipment_screen_v1",()->{fail("provider cannot supply client factory");return null;}));
        queue.add(new InterModComms.IMCMessage("evileye_essentials","evileye_tweaks","settings_provider_v1",()->42));
        queue.add(new InterModComms.IMCMessage("evileye_client","evileye_tweaks","settings_sink_v1",()->42));
        queue.add(new InterModComms.IMCMessage("evileye_client","evileye_tweaks","equipment_screen_v1",()->42));
        values.forEach((method,value)->queue.add(new InterModComms.IMCMessage(method.equals("settings_provider_v1")?"evileye_essentials":"evileye_client","evileye_tweaks",method,()->{supplied.incrementAndGet();return value;})));
        InterModMessages.process(true);assertTrue(queue.isEmpty());assertEquals(values.size(),supplied.get());
        assertSame(values.get("equipment_screen_v1"),read(EquipmentClientBridge.class,"screenFactory"));
        assertSame(values.get("settings_sink_v1"),read(SettingsClientBridge.class,"sink"));
        assertSame(values.get("pickup_receipts"),read(ClientSinks.class,"pickupSink"));
        assertSame(values.get("food_snapshots"),read(ClientSinks.class,"foodSink"));
        assertSame(values.get("cosmetic_armor_display_v1"),read(ClientSinks.class,"cosmeticSink"));
        assertSame(values.get("recipe_fill_status_v1"),read(ClientSinks.class,"recipeFillStatusSink"));
        var registry=(io.github.dirtyredz.evileyetweaks.settings.catalog.OwnedConfigRegistry)read(io.github.dirtyredz.evileyetweaks.settings.SettingsRegistration.class,"REGISTRY");
        assertNotNull(registry.get("evileye_essentials"));
        assertEquals(1,registry.providers().size());
        InterModMessages.process(true);assertEquals(values.size(),supplied.get());queues.remove("evileye_tweaks");
        for(boolean factory:new boolean[]{false,true})for(boolean player:new boolean[]{false,true})for(boolean channel:new boolean[]{false,true})
            assertEquals(factory&&player&&channel,EquipmentOpenPolicy.allowed(factory?read(EquipmentClientBridge.class,"screenFactory"):null,player,channel));
    }
    @Test void exactlyOneLifecycleConsumerIsRegistered() throws Exception {
        try(var paths=java.nio.file.Files.walk(java.nio.file.Path.of("src/main/java"))){
            String source=paths.filter(p->p.toString().endsWith(".java")).map(p->{try{return java.nio.file.Files.readString(p);}catch(Exception e){throw new RuntimeException(e);}}).collect(java.util.stream.Collectors.joining());
            assertEquals(1,source.split(java.util.regex.Pattern.quote("addListener(InterModProcessEvent.class"),-1).length-1);
            assertFalse(source.contains("getIMCStream()"));
        }
    }
    static Object read(Class<?> type,String name)throws Exception{var f=type.getDeclaredField(name);f.setAccessible(true);return f.get(null);}
}
