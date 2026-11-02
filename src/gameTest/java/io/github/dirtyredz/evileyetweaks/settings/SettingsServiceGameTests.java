package io.github.dirtyredz.evileyetweaks.settings;
import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.config.TweaksConfig;
import io.github.dirtyredz.evileyetweaks.settings.catalog.*;
import io.github.dirtyredz.evileyetweaks.settings.server.*;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import java.util.*;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.*;
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SettingsServiceGameTests {
    @GameTest(template=EMPTY,batch="settings_service")
    public static void validatedRequestSavesAndPublishesSnapshot(GameTestHelper helper){
        var adapter=new SpecSettingsAdapter("evileye_tweaks",TweaksConfig.SPEC,v->"",p->"Live",Map::of);
        var registry=new OwnedConfigRegistry();check(registry.register("evileye_tweaks",adapter),"owned registration");
        var b=new net.neoforged.neoforge.common.ModConfigSpec.Builder();b.define("enabled",true);
        var contribution=new SpecSettingsAdapter("evileye_essentials",b.build(),v->"",p->"Live",Map::of);
        check(registry.register("evileye_essentials",contribution),"contributed provider");
        check(!registry.register("intruder",contribution),"sender allowlist");
        var service=new SettingsService(registry);
        var server=helper.getLevel().getServer();
        var profile=new com.mojang.authlib.GameProfile(UUID.randomUUID(),"eet_settings");
        var player=new net.minecraft.server.level.ServerPlayer(server,helper.getLevel(),profile,net.minecraft.server.level.ClientInformation.createDefault());
        double original=TweaksConfig.movement().slowFallingMinDrop();
        long revision=adapter.revision();
        var request=new LinkedHashMap<String,Object>(Map.of("kind","edit","request",1L,"session",service.session(),
            "provider",adapter.id,"fingerprint",adapter.fingerprint(),"revision",revision,"patch",Map.of("movement.slowFallingMinDrop",7d)));
        try{
            check("permission".equals(service.handle(player,request).get("status")),"unauthorized must fail");
            check(TweaksConfig.movement().slowFallingMinDrop()==original,"unauthorized changed snapshot");
            request.put("request",2L);
            // GameTestServer's default operator permission level is zero; explicitly grant level 2.
            server.getPlayerList().getOps().add(new net.minecraft.server.players.ServerOpListEntry(profile,2,false));
            var applied=service.handle(player,request);
            check("success".equals(applied.get("status")),"save acknowledgement: "+applied.get("status")+" / "+applied.get("message"));
            check(TweaksConfig.movement().slowFallingMinDrop()==7d,"reload did not publish snapshot");
            server.getPlayerList().deop(profile);request.put("request",3L);
            check("permission".equals(service.handle(player,request).get("status")),"revoked permission accepted");
        }finally{server.getPlayerList().deop(profile);check(adapter.commit(Map.of("movement.slowFallingMinDrop",original)).isEmpty(),"restore failed");}
        helper.succeed();
    }
}
