package io.github.dirtyredz.evileyetweaks.pickup;

/**
 * Pure decision: how much of an item entity's stack other mods absorbed while the pick-up event ran.
 * Whatever still reaches the player inventory is reported by the vanilla take packet (NeoForge reports
 * the real amount), so a receipt covers only the absorbed part and nothing is counted twice.
 */
public final class PickupReceiptPolicy {
    private PickupReceiptPolicy() {
    }

    /**
     * @param before  stack count when the event started
     * @param after   stack count after every other listener ran
     * @param removed whether a listener discarded the item entity
     * @return items to report as received outside the player inventory, never negative
     */
    public static int absorbed(int before, int after, boolean removed) {
        if (before <= 0) {
            return 0;
        }
        if (removed) {
            // A discarded entity was taken whole by the listener that removed it.
            return before;
        }
        return Math.max(0, before - Math.max(0, after));
    }
}
