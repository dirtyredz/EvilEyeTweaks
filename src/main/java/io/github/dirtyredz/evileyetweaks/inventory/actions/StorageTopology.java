package io.github.dirtyredz.evileyetweaks.inventory.actions;
import java.util.List;
/** Physical slot topology, independent of menu classes or screen geometry. */
public final class StorageTopology {
    public static final int MAX_STORAGE_INDICES = 108;
    public record Entry(Object container, int index, boolean plain, boolean active) {}
    private StorageTopology() {}
    public static boolean accepts(int count, Object backing, int size, Object inventory, List<Entry> slots) {
        if (count < 1 || count > MAX_STORAGE_INDICES || size != count || backing == inventory || slots.size() != count + 36) return false;
        for (int i=0; i<slots.size(); i++) {
            Entry slot=slots.get(i);
            int expected=i<count ? i : i<count+27 ? i-count+9 : i-count-27;
            if (!slot.plain() || !slot.active() || slot.container() != (i<count ? backing : inventory) || slot.index()!=expected) return false;
        }
        return true;
    }
}
