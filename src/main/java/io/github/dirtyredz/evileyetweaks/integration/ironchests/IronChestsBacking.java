package io.github.dirtyredz.evileyetweaks.integration.ironchests;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
/** Exact inspected physical backings from Iron Chests 16.0.7; no optional class linkage. */
public final class IronChestsBacking {
    private static final Set<String> CLASSES = Stream.of("Copper", "Iron", "Gold", "Diamond", "Crystal", "Obsidian")
        .flatMap(tier -> Stream.of("com.progwml6.ironchest.common.block.regular.entity."+tier+"ChestBlockEntity",
            "com.progwml6.ironchest.common.block.trapped.entity.Trapped"+tier+"ChestBlockEntity"))
        .collect(Collectors.toUnmodifiableSet());
    private IronChestsBacking() {}
    public static boolean recognized(boolean loaded, String className) { return loaded && CLASSES.contains(className); }
}
