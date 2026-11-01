package io.github.dirtyredz.evileyetweaks.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Whole-tree felling (FallingTree replacement). Defaults are the pack's FallingTree 1.21.1.11 settings:
 * instant felling, furthest blocks first, normal tool wear, no mixed logs, crouching chops one log.
 *
 * @param treeFelling             breaking a log with an axe fells the whole tree
 * @param maxScanSize             a tree with more blocks than this is not scanned further (no felling)
 * @param maxTreeSize             a tree with more blocks than this (besides the broken log) is not felled
 * @param sneakDisables           crouching breaks a single log
 * @param allowMixedLogs          logs of other kinds join the tree
 * @param breakNetherWarts        wart blocks and shroomlights near the stem are part of the tree
 * @param breakMangroveRoots      mangrove roots are part of the tree
 * @param minimumLeavesAround     leaves (or wart blocks) the top log needs beside it to count as a tree
 * @param includePersistentLeaves placed and sheared leaves count for that check
 * @param fastLeafDecay           leaves next to a block that just turned to air are checked within ~5 ticks
 * @param fellInCreative          creative players fell trees too
 */
public record TreeSettings(boolean treeFelling, int maxScanSize, int maxTreeSize, boolean sneakDisables,
                           boolean allowMixedLogs, boolean breakNetherWarts, boolean breakMangroveRoots,
                           int minimumLeavesAround, boolean includePersistentLeaves, boolean fastLeafDecay,
                           boolean fellInCreative) {
    public static final TreeSettings DEFAULT = new TreeSettings(true, 500, 100, true, false, true, true, 1, true, true, false);

    public TreeSettings withMaxTreeSize(int size) {
        return new TreeSettings(treeFelling, maxScanSize, size, sneakDisables, allowMixedLogs, breakNetherWarts,
                breakMangroveRoots, minimumLeavesAround, includePersistentLeaves, fastLeafDecay, fellInCreative);
    }

    /** The {@code [trees]} section of the common config. */
    static final class Spec {
        private final ModConfigSpec.BooleanValue treeFelling;
        private final ModConfigSpec.IntValue maxScanSize;
        private final ModConfigSpec.IntValue maxTreeSize;
        private final ModConfigSpec.BooleanValue sneakDisables;
        private final ModConfigSpec.BooleanValue allowMixedLogs;
        private final ModConfigSpec.BooleanValue breakNetherWarts;
        private final ModConfigSpec.BooleanValue breakMangroveRoots;
        private final ModConfigSpec.IntValue minimumLeavesAround;
        private final ModConfigSpec.BooleanValue includePersistentLeaves;
        private final ModConfigSpec.BooleanValue fastLeafDecay;
        private final ModConfigSpec.BooleanValue fellInCreative;

        Spec(ModConfigSpec.Builder builder) {
            TreeSettings d = DEFAULT;
            builder.push("trees");
            treeFelling = builder.comment("Breaking a log with an axe fells the whole tree at once (tool wear: one point per log).")
                    .translation("evileye_tweaks.configuration.treeFelling")
                    .define("treeFelling", d.treeFelling());
            maxScanSize = builder.comment("Trees with more blocks than this are not scanned further and only the broken log breaks.")
                    .translation("evileye_tweaks.configuration.maxScanSize")
                    .defineInRange("maxScanSize", d.maxScanSize(), 1, 10000);
            maxTreeSize = builder.comment("Trees with more blocks than this (besides the broken log) are not felled.")
                    .translation("evileye_tweaks.configuration.maxTreeSize")
                    .defineInRange("maxTreeSize", d.maxTreeSize(), 1, 10000);
            sneakDisables = builder.comment("Crouching breaks a single log.")
                    .translation("evileye_tweaks.configuration.sneakDisables")
                    .define("sneakDisables", d.sneakDisables());
            allowMixedLogs = builder.comment("Logs of other kinds touching the tree are felled with it.")
                    .translation("evileye_tweaks.configuration.allowMixedLogs")
                    .define("allowMixedLogs", d.allowMixedLogs());
            breakNetherWarts = builder.comment("Wart blocks and shroomlights within 4 blocks of the stem are part of a nether tree.")
                    .translation("evileye_tweaks.configuration.breakNetherWarts")
                    .define("breakNetherWarts", d.breakNetherWarts());
            breakMangroveRoots = builder.comment("Mangrove roots are part of the tree.")
                    .translation("evileye_tweaks.configuration.breakMangroveRoots")
                    .define("breakMangroveRoots", d.breakMangroveRoots());
            minimumLeavesAround = builder.comment("Leaves the top log needs beside it for the logs to count as a tree (0 = none).")
                    .translation("evileye_tweaks.configuration.minimumLeavesAround")
                    .defineInRange("minimumLeavesAround", d.minimumLeavesAround(), 0, 6);
            includePersistentLeaves = builder.comment("Placed and sheared leaves count for the check above.")
                    .translation("evileye_tweaks.configuration.includePersistentLeaves")
                    .define("includePersistentLeaves", d.includePersistentLeaves());
            fastLeafDecay = builder.comment("Leaves next to a block that just became air are checked for decay within about 5 ticks.")
                    .translation("evileye_tweaks.configuration.fastLeafDecay")
                    .define("fastLeafDecay", d.fastLeafDecay());
            fellInCreative = builder.comment("Creative players fell trees too.")
                    .translation("evileye_tweaks.configuration.fellInCreative")
                    .define("fellInCreative", d.fellInCreative());
            builder.pop();
        }

        TreeSettings read() {
            return new TreeSettings(treeFelling.get(), maxScanSize.get(), maxTreeSize.get(), sneakDisables.get(),
                    allowMixedLogs.get(), breakNetherWarts.get(), breakMangroveRoots.get(), minimumLeavesAround.get(),
                    includePersistentLeaves.get(), fastLeafDecay.get(), fellInCreative.get());
        }
    }
}
