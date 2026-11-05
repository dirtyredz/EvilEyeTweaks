package io.github.dirtyredz.evileyetweaks.inventory.actions;
import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.GameTestFixtures;
import io.github.dirtyredz.evileyetweaks.inventory.transfer.MenuTransfers;
import io.github.dirtyredz.evileyetweaks.inventory.sorting.MenuSorting;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import java.util.*;
import java.util.stream.IntStream;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.*;
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PlainStorageGameTests {
    /** Same physical layout as ordinary Iron Chests, without an optional runtime dependency. */
    private static class PlainMenu extends AbstractContainerMenu {
        PlainMenu(int id,Inventory inventory,SimpleContainer store,boolean custom){
            super(MenuType.GENERIC_9x6,id);
            for(int i=0;i<store.getContainerSize();i++)addSlot(custom&&i==0 ? new Slot(store,i,0,0){} : new Slot(store,i,0,0));
            for(int i=9;i<36;i++)addSlot(new Slot(inventory,i,0,0));
            for(int i=0;i<9;i++)addSlot(new Slot(inventory,i,0,0));
        }
        @Override public ItemStack quickMoveStack(Player player,int index){return ItemStack.EMPTY;}
        @Override public boolean stillValid(Player player){return true;}
    }
    @GameTest(template=EMPTY)
    public static void allTiersPublishSortTransferAndReopen(GameTestHelper helper){
        for(int n:new int[]{27,45,54,81,108}){
            var player=GameTestFixtures.player(helper,"plain_"+n);var store=new SimpleContainer(n);
            player.containerMenu=new PlainMenu(19,player.getInventory(),store,false);
            store.setItem(0,new ItemStack(Items.STONE,40));store.setItem(n-1,new ItemStack(Items.STONE,30));
            store.setItem(1,new ItemStack(Items.DIAMOND,5));var before=multiset(player.containerMenu);
            long token=SnapshotSessions.describe(player);check(token!=0,"token published for "+n);
            var order=new ArrayList<>(IntStream.range(0,n).boxed().toList());Collections.swap(order,0,1);
            check(MenuSorting.sort(player,19,token,false,order),"sort "+n);
            check(store.getItem(0).is(Items.DIAMOND)&&store.getItem(1).getCount()==64&&store.getItem(2).getCount()==6,"consolidated "+n);
            check(before.equals(multiset(player.containerMenu)),"sort conserves "+n);
            check(!MenuSorting.sort(player,19,token,false,order),"stale sort rejected");
            token=SnapshotSessions.describe(player);check(MenuTransfers.execute(player,19,token,true),"to player "+n);
            check(store.isEmpty()&&before.equals(multiset(player.containerMenu)),"transfer out conserves "+n);
            check(!MenuTransfers.execute(player,19,token,true),"stale transfer rejected");
            token=SnapshotSessions.describe(player);check(MenuTransfers.execute(player,19,token,false),"to storage "+n);
            check(!store.isEmpty()&&player.getInventory().isEmpty(),"transfer in reaches storage "+n);
            check(before.equals(multiset(player.containerMenu)),"transfer in conserves "+n);
            token=SnapshotSessions.describe(player);var menu=player.containerMenu;
            NeoForge.EVENT_BUS.post(new PlayerContainerEvent.Close(player,menu));
            NeoForge.EVENT_BUS.post(new PlayerContainerEvent.Open(player,menu));
            check(!MenuTransfers.execute(player,19,token,true),"reopen invalidates token");
            long reopened=SnapshotSessions.describe(player);
            check(reopened!=0&&reopened!=token,"reopen publishes new token");
            check(MenuTransfers.execute(player,19,reopened,true),"reopened token transfers "+n);
            check(store.isEmpty()&&before.equals(multiset(player.containerMenu)),"reopened transfer conserves "+n);
        }
        helper.succeed();
    }
    @GameTest(template=EMPTY)
    public static void customDirtLikeSlotsDenylistAliasesAndOversizeStayClosed(GameTestHelper helper){
        var p=GameTestFixtures.player(helper,"plain_rejections");
        p.containerMenu=new PlainMenu(20,p.getInventory(),new SimpleContainer(108),true);
        check(PlainStorageMenu.classify(p,List.of())==null,"custom/result/Dirt-like slot rejected");
        p.containerMenu=new PlainMenu(20,p.getInventory(),new SimpleContainer(109),false);
        check(PlainStorageMenu.classify(p,List.of())==null,"maximum plus one rejected");
        var store=new SimpleContainer(108);p.containerMenu=new PlainMenu(20,p.getInventory(),store,false);
        check(PlainStorageMenu.classify(p,List.of("minecraft:*"))==null,"denylist preserved");
        p.containerMenu.slots.set(1,p.containerMenu.slots.get(0));
        check(PlainStorageMenu.classify(p,List.of())==null,"aliased storage rejected");
        helper.succeed();
    }
}
