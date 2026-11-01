package io.github.dirtyredz.evileyetweaks.doors;

/** The three supported block families and the neighbourhood each one searches. */
public enum DoorCategory {
    /** {@code DoorBlock}: the eight horizontal neighbours at the lower half's height. */
    DOOR(0),
    /** {@code TrapDoorBlock}: the 26 surrounding positions. */
    TRAPDOOR(1),
    /** {@code FenceGateBlock}: the 26 surrounding positions. */
    FENCE_GATE(1);

    private final int verticalReach;

    DoorCategory(int verticalReach) {
        this.verticalReach = verticalReach;
    }

    /** How many blocks above and below a member the neighbourhood extends. */
    public int verticalReach() {
        return verticalReach;
    }
}
