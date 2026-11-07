package io.github.dirtyredz.evileyetweaks.inventory.equipment;

import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentMenuData;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentSessionState;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentSlotLayout;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentTransferPolicy;
import com.mojang.datafixers.util.Pair;
import io.github.dirtyredz.evileyetweaks.inventory.cosmeticarmor.CosmeticArmorInventory;
import io.github.dirtyredz.evileyetweaks.inventory.cosmeticarmor.CosmeticArmorSlot;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentSlotLayout.CurioSlotId;
import io.github.dirtyredz.evileyetweaks.inventory.equipment.policy.EquipmentSlotLayout.Region;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * The combined equipment menu: vanilla crafting, armour, inventory, hotbar and offhand, the owned cosmetic armour,
 * and (in the Curios variant) both curio layers, all live at once under one cursor. Every click is the ordinary
 * server-authoritative container click. Index contract: {@link EquipmentSlotLayout}.
 *
 * <p>Without Curios the curio identities in the opening data become inert placeholder slots, so menu indices still
 * match the server's and a stray update never addresses a missing slot.
 */
public class EquipmentMenu extends AbstractContainerMenu implements io.github.dirtyredz.evileyetweaks.inventory.actions.StorageAccessProvider {
    private static final EquipmentSlot[] ARMOR_HEAD_TO_FEET = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    protected final Player player;
    private final EquipmentMenuData data;
    private final EquipmentCrafting crafting;
    private final Container cosmetic;
    private final EquipmentSessionState session = new EquipmentSessionState();

    /**
     * @param cosmetic         the cosmetic armour container: the player's {@link CosmeticArmorInventory} on the
     *                         server, a display copy on the client
     * @param cosmeticWritable false when the stored cosmetic document is unreadable
     */
    public EquipmentMenu(int containerId, Inventory inventory, EquipmentMenuData data, Container cosmetic, boolean cosmeticWritable) {
        super(EquipmentMenus.TYPE.get(), containerId);
        this.player = inventory.player;
        this.data = data;
        this.crafting = new EquipmentCrafting(this);
        this.cosmetic = cosmetic;

        addSlot(new ResultSlot(player, crafting.grid, crafting.result, 0, 0, 0));
        for (int i = 0; i < 4; i++) {
            addSlot(new Slot(crafting.grid, i, 0, 0));
        }
        for (int k = 0; k < 4; k++) {
            addSlot(new EquipmentArmorSlot(inventory, player, ARMOR_HEAD_TO_FEET[k], EquipmentSlotLayout.armorInventorySlot(k)));
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + (row + 1) * 9, 0, 0));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 0, 0));
        }
        addSlot(new Slot(inventory, Inventory.SLOT_OFFHAND, 0, 0) {
            @Override
            public void setByPlayer(ItemStack stack, ItemStack previous) {
                player.onEquipItem(EquipmentSlot.OFFHAND, previous, stack);
                super.setByPlayer(stack, previous);
            }

            @Override
            public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
                return Pair.of(InventoryMenu.BLOCK_ATLAS, InventoryMenu.EMPTY_ARMOR_SLOT_SHIELD);
            }
        });
        for (int k = 0; k < 4; k++) {
            addSlot(new CosmeticArmorSlot(cosmetic, EquipmentSlotLayout.cosmeticStorage(EquipmentSlotLayout.COSMETIC_START + k),
                    player, cosmeticWritable));
        }
        addCurioSlots();
    }

    /** Adds the curio slots in opening order; the Curios variant builds real slots, the base inert placeholders. */
    protected void addCurioSlots() {
        for (int i = 0; i < data.curios().size(); i++) {
            addSlot(new Slot(new SimpleContainer(1), 0, 0, 0) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }

                @Override
                public boolean mayPickup(Player player) {
                    return false;
                }
            });
        }
    }

    public EquipmentMenuData data() {
        return data;
    }

    public int session() {
        return data.session();
    }

    public List<CurioSlotId> curios() {
        return data.curios();
    }

    /** True while the server-side slot topology still matches the opening; the Curios variant checks its handlers. */
    protected boolean topologyCurrent() {
        return true;
    }

    /**
     * The action rail and the sort key on the equipment panel sort the 27 main slots (no storage, so no transfer).
     * Only while this session is still valid for its own player.
     */
    @Override
    public io.github.dirtyredz.evileyetweaks.inventory.actions.StorageAccess storageAccess(net.minecraft.server.level.ServerPlayer player) {
        return player == this.player && stillValid(player)
                ? io.github.dirtyredz.evileyetweaks.inventory.actions.PlainStorageMenu.mainOnly(this, player) : null;
    }

    /** Marks this session stale; the server closes it through the normal {@code stillValid} path on its next tick. */
    public void invalidate() {
        session.invalidate();
    }

    /**
     * An upstream "slots reset" notification (Curios): invalidates only when the topology really differs from the
     * opening. Resets that leave the layout unchanged keep the session valid.
     */
    protected void slotsReset() {
        session.resetNotified(!serverSide() || topologyCurrent());
    }

    public boolean invalidated() {
        return session.stale();
    }

    private boolean serverSide() {
        return !player.level().isClientSide;
    }

    private boolean current() {
        return session.check(!serverSide() || topologyCurrent());
    }

    @Override
    public boolean stillValid(Player player) {
        if (player != this.player || !player.isAlive()) {
            return false;
        }
        if (current()) {
            return true;
        }
        session.refusedStale();
        return false;
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (serverSide() && !current()) {
            return;
        }
        if (slotId >= 0 && slotId < slots.size() && handleCreativeClone(slots.get(slotId), clickType, player)) {
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    /** The Curios variant answers creative middle-clicks on curio slots through the slot extension's clone stack. */
    protected boolean handleCreativeClone(Slot slot, ClickType clickType, Player player) {
        return false;
    }

    @Override
    public void broadcastChanges() {
        if (serverSide() && !current()) {
            return;
        }
        super.broadcastChanges();
    }

    @Override
    public void slotsChanged(Container container) {
        if (container == crafting.grid) {
            crafting.update(this, player);
        }
    }

    @Override
    public void removed(Player player) {
        boolean replace = serverSide() && session.closedByServerAsStale() && player instanceof ServerPlayer && player.isAlive();
        ItemStack carried = ItemStack.EMPTY;
        if (replace) {
            // The cursor stack moves to the replacement panel instead of dropping into the inventory.
            carried = getCarried();
            setCarried(ItemStack.EMPTY);
        }
        super.removed(player);
        crafting.result.clearContent();
        if (serverSide()) {
            clearContainer(player, crafting.grid);
            if (replace) {
                EquipmentMenus.reopenAfterLayoutChange((ServerPlayer) player, carried);
            } else if (session.stale()) {
                player.displayClientMessage(Component.translatable("evileye_tweaks.equipment.changed"), false);
            }
        }
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        int index = slot.index;
        boolean inventory = index >= EquipmentSlotLayout.CRAFT_START && index < EquipmentSlotLayout.CRAFT_END
                || index >= EquipmentSlotLayout.INVENTORY_START && index <= EquipmentSlotLayout.OFFHAND;
        return inventory && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack moving = slot.getItem();
        ItemStack original = moving.copy();
        Region region = EquipmentSlotLayout.regionOf(index, data.curios());
        boolean moved = false;
        for (EquipmentTransferPolicy.Range range : EquipmentTransferPolicy.destinations(region, fit(region, moving, player))) {
            if (moveItemStackTo(moving, range.start(), range.end(), range.reverse())) {
                moved = true;
            }
            if (moving.isEmpty()) {
                break;
            }
        }
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (region == Region.RESULT) {
            slot.onQuickCraft(moving, original);
        }
        if (moving.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY, original);
        } else {
            slot.setChanged();
        }
        if (moving.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, moving);
        if (region == Region.RESULT) {
            player.drop(moving, false);
        }
        return original;
    }

    private EquipmentTransferPolicy.Fit fit(Region region, ItemStack stack, Player player) {
        if (region != Region.INVENTORY && region != Region.HOTBAR) {
            return EquipmentTransferPolicy.Fit.NONE;
        }
        EquipmentSlot target = player.getEquipmentSlotForItem(stack);
        int armor = -1;
        if (target.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
            int candidate = EquipmentSlotLayout.ARMOR_START + (3 - target.getIndex());
            if (!slots.get(candidate).hasItem() && slots.get(candidate).mayPlace(stack)) {
                armor = candidate;
            }
        }
        boolean offhand = target == EquipmentSlot.OFFHAND && !slots.get(EquipmentSlotLayout.OFFHAND).hasItem();
        List<Integer> curios = new ArrayList<>();
        for (int i = 0; i < data.curios().size(); i++) {
            Slot curio = slots.get(EquipmentSlotLayout.CURIO_START + i);
            if (!data.curios().get(i).cosmetic() && !curio.hasItem() && curio.mayPlace(stack)) {
                curios.add(curio.index);
            }
        }
        return new EquipmentTransferPolicy.Fit(armor, offhand, curios);
    }

    /** Applies a validated visibility request: armour skin flags here, curio render flags in the Curios variant. */
    void applyVisibility(EquipmentVisibilityPayload request) {
        if (cosmetic instanceof CosmeticArmorInventory inventory) {
            inventory.setSkinMask(request.skinMask());
        }
        for (EquipmentVisibilityPayload.Entry entry : request.entries()) {
            setCurioRender(entry.identifier(), entry.index(), entry.render());
        }
    }

    /** Sets one functional curio slot's render flag if it is part of this menu and may be toggled. */
    protected void setCurioRender(String identifier, int index, boolean render) {
    }

    /**
     * The presentation description handed to the client mod: protocol, session, and each curio slot's menu index,
     * identity and display facts ({@code Toggle}, {@code Render}, {@code Active}, {@code Icon}, {@code Name},
     * {@code Placeholder}).
     */
    public CompoundTag describe() {
        CompoundTag root = new CompoundTag();
        root.putInt("Protocol", EquipmentMenuData.PROTOCOL);
        root.putInt("Session", data.session());
        root.putInt("Container", containerId);
        ListTag curios = new ListTag();
        for (int i = 0; i < data.curios().size(); i++) {
            CurioSlotId id = data.curios().get(i);
            CompoundTag entry = new CompoundTag();
            entry.putInt("Menu", EquipmentSlotLayout.CURIO_START + i);
            entry.putString("Id", id.identifier());
            entry.putInt("Index", id.index());
            entry.putBoolean("Cosmetic", id.cosmetic());
            describeCurio(slots.get(EquipmentSlotLayout.CURIO_START + i), entry);
            curios.add(entry);
        }
        root.put("Curios", curios);
        return root;
    }

    /** Display facts for one curio slot; placeholders say so. */
    protected void describeCurio(Slot slot, CompoundTag entry) {
        entry.putBoolean("Placeholder", true);
        entry.putString("Name", "curios.identifier." + entry.getString("Id"));
    }
}
