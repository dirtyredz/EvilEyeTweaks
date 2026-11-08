package io.github.dirtyredz.evileyetweaks.integration.dank;

import io.github.dirtyredz.evileyetweaks.EvilEyeTweaks;
import io.github.dirtyredz.evileyetweaks.integration.dank.remote.DankContentsPayload;
import io.github.dirtyredz.evileyetweaks.integration.dank.remote.RemoteDankContents;
import io.github.dirtyredz.evileyetweaks.integration.dank.remote.RemoteDankHandler;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.List;
import java.util.Map;

import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.EMPTY;
import static io.github.dirtyredz.evileyetweaks.GameTestFixtures.check;

/**
 * The client-side Dank view without Dank Storage loaded: a payload through the wire codec fills the store and the
 * read-only handler reports exactly what the server sent, the way Building Gadgets 2's count scan reads it.
 */
@GameTestHolder(EvilEyeTweaks.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RemoteDankViewGameTests {
    private RemoteDankViewGameTests() {
    }

    @GameTest(template = EMPTY)
    public static void payloadThroughCodecFeedsAReadOnlyHandler(GameTestHelper helper) {
        DankContentsPayload sent = new DankContentsPayload(List.of(
                new DankContentsPayload.Dank(7, List.of(new ItemStack(Items.COBBLESTONE, 4096), new ItemStack(Items.DIRT, 12)))));
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
        DankContentsPayload.STREAM_CODEC.encode(buf, sent);
        DankContentsPayload received = DankContentsPayload.STREAM_CODEC.decode(buf);

        RemoteDankContents.replace(Map.of(7, received.danks().get(0).stacks()));
        try {
            check(RemoteDankContents.get(8) == null, "an unreported Dank must be left to Dank's own handler");
            IItemHandler handler = new RemoteDankHandler(RemoteDankContents.get(7));
            int cobble = 0;
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack stack = handler.getStackInSlot(slot);
                if (stack.is(Items.COBBLESTONE)) {
                    cobble += stack.getCount();
                }
            }
            check(cobble == 4096, "the synced cobblestone count must survive the codec, got " + cobble);
            check(handler.extractItem(0, 64, false).isEmpty(), "the view must never hand out items");
            ItemStack offered = new ItemStack(Items.STONE, 5);
            check(handler.insertItem(0, offered, false) == offered, "the view must refuse every insert");
            RemoteDankContents.replace(Map.of());
            check(RemoteDankContents.get(7) == null, "a Dank no longer reported must disappear");
        } finally {
            RemoteDankContents.clear();
        }
        helper.succeed();
    }
}
