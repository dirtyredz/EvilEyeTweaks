package io.github.dirtyredz.evileyetweaks.doors;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Re-entry, dimensions, exception cleanup and level unload. */
class DoorOperationGuardTest {
    @Test
    void reentryInTheSameLevelIsRefused() {
        DoorOperationGuard<String> guard = new DoorOperationGuard<>();
        try (DoorOperationGuard<String>.Scope outer = guard.enter("overworld")) {
            assertTrue(outer.entered());
            try (DoorOperationGuard<String>.Scope inner = guard.enter("overworld")) {
                assertFalse(inner.entered());
            }
            // Closing the refused inner scope must not release the outer operation.
            assertTrue(guard.isActive("overworld"));
        }
        assertFalse(guard.isActive("overworld"));
    }

    @Test
    void otherLevelsAreIndependent() {
        DoorOperationGuard<String> guard = new DoorOperationGuard<>();
        try (DoorOperationGuard<String>.Scope overworld = guard.enter("overworld");
             DoorOperationGuard<String>.Scope nether = guard.enter("the_nether")) {
            assertTrue(overworld.entered());
            assertTrue(nether.entered());
        }
    }

    @Test
    void anExceptionStillReleasesTheLevel() {
        DoorOperationGuard<String> guard = new DoorOperationGuard<>();
        assertThrows(IllegalStateException.class, () -> {
            try (DoorOperationGuard<String>.Scope scope = guard.enter("overworld")) {
                throw new IllegalStateException("boom " + scope.entered());
            }
        });
        assertFalse(guard.isActive("overworld"));
    }

    @Test
    void repeatedIndependentOperationsAllRun() {
        DoorOperationGuard<String> guard = new DoorOperationGuard<>();
        for (int i = 0; i < 3; i++) {
            try (DoorOperationGuard<String>.Scope scope = guard.enter("overworld")) {
                assertTrue(scope.entered());
            }
        }
    }

    @Test
    void levelUnloadClearsState() {
        DoorOperationGuard<String> guard = new DoorOperationGuard<>();
        guard.enter("overworld");
        guard.clear("overworld");
        assertFalse(guard.isActive("overworld"));
        try (DoorOperationGuard<String>.Scope scope = guard.enter("overworld")) {
            assertTrue(scope.entered());
        }
    }
}
