package io.github.dirtyredz.evileyetweaks.integration.dank;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.GameTestFixtures;
import io.github.dirtyredz.evileyetweaks.inventory.transfer.MenuTransfers;
import io.github.dirtyredz.evileyetweaks.inventory.actions.SnapshotSessions;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import tfar.dankstorage.inventory.DankInventory;
import tfar.dankstorage.menu.DankMenu;
import tfar.dankstorage.utils.DankStats;
import tfar.dankstorage.init.ModItems;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.*;

@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DankInventoryGameTests {
    @GameTest(template=EMPTY)
    public static void everyTierHonorsGhostFiltersAndNativeSlotLimits(GameTestHelper helper) {
        for (int tier=1;tier<=7;tier++) {
            var player=GameTestFixtures.player(helper,"dank_tier_"+tier);
            var inventory=new DankInventory(DankStats.values()[tier],null);
            var bag=new ItemStack(ModItems.DANKS.get("dank_"+tier));
            player.getInventory().setItem(0,bag);
            var menu=switch(tier) {
                case 1 -> DankMenu.t1s(21,player.getInventory(),inventory,bag);
                case 2 -> DankMenu.t2s(21,player.getInventory(),inventory,bag);
                case 3 -> DankMenu.t3s(21,player.getInventory(),inventory,bag);
                case 4 -> DankMenu.t4s(21,player.getInventory(),inventory,bag);
                case 5 -> DankMenu.t5s(21,player.getInventory(),inventory,bag);
                case 6 -> DankMenu.t6s(21,player.getInventory(),inventory,bag);
                default -> DankMenu.t7s(21,player.getInventory(),inventory,bag);
            };
            player.containerMenu=menu;
            for(int i=0;i<inventory.slotCount();i++) inventory.setGhostItem(i,new ItemStack(Items.DIRT));
            inventory.setGhostItem(0,new ItemStack(Items.STONE));
            player.getInventory().setItem(9,new ItemStack(Items.STONE,64));
            player.getInventory().setItem(10,new ItemStack(Items.DIAMOND,4));
            var before=multiset(menu);
            check(MenuTransfers.execute(player,21,SnapshotSessions.describe(player),false),"tier accepted: "+tier);
            check(inventory.getItemDank(0).getCount()==64,"matching ghost accepted");
            check(player.getInventory().getItem(10).getCount()==4,"ghost rejects other item");
            check(before.equals(multiset(menu)),"tier conservation");
            check(MenuTransfers.execute(player,21,SnapshotSessions.describe(player),true),"reverse tier accepted");
            check(inventory.getItemDank(0).isEmpty(),"tier emptied");
        }
        helper.succeed();
    }
    @GameTest(template=EMPTY)
    public static void bulkTransfersPreserveHugeCountsGhostsAndBackingItem(GameTestHelper helper) {
        var player=GameTestFixtures.player(helper,"dank_transfer");
        var inventory=new DankInventory(DankStats.seven,null);
        var bag=new ItemStack(ModItems.DANKS.get("dank_7"));
        player.getInventory().setItem(0,bag);
        var menu=DankMenu.t7s(20,player.getInventory(),inventory,bag);
        player.containerMenu=menu;
        inventory.setItemDank(0,new ItemStack(Items.STONE,10000));
        inventory.setGhostItem(0,new ItemStack(Items.STONE));
        inventory.toggleAutoSort();
        boolean auto=inventory.autoSort();
        var ghost=inventory.getGhostItem(0).copy();
        var before=multiset(menu);
        check(MenuTransfers.execute(player,20,SnapshotSessions.describe(player),true),"Dank to player accepted");
        check(inventory.getItemDank(0).getCount()==10000-27*64,"oversized leftovers conserved");
        check(MenuTransfers.execute(player,20,SnapshotSessions.describe(player),false),"player to Dank accepted");
        check(inventory.getItemDank(0).getCount()==10000,"Dank capacity exceeds vanilla max");
        check(ItemStack.matches(ghost,inventory.getGhostItem(0)),"ghost retained");
        check(auto==inventory.autoSort(),"auto-sort preference retained");
        check(before.equals(multiset(menu)),"full multiset conserved both ways");
        check(player.getInventory().getItem(0)==bag,"backing item fixed");
        long token=SnapshotSessions.describe(player);
        inventory.setGhostItem(0,new ItemStack(Items.DIRT));
        check(!MenuTransfers.execute(player,20,token,true),"changed ghost invalidates snapshot");
        helper.succeed();
    }
}
