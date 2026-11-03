package io.github.dirtyredz.evileyetweaks.inventory.actions;
import io.github.dirtyredz.evileyetweaks.integration.ironchests.IronChestsBacking;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class StorageTopologyTest {
    final Object backing=new Object(),player=new Object();
    List<StorageTopology.Entry> slots(int n){
        var result=new ArrayList<StorageTopology.Entry>();
        for(int i=0;i<n;i++)result.add(new StorageTopology.Entry(backing,i,true,true));
        for(int i=9;i<36;i++)result.add(new StorageTopology.Entry(player,i,true,true));
        for(int i=0;i<9;i++)result.add(new StorageTopology.Entry(player,i,true,true));return result;
    }
    boolean accepts(int n,List<StorageTopology.Entry> slots){return StorageTopology.accepts(n,backing,n,player,slots);}
    @Test void allTiersAndUnrelatedPhysicalStorageUseOneTopology(){
        for(int n:new int[]{27,45,54,81,108,StorageTopology.MAX_STORAGE_INDICES})assertTrue(accepts(n,slots(n)));
        int over=StorageTopology.MAX_STORAGE_INDICES+1;assertFalse(accepts(over,slots(over)));
    }
    @Test void malformedOrSpecializedSlotsFailClosed(){
        for(var invalid:List.of(new StorageTopology.Entry(backing,0,false,true),new StorageTopology.Entry(backing,0,true,false),
            new StorageTopology.Entry(backing,1,true,true),new StorageTopology.Entry(new Object(),0,true,true))){
            var s=slots(108);s.set(0,invalid);assertFalse(accepts(108,s));
        }
        var s=slots(108);s.set(108,new StorageTopology.Entry(player,0,true,true));assertFalse(accepts(108,s));
        s=slots(108);s.remove(3);assertFalse(accepts(108,s));
        assertFalse(StorageTopology.accepts(108,backing,109,player,slots(108)));
        assertTrue(MenuDenyPolicy.denied("ironchest:diamond_chest",List.of("ironchest:*")));
    }
    @Test void onlyInspectedRegularAndTrappedBackingsAreRecognized(){
        for(String tier:List.of("Copper","Iron","Gold","Diamond","Crystal","Obsidian")){
            assertTrue(IronChestsBacking.recognized(true,"com.progwml6.ironchest.common.block.regular.entity."+tier+"ChestBlockEntity"));
            assertTrue(IronChestsBacking.recognized(true,"com.progwml6.ironchest.common.block.trapped.entity.Trapped"+tier+"ChestBlockEntity"));
        }
        assertFalse(IronChestsBacking.recognized(true,"com.progwml6.ironchest.common.block.regular.entity.DirtChestBlockEntity"));
        assertFalse(IronChestsBacking.recognized(true,"com.progwml6.ironchest.common.block.trapped.entity.TrappedDirtChestBlockEntity"));
        assertFalse(IronChestsBacking.recognized(false,"com.progwml6.ironchest.common.block.regular.entity.IronChestBlockEntity"));
        assertFalse(IronChestsBacking.recognized(true,"tfar.dankstorage.inventory.DankInventory"));
    }
}
