package io.github.dirtyredz.evileyetweaks.world.trees;

/** What a block is to the tree scan. */
public enum TreePart {
    /** A log of the same block as the one broken (or any log when mixed logs are allowed). */
    LOG,
    /** Nether wart block, warped wart block or shroomlight. */
    WART,
    /** Mangrove roots. */
    ROOTS,
    /** Leaves; never part of the tree, only counted around its top log. */
    LEAF,
    /** A leaf block that would not decay on its own (placed or sheared leaves). */
    PERSISTENT_LEAF,
    /** Anything else, including logs of another kind and stripped logs. */
    OTHER
}
