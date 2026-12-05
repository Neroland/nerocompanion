package za.co.neroland.nerocompanion.map;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import za.co.neroland.nerolandcore.map.MapRange;

/**
 * The battery range (Lifeline) maths, pure (0.11.0). How far a companion can still travel on the charge it carries,
 * where a map starts warning, which of the viewer's active companions the range is drawn for, and which chargers are
 * nearest. No player, level or entity is held here: the provider passes numbers in and gets numbers out.
 *
 * <p><b>The formula.</b> A companion's drain is charged once a second by its scheduler, at the rate for what it is
 * doing ({@code CompanionEnergy.activityFor}: idle while following or staying, active while working or scouting),
 * after chips. So
 *
 * <pre>
 *   seconds left = stored FE / drain FE per second
 *   reach        = seconds left x travel speed (blocks per second)
 *   travel speed = min(speed attribute x 20, {@value #OWNER_WALK_BLOCKS_PER_SECOND})
 * </pre>
 *
 * <p>The speed attribute is the companion's live movement speed (flying speed for a drone), read as blocks a tick.
 * A following companion is teleported back beside its owner when it falls behind, so it never covers more ground
 * than its owner walks: the speed is capped at vanilla's plain walking pace on flat ground. The range is a guide,
 * not a promise; the warning keeps a margin. A companion that drains nothing reaches as far as Core allows.</p>
 */
public final class BatteryReach {

    /** Vanilla walking speed on flat ground, in blocks per second (the pace a following companion keeps). */
    public static final double OWNER_WALK_BLOCKS_PER_SECOND = 4.317D;
    /** Game ticks per second. */
    static final int TICKS_PER_SECOND = 20;
    /** Most safe points one range lists (Core allows more; four keeps the ring readable). */
    public static final int MAX_SAFE_POINTS = 4;

    /**
     * One active companion of the viewer, as numbers.
     *
     * @param key              a stable tie-break key (the companion id as text); never shown
     * @param storedFe         charge it carries
     * @param capacityFe       its battery size
     * @param drainPerSecond   FE a second for what it is doing now
     * @param blocksPerSecond  its travel speed ({@link #travelSpeed})
     */
    public record Candidate(String key, long storedFe, long capacityFe, long drainPerSecond, double blocksPerSecond) {
    }

    private BatteryReach() {
    }

    /** Travel speed in blocks a second for a speed attribute read as blocks a tick, capped at the owner's walk. */
    public static double travelSpeed(double speedAttribute) {
        if (!(speedAttribute > 0.0D)) {
            return 0.0D;
        }
        return Math.min(speedAttribute * TICKS_PER_SECOND, OWNER_WALK_BLOCKS_PER_SECOND);
    }

    /**
     * Blocks the companion can still travel on {@code storedFe}, losing {@code drainPerSecond} each second at
     * {@code blocksPerSecond}. Zero with no charge or no speed; {@link MapRange#MAX_REACH} when nothing drains.
     * Never negative; clamped to {@link MapRange#MAX_REACH}.
     */
    public static int reachBlocks(long storedFe, long drainPerSecond, double blocksPerSecond) {
        if (storedFe <= 0L || !(blocksPerSecond > 0.0D)) {
            return 0;
        }
        if (drainPerSecond <= 0L) {
            return MapRange.MAX_REACH;
        }
        double blocks = (double) storedFe / drainPerSecond * blocksPerSecond;
        return (int) Math.min(MapRange.MAX_REACH, Math.floor(blocks));
    }

    /**
     * The remaining travel at which a map warns: the reach of a battery at {@code lowPercent} of {@code capacityFe},
     * the level at which the companion's own low-battery alert fires and it heads home.
     */
    public static int warnBlocks(long capacityFe, int lowPercent, long drainPerSecond, double blocksPerSecond) {
        long low = Math.max(0L, capacityFe) * Math.max(0, lowPercent) / 100L;
        return reachBlocks(low, drainPerSecond, blocksPerSecond);
    }

    /** Charge in hundredths of a percent, for comparing companions (an empty battery reads 0). */
    static long chargeBasisPoints(Candidate c) {
        if (c.capacityFe() <= 0L || c.storedFe() <= 0L) {
            return 0L;
        }
        return Math.min(10_000L, c.storedFe() * 10_000L / c.capacityFe());
    }

    /** The candidate with the lowest charge; ties by key, so the choice is stable. Empty for none. */
    public static Optional<Candidate> lowest(List<Candidate> candidates) {
        return candidates.stream().filter(c -> c != null)
                .min(Comparator.comparingLong(BatteryReach::chargeBasisPoints).thenComparing(Candidate::key));
    }

    /**
     * The {@code limit} candidates nearest {@code (x, z)}, nearest first; ties by x then z so the order is stable.
     * Repeats are dropped. The candidates must already be ones the viewer may see.
     */
    public static List<MapRange.SafePoint> nearest(int x, int z, List<MapRange.SafePoint> candidates, int limit) {
        List<MapRange.SafePoint> unique = new ArrayList<>();
        for (MapRange.SafePoint point : candidates) {
            if (point != null && !unique.contains(point)) {
                unique.add(point);
            }
        }
        unique.sort(Comparator.<MapRange.SafePoint>comparingLong(p -> distanceSquared(x, z, p))
                .thenComparingInt(MapRange.SafePoint::x)
                .thenComparingInt(MapRange.SafePoint::z));
        return List.copyOf(unique.subList(0, Math.min(Math.max(0, limit), unique.size())));
    }

    static long distanceSquared(int x, int z, MapRange.SafePoint p) {
        long dx = (long) p.x() - x;
        long dz = (long) p.z() - z;
        return dx * dx + dz * dz;
    }
}
