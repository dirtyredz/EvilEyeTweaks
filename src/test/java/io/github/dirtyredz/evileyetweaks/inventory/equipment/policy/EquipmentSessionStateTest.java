package io.github.dirtyredz.evileyetweaks.inventory.equipment.policy;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Session validity under Curios notifications. The pouch case: taking an item out that does not change the layout
 * (or a reset notification with an identical layout) must keep the panel open; a real slot-count change must not.
 */
class EquipmentSessionStateTest {
    @Test
    void resetWithUnchangedLayoutKeepsTheSession() {
        EquipmentSessionState state = new EquipmentSessionState();
        state.resetNotified(true);
        assertTrue(state.check(true));
        assertFalse(state.stale());
    }

    @Test
    void equipAndUnequipWithUnchangedLayoutStayValid() {
        EquipmentSessionState state = new EquipmentSessionState();
        for (int i = 0; i < 4; i++) {
            state.resetNotified(true);
            assertTrue(state.check(true));
        }
    }

    @Test
    void realSlotCountChangeInvalidatesAndStaysInvalid() {
        EquipmentSessionState state = new EquipmentSessionState();
        state.resetNotified(false);
        assertTrue(state.stale());
        assertFalse(state.check(true), "a stale session never revives, even if the layout flips back");
    }

    @Test
    void checkDetectsAChangeWithoutAnyResetNotification() {
        EquipmentSessionState state = new EquipmentSessionState();
        assertFalse(state.check(false));
        assertTrue(state.stale());
    }

    @Test
    void onlyAServerRefusalOfAStaleSessionMarksItReplaceable() {
        EquipmentSessionState fresh = new EquipmentSessionState();
        fresh.refusedStale();
        assertFalse(fresh.closedByServerAsStale(), "a valid session closed by the player is never replaced");

        EquipmentSessionState stale = new EquipmentSessionState();
        stale.invalidate();
        assertFalse(stale.closedByServerAsStale(), "stale but still open: the player may yet close it");
        stale.refusedStale();
        assertTrue(stale.closedByServerAsStale());
    }
}
