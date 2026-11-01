package io.github.dirtyredz.evileyetweaks.doors;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Neighbourhoods, the strict radius, recursion and traversal bounds. */
class DoorGraphPolicyTest {
    private static final BlockPos SEED = new BlockPos(0, 64, 0);

    private static Set<BlockPos> collect(int reach, int radius, boolean recursive, Set<BlockPos> members) {
        return new HashSet<>(DoorGraphPolicy.collect(SEED, reach, radius, recursive, members::contains));
    }

    @Test
    void doorsSearchEightHorizontalNeighboursGatesAndTrapdoorsTwentySix() {
        List<BlockPos> doors = DoorGraphPolicy.neighbours(SEED, DoorCategory.DOOR.verticalReach());
        List<BlockPos> cube = DoorGraphPolicy.neighbours(SEED, DoorCategory.TRAPDOOR.verticalReach());
        assertEquals(8, doors.size());
        assertEquals(8, new HashSet<>(doors).size());
        assertTrue(doors.stream().allMatch(p -> p.getY() == SEED.getY()));
        assertEquals(26, cube.size());
        assertEquals(26, new HashSet<>(cube).size());
        assertFalse(cube.contains(SEED));
        assertEquals(DoorCategory.FENCE_GATE.verticalReach(), DoorCategory.TRAPDOOR.verticalReach());
    }

    @Test
    void radiusIsStrictEuclidean() {
        assertTrue(DoorGraphPolicy.withinRadius(SEED, SEED.offset(9, 0, 0), 10));
        assertFalse(DoorGraphPolicy.withinRadius(SEED, SEED.offset(10, 0, 0), 10));
        assertTrue(DoorGraphPolicy.withinRadius(SEED, SEED.offset(7, 0, 7), 10));
        assertFalse(DoorGraphPolicy.withinRadius(SEED, SEED.offset(8, 0, 6), 10));
        assertFalse(DoorGraphPolicy.withinRadius(SEED, SEED.offset(1, 0, 0), 1));
    }

    @Test
    void recursiveChainStopsAtTheRadius() {
        Set<BlockPos> line = new HashSet<>();
        for (int x = 1; x <= 15; x++) {
            line.add(SEED.offset(x, 0, 0));
        }
        Set<BlockPos> peers = collect(0, 10, true, line);
        assertEquals(9, peers.size());
        assertTrue(peers.contains(SEED.offset(9, 0, 0)));
        assertFalse(peers.contains(SEED.offset(10, 0, 0)));
    }

    @Test
    void withoutRecursionOnlyTheSeedNeighbourhoodCounts() {
        Set<BlockPos> members = Set.of(SEED.offset(1, 0, 0), SEED.offset(2, 0, 0), SEED.offset(-1, 0, 1));
        assertEquals(Set.of(SEED.offset(1, 0, 0), SEED.offset(-1, 0, 1)), collect(0, 10, false, members));
    }

    @Test
    void diagonalNeighboursConnect() {
        Set<BlockPos> diagonal = Set.of(SEED.offset(1, 0, 1), SEED.offset(2, 0, 2), SEED.offset(3, 0, 3));
        assertEquals(diagonal, collect(0, 10, true, diagonal));
    }

    @Test
    void doorsDoNotConnectVerticallyButTrapdoorsDo() {
        Set<BlockPos> stacked = Set.of(SEED.above(), SEED.offset(1, 1, 0));
        assertTrue(collect(DoorCategory.DOOR.verticalReach(), 10, true, stacked).isEmpty());
        assertEquals(stacked, collect(DoorCategory.TRAPDOOR.verticalReach(), 10, true, stacked));
    }

    @Test
    void theSeedIsNeverAPeer() {
        Set<BlockPos> members = Set.of(SEED, SEED.east());
        assertEquals(Set.of(SEED.east()), collect(0, 10, true, members));
    }

    @Test
    void nonMembersBreakTheChain() {
        Set<BlockPos> gap = Set.of(SEED.offset(1, 0, 0), SEED.offset(3, 0, 0));
        assertEquals(Set.of(SEED.offset(1, 0, 0)), collect(0, 10, true, gap));
    }

    @Test
    void eachPositionIsAskedOnceAndOnlyInsideTheRadius() {
        List<BlockPos> asked = new ArrayList<>();
        Set<BlockPos> plane = new HashSet<>();
        for (int x = -12; x <= 12; x++) {
            for (int z = -12; z <= 12; z++) {
                plane.add(SEED.offset(x, 0, z));
            }
        }
        List<BlockPos> peers = DoorGraphPolicy.collect(SEED, 0, 4, true, pos -> {
            asked.add(pos);
            return plane.contains(pos);
        });
        assertEquals(asked.size(), new HashSet<>(asked).size(), "a position was asked twice");
        assertTrue(asked.stream().allMatch(p -> DoorGraphPolicy.withinRadius(SEED, p, 4)));
        // Lattice points with x*x + z*z < 16: 7 + 2*7 + 2*7 + 2*5 = 45, minus the seed itself.
        assertEquals(44, peers.size());
    }

    @Test
    void positionsTheMemberTestRejectsAreNeverPeers() {
        // Stands in for unloaded chunks: the service's member test answers false without reading them.
        Set<BlockPos> loadedMembers = Set.of(SEED.east());
        Set<BlockPos> peers = collect(0, 10, true, loadedMembers);
        assertEquals(Set.of(SEED.east()), peers);
    }
}
