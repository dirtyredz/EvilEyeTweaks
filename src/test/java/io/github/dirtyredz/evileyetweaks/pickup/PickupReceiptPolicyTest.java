package io.github.dirtyredz.evileyetweaks.pickup;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Receipts cover only what another listener took; the vanilla take packet reports the rest. */
class PickupReceiptPolicyTest {
    @Test
    void untouchedStackProducesNoReceipt() {
        assertEquals(0, PickupReceiptPolicy.absorbed(16, 16, false));
    }

    @Test
    void partialAbsorptionReportsTheDifference() {
        assertEquals(10, PickupReceiptPolicy.absorbed(16, 6, false));
    }

    @Test
    void fullyAbsorbedStackReportsEverything() {
        assertEquals(16, PickupReceiptPolicy.absorbed(16, 0, false));
    }

    @Test
    void removedEntityReportsTheWholeStackEvenIfItsCountWasLeftAlone() {
        assertEquals(16, PickupReceiptPolicy.absorbed(16, 16, true));
    }

    @Test
    void growingStackOrEmptyStartNeverGoesNegative() {
        assertEquals(0, PickupReceiptPolicy.absorbed(4, 9, false));
        assertEquals(0, PickupReceiptPolicy.absorbed(0, 0, true));
        assertEquals(4, PickupReceiptPolicy.absorbed(4, -3, false));
    }
}
