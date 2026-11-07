package io.github.dirtyredz.evileyetweaks.inventory.recipefill;

import io.github.dirtyredz.evileyetweaks.GameTestFixtures;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.session.RecipeFillSessions;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.source.CarriedIngredientSource;
import io.github.dirtyredz.evileyetweaks.inventory.recipefill.source.CarriedIngredientSources;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Consumer;

/** Shared recipe fill GameTest setup: a real crafting table, a test carried source and exact item multisets. */
final class RecipeFillFixtures {
    static final ResourceLocation CRAFTING_TABLE = ResourceLocation.withDefaultNamespace("crafting_table");
    static final ResourceLocation STICK = ResourceLocation.withDefaultNamespace("stick");
    static final ResourceLocation CHEST = ResourceLocation.withDefaultNamespace("chest");
    static final ResourceLocation FLINT_AND_STEEL = ResourceLocation.withDefaultNamespace("flint_and_steel");
    static final ResourceLocation ARMOR_DYE = ResourceLocation.withDefaultNamespace("armor_dye");

    private RecipeFillFixtures() {
    }

    /** A fake player at a real crafting table (block placed, level access bound), its menu open. */
    static CraftingMenu table(GameTestHelper helper, ServerPlayer player, int containerId) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, Blocks.CRAFTING_TABLE);
        CraftingMenu menu = new CraftingMenu(containerId, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(pos)));
        player.containerMenu = menu;
        return menu;
    }

    static ServerPlayer player(GameTestHelper helper, String name) {
        return GameTestFixtures.player(helper, "fill_" + name);
    }

    static RecipeFillOutcome fill(ServerPlayer player, ResourceLocation recipe, int amount) {
        long token = RecipeFillSessions.publish(player, true);
        return RecipeFillService.execute(player, player.containerMenu.containerId, token, recipe, amount);
    }

    /**
     * Every real stack in the open menu (result slots excluded: they are derived, never items), the carried stack and the
     * given extra containers, by item and component patch.
     */
    static Map<String, Integer> multiset(ServerPlayer player, SimpleContainer... extra) {
        Map<String, Integer> counts = new TreeMap<>();
        for (Slot slot : player.containerMenu.slots) if (!(slot instanceof ResultSlot)) add(counts, slot.getItem());
        add(counts, player.containerMenu.getCarried());
        for (SimpleContainer container : extra) {
            for (int i = 0; i < container.getContainerSize(); i++) add(counts, container.getItem(i));
        }
        return counts;
    }

    private static void add(Map<String, Integer> counts, ItemStack stack) {
        if (!stack.isEmpty()) counts.merge(stack.getItem() + stack.getComponentsPatch().toString(), stack.getCount(), Integer::sum);
    }

    static List<ItemStack> copy(SimpleContainer container) {
        List<ItemStack> copies = new ArrayList<>();
        for (int i = 0; i < container.getContainerSize(); i++) copies.add(container.getItem(i).copy());
        return copies;
    }

    /**
     * A carried source over a plain container, answering only for one player (GameTests run side by side). Hooks let a
     * test break the commit boundary: {@code unchanged} can be forced false, and {@code onWithdraw} runs inside the
     * write.
     */
    static final class TestSource implements CarriedIngredientSource {
        final SimpleContainer container;
        final int carrierSlot;
        boolean forceChanged;
        Consumer<TestSource> onWithdraw = source -> { };
        private List<ItemStack> contents = List.of();

        TestSource(SimpleContainer container, int carrierSlot) {
            this.container = container;
            this.carrierSlot = carrierSlot;
        }

        /** Registers this source for {@code player} under a unique id; the returned id unregisters it. */
        String install(ServerPlayer player, int priority) {
            UUID owner = player.getUUID();
            String id = "test_" + owner + "_" + priority;
            CarriedIngredientSources.register(id, priority, bound -> bound.getUUID().equals(owner) ? snapshot() : null);
            return id;
        }

        private TestSource snapshot() {
            contents = copy(container);
            return this;
        }

        @Override
        public List<ItemStack> contents() {
            return contents.stream().map(ItemStack::copy).toList();
        }

        @Override
        public boolean withdrawable(int index) {
            return true;
        }

        @Override
        public Object backing() {
            return container;
        }

        @Override
        public int carrierInventorySlot() {
            return carrierSlot;
        }

        @Override
        public boolean unchanged(ServerPlayer player) {
            if (forceChanged) return false;
            for (int i = 0; i < contents.size(); i++) if (!ItemStack.matches(contents.get(i), container.getItem(i))) return false;
            return true;
        }

        @Override
        public void withdraw(Map<Integer, ItemStack> remaining) {
            remaining.forEach((index, stack) -> container.setItem(index, stack.copy()));
            onWithdraw.accept(this);
        }
    }
}
