package io.github.dirtyredz.evileyetweaks.inventory.cosmeticarmor;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.integration.ClientSinks;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;
import java.util.UUID;

/**
 * Server to client: what one player's cosmetic armour looks like (four stacks in storage order feet..head and the
 * skin mask), or that the player left ({@code removed}). Display only; the client never writes it anywhere.
 */
public record CosmeticArmorSnapshotPayload(UUID player, List<ItemStack> stacks, int skinMask, boolean removed)
        implements CustomPacketPayload {
    public static final Type<CosmeticArmorSnapshotPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(EvilEyeTweaks.MOD_ID, "cosmetic_armor"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CosmeticArmorSnapshotPayload> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, CosmeticArmorSnapshotPayload::player,
            ItemStack.OPTIONAL_LIST_STREAM_CODEC, CosmeticArmorSnapshotPayload::stacks,
            ByteBufCodecs.VAR_INT, CosmeticArmorSnapshotPayload::skinMask,
            ByteBufCodecs.BOOL, CosmeticArmorSnapshotPayload::removed,
            CosmeticArmorSnapshotPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /**
     * The sink document: {@code {Removed, SkinMask, Items: [{Slot, ...stack}]}} with storage slots 0..3
     * (feet, legs, chest, head).
     */
    public CompoundTag toTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Removed", removed);
        tag.putInt("SkinMask", skinMask & 0xF);
        ListTag items = new ListTag();
        for (int slot = 0; slot < Math.min(stacks.size(), CosmeticArmorData.SLOTS); slot++) {
            ItemStack stack = stacks.get(slot);
            if (!stack.isEmpty()) {
                CompoundTag entry = (CompoundTag) stack.save(registries);
                entry.putInt("Slot", slot);
                items.add(entry);
            }
        }
        tag.put("Items", items);
        return tag;
    }

    /** Client side: hand the snapshot to the client mod that registered a cosmetic display sink. */
    public static void handle(CosmeticArmorSnapshotPayload payload, IPayloadContext context) {
        if (payload.stacks().size() != CosmeticArmorData.SLOTS || payload.skinMask() < 0 || payload.skinMask() > 0xF) {
            return;
        }
        context.enqueueWork(() -> ClientSinks.deliverCosmeticArmor(payload.player(),
                payload.toTag(context.player().registryAccess())));
    }
}
