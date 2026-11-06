package io.github.dirtyredz.evileyetweaks.inventory.equipment.policy;

/**
 * Pure validity state of one equipment session. A session goes stale only when the slot topology really differs from
 * the opening; a bare "slots were reset" notification with an unchanged layout leaves it valid.
 */
public final class EquipmentSessionState {
    private boolean stale;
    private boolean closedStale;

    /** Marks the session stale unconditionally (the owner decided the layout is gone). */
    public void invalidate() {
        stale = true;
    }

    /** An upstream "slots reset" notification: stale only when the layout no longer matches the opening. */
    public void resetNotified(boolean topologyMatches) {
        if (!topologyMatches) {
            stale = true;
        }
    }

    /** The per-click/broadcast check: folds a real topology mismatch into the stale flag; true while usable. */
    public boolean check(boolean topologyMatches) {
        resetNotified(topologyMatches);
        return !stale;
    }

    public boolean stale() {
        return stale;
    }

    /** Records that the server refused the session because it was stale (not a player-initiated close). */
    public void refusedStale() {
        if (stale) {
            closedStale = true;
        }
    }

    /** True when the menu was closed by the server because it went stale, so a fresh panel may replace it. */
    public boolean closedByServerAsStale() {
        return closedStale;
    }
}
