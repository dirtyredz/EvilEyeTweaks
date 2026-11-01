package io.github.dirtyredz.evileyetweaks.food;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Only changed values are sent: any saturation change, exhaustion steps of 0.01 or more. */
class FoodSnapshotTest {
    @Test
    void firstSnapshotIsAlwaysSent() {
        assertTrue(FoodSnapshot.worthSending(null, new FoodSnapshot(5F, 0F)));
    }

    @Test
    void identicalValuesAreNotResent() {
        assertFalse(FoodSnapshot.worthSending(new FoodSnapshot(5F, 1.5F), new FoodSnapshot(5F, 1.5F)));
    }

    @Test
    void anySaturationChangeIsSent() {
        assertTrue(FoodSnapshot.worthSending(new FoodSnapshot(5F, 1.5F), new FoodSnapshot(4.9F, 1.5F)));
    }

    @Test
    void exhaustionUsesTheVisibleStep() {
        assertFalse(FoodSnapshot.worthSending(new FoodSnapshot(5F, 1.500F), new FoodSnapshot(5F, 1.505F)));
        assertTrue(FoodSnapshot.worthSending(new FoodSnapshot(5F, 1.500F), new FoodSnapshot(5F, 1.52F)));
        assertTrue(FoodSnapshot.worthSending(new FoodSnapshot(5F, 3.99F), new FoodSnapshot(5F, 0F)));
    }
}
