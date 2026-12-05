package za.co.neroland.nerocompanion.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import za.co.neroland.nerolandcore.map.MapRange;

/** The battery range maths: reach, warning line, travel speed, the lowest-charge choice and the nearest chargers. */
class BatteryReachTest {

    @Test
    void reachIsSecondsOfChargeTimesTravelSpeed() {
        // 36 000 FE at 8 FE/s = 4 500 s; at 2 b/s that is 9 000 blocks, clamped to Core's longest reach.
        assertEquals(MapRange.MAX_REACH, BatteryReach.reachBlocks(36_000L, 8L, 2.0D));
        // 1 000 FE at 10 FE/s = 100 s at 4.317 b/s = 431.7 -> 431.
        assertEquals(431, BatteryReach.reachBlocks(1_000L, 10L, BatteryReach.OWNER_WALK_BLOCKS_PER_SECOND));
        assertEquals(0, BatteryReach.reachBlocks(0L, 10L, 4.0D), "an empty battery goes nowhere");
        assertEquals(0, BatteryReach.reachBlocks(-5L, 10L, 4.0D));
        assertEquals(0, BatteryReach.reachBlocks(1_000L, 10L, 0.0D), "a companion that cannot move goes nowhere");
        assertEquals(MapRange.MAX_REACH, BatteryReach.reachBlocks(1L, 0L, 4.0D), "no drain: as far as Core allows");
    }

    @Test
    void warningIsTheReachAtTheLowBatteryLine() {
        // 10 % of 20 000 FE = 2 000 FE at 10 FE/s = 200 s at 4.317 b/s = 863.
        assertEquals(863, BatteryReach.warnBlocks(20_000L, 10, 10L, BatteryReach.OWNER_WALK_BLOCKS_PER_SECOND));
        assertEquals(0, BatteryReach.warnBlocks(20_000L, 0, 10L, 4.0D));
    }

    @Test
    void travelSpeedIsTheAttributeCappedAtTheOwnersWalk() {
        assertEquals(BatteryReach.OWNER_WALK_BLOCKS_PER_SECOND, BatteryReach.travelSpeed(0.27D), 1e-9);
        assertEquals(2.0D, BatteryReach.travelSpeed(0.1D), 1e-9, "a slowed companion keeps its own pace");
        assertEquals(0.0D, BatteryReach.travelSpeed(0.0D), 1e-9);
        assertEquals(0.0D, BatteryReach.travelSpeed(Double.NaN), 1e-9);
    }

    @Test
    void lowestChargeWinsWithAStableTieBreak() {
        BatteryReach.Candidate a = new BatteryReach.Candidate("b", 5_000L, 10_000L, 10L, 4.0D);
        BatteryReach.Candidate b = new BatteryReach.Candidate("a", 1_000L, 2_000L, 10L, 4.0D);
        BatteryReach.Candidate c = new BatteryReach.Candidate("c", 900L, 10_000L, 10L, 4.0D);
        assertEquals("c", BatteryReach.lowest(List.of(a, b, c)).orElseThrow().key());
        assertEquals("a", BatteryReach.lowest(List.of(a, b)).orElseThrow().key(), "50 % each: by key");
        assertTrue(BatteryReach.lowest(List.of()).isEmpty());
        assertEquals("b", BatteryReach.lowest(Arrays.asList(null, a)).orElseThrow().key());
    }

    @Test
    void nearestChargersFirstWithoutRepeats() {
        List<MapRange.SafePoint> points = Arrays.asList(new MapRange.SafePoint(100, 0), null,
                new MapRange.SafePoint(10, 0), new MapRange.SafePoint(10, 0), new MapRange.SafePoint(-10, 0),
                new MapRange.SafePoint(50, 50), new MapRange.SafePoint(0, 300));
        List<MapRange.SafePoint> nearest = BatteryReach.nearest(0, 0, points, BatteryReach.MAX_SAFE_POINTS);
        assertEquals(List.of(new MapRange.SafePoint(-10, 0), new MapRange.SafePoint(10, 0),
                new MapRange.SafePoint(50, 50), new MapRange.SafePoint(100, 0)), nearest);
        assertTrue(BatteryReach.nearest(0, 0, points, 0).isEmpty());
    }
}
