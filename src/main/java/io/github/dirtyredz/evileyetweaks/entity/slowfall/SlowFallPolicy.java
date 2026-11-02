package io.github.dirtyredz.evileyetweaks.entity.slowfall;

/** Pure rule: Slow Falling's reduced gravity applies only after a real drop. */
public final class SlowFallPolicy {
    private SlowFallPolicy() {
    }

    /**
     * @param fallDistance blocks fallen since the entity last stood on something (vanilla's {@code fallDistance})
     * @param minDrop      configured threshold; 0 or less keeps vanilla behaviour
     */
    public static boolean engaged(float fallDistance, double minDrop) {
        return minDrop <= 0 || fallDistance > minDrop;
    }
}
