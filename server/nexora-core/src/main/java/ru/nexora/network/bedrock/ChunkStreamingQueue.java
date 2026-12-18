package ru.nexora.network.bedrock;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Comparator;
import java.util.Set;

/**
 * Bounded, deterministic chunk-view traversal for one Bedrock session.
 *
 * <p>The queue stores chunk coordinates as packed keys and exposes small batches so
 * packet encoding and transport submission can be spread across player input ticks.</p>
 */
final class ChunkStreamingQueue {
    private final int centerX;
    private final int centerZ;
    private final int radius;
    private final List<Long> orderedChunkKeys;
    private final Set<Long> desiredChunkKeys;
    private int cursor;

    ChunkStreamingQueue(int centerX, int centerZ, int radius) {
        this(centerX, centerZ, radius, Float.NaN);
    }

    /**
     * Creates a center-out view ordered toward the direction the player is facing.
     * Yaw is expressed in Bedrock degrees; NaN retains the legacy ring traversal.
     */
    ChunkStreamingQueue(int centerX, int centerZ, int radius, float yawDegrees) {
        if (radius < 0 || radius > 32) {
            throw new IllegalArgumentException("radius must be between 0 and 32");
        }
        this.centerX = centerX;
        this.centerZ = centerZ;
        this.radius = radius;
        int diameter = radius * 2 + 1;
        List<Long> ordered = new ArrayList<>(diameter * diameter);
        Set<Long> desired = new HashSet<>(diameter * diameter * 2);
        for (int ring = 0; ring <= radius; ring++) {
            if (ring == 0) {
                add(ordered, desired, centerX, centerZ);
                continue;
            }
            int min = -ring;
            int max = ring;
            // Walk the perimeter clockwise: north edge, east edge, south edge, west edge.
            for (int offsetX = min; offsetX <= max; offsetX++) {
                add(ordered, desired, centerX + offsetX, centerZ + min);
            }
            for (int offsetZ = min + 1; offsetZ <= max; offsetZ++) {
                add(ordered, desired, centerX + max, centerZ + offsetZ);
            }
            for (int offsetX = max - 1; offsetX >= min; offsetX--) {
                add(ordered, desired, centerX + offsetX, centerZ + max);
            }
            for (int offsetZ = max - 1; offsetZ > min; offsetZ--) {
                add(ordered, desired, centerX + min, centerZ + offsetZ);
            }
        }
        if (Float.isFinite(yawDegrees)) {
            prioritizeFacingDirection(ordered, centerX, centerZ, yawDegrees);
        }
        this.orderedChunkKeys = List.copyOf(ordered);
        this.desiredChunkKeys = Set.copyOf(desired);
    }

    /**
     * Prioritizes nearby chunks in the player's forward hemisphere without
     * starving side/rear chunks. The score is distance-weighted, so a nearby
     * lateral chunk remains ahead of a distant chunk directly in front.
     */
    private static void prioritizeFacingDirection(
            List<Long> ordered, int centerX, int centerZ, float yawDegrees
    ) {
        double yaw = Math.toRadians(yawDegrees);
        double directionX = -Math.sin(yaw);
        double directionZ = Math.cos(yaw);
        ordered.sort(Comparator
                .comparingDouble((Long key) -> directionalScore(
                        key, centerX, centerZ, directionX, directionZ))
                .thenComparingLong(key -> squaredDistance(key, centerX, centerZ)));
    }

    private static double directionalScore(
            long key, int centerX, int centerZ, double directionX, double directionZ
    ) {
        int x = (int) (key >> 32);
        int z = (int) key;
        int dx = x - centerX;
        int dz = z - centerZ;
        long distanceSquared = (long) dx * dx + (long) dz * dz;
        if (distanceSquared == 0) return 0d;
        double distance = Math.sqrt(distanceSquared);
        double dot = (dx * directionX + dz * directionZ) / distance;
        double factor = dot > 0d ? 0.25d + (1d - dot) * 0.75d : 1d;
        return distance * factor;
    }

    private static long squaredDistance(long key, int centerX, int centerZ) {
        long dx = (long) (int) (key >> 32) - centerX;
        long dz = (long) (int) key - centerZ;
        return dx * dx + dz * dz;
    }

    private static void add(List<Long> ordered, Set<Long> desired, int x, int z) {
        long key = chunkKey(x, z);
        if (desired.add(key)) ordered.add(key);
    }

    static long chunkKey(int x, int z) {
        return ((long) x << 32) | (z & 0xffff_ffffL);
    }

    List<Long> peekBatch(int maximum) {
        if (maximum < 1) throw new IllegalArgumentException("maximum must be positive");
        // Clamp before addition: cursor + maximum can overflow for large caller budgets.
        int count = Math.min(maximum, remaining());
        int end = cursor + count;
        return List.copyOf(orderedChunkKeys.subList(cursor, end));
    }

    void advance(int count) {
        if (count < 0 || count > remaining()) {
            throw new IllegalArgumentException("advance count exceeds remaining chunks");
        }
        cursor += count;
    }

    List<Long> nextBatch(int maximum) {
        List<Long> batch = peekBatch(maximum);
        advance(batch.size());
        return batch;
    }

    boolean isComplete() {
        return cursor >= orderedChunkKeys.size();
    }

    int remaining() {
        return orderedChunkKeys.size() - cursor;
    }

    int centerX() { return centerX; }
    int centerZ() { return centerZ; }
    int radius() { return radius; }
    Set<Long> desiredChunkKeys() { return desiredChunkKeys; }
}
