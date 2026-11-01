package io.github.dirtyredz.evileyetweaks.doors;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * Immutable description of the block a sync starts from.
 *
 * @param category the block's family
 * @param matchKey the block's display name; peers must have an equal name (the Double Doors matching rule)
 * @param pos      the normalized position (a door's lower half)
 * @param facing   a fence gate's facing, used to align peer gates; {@code null} for other families
 * @param open     its current {@code OPEN} value
 */
public record DoorDescriptor(DoorCategory category, Component matchKey, BlockPos pos, @Nullable Direction facing,
                             boolean open) {
}
