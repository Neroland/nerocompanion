package za.co.neroland.nerocompanion.chip;

/**
 * The Suit Tender chip's rules (pure). Once a second a companion carrying the chip tops up the energy item its owner
 * wears in the chest slot, from its own FE battery, through Neroland Core's item energy lookup. Only the owner, only
 * the chest slot, only while the owner is online, in the same dimension and within the companion's full-service range
 * (the scheduler's throttle distance), and never while the companion is asleep. The companion keeps a reserve above
 * its low-battery line so tending never sends it home or to sleep.
 *
 * <p>The chip moves energy only: it reads and writes nothing on the item but what the item's own energy view does
 * with an insert, and it records nothing about the owner. No game classes here, so the rules are unit-tested
 * headless; the entity gathers the facts and does the one insert.
 */
public final class SuitTender {

    /** FE given per one-second pass at most (a trickle: 20 FE/t equivalent). */
    public static final long FE_PER_SECOND = 400L;

    /** Percentage points above the low-battery line the companion keeps for itself. */
    public static final int RESERVE_ABOVE_LOW_PERCENT = 20;

    private SuitTender() {
    }

    /**
     * Facts gathered once a second by the entity.
     *
     * @param chipFitted       the companion carries the Suit Tender chip (active)
     * @param ownerOnline      the owner (by the companion's stored owner id) is online
     * @param sameDimension    and in the companion's level
     * @param distanceSq       squared distance to the owner (ignored unless online and in the same dimension)
     * @param asleep           the scheduler has the companion asleep (no energy, hazard, too far...)
     * @param chestHoldsEnergy the owner's chest slot holds an item that exposes Core item energy
     */
    public record Facts(boolean chipFitted, boolean ownerOnline, boolean sameDimension, double distanceSq,
            boolean asleep, boolean chestHoldsEnergy) {
    }

    /** Whether the companion may tend the owner's chest piece this pass ({@code serviceRange} in blocks). */
    public static boolean eligible(Facts facts, int serviceRange) {
        if (!facts.chipFitted() || !facts.ownerOnline() || !facts.sameDimension() || facts.asleep()
                || !facts.chestHoldsEnergy()) {
            return false;
        }
        double range = Math.max(0, serviceRange);
        return facts.distanceSq() <= range * range;
    }

    /** FE the companion keeps for itself: the low-battery line plus {@link #RESERVE_ABOVE_LOW_PERCENT}, capped at 100 %. */
    public static long reserveFe(long capacityFe, int lowPercent) {
        long percent = Math.max(0, Math.min(100, Math.max(0, lowPercent) + RESERVE_ABOVE_LOW_PERCENT));
        return Math.max(0L, capacityFe) * percent / 100L;
    }

    /**
     * FE to offer the chest piece this pass: at most {@link #FE_PER_SECOND}, no more than the item has room for, and
     * never dipping the companion below its reserve.
     */
    public static long feToGive(long storedFe, long capacityFe, int lowPercent, long itemRoomFe) {
        long spare = Math.max(0L, storedFe) - reserveFe(capacityFe, lowPercent);
        if (spare <= 0L || itemRoomFe <= 0L) {
            return 0L;
        }
        return Math.min(FE_PER_SECOND, Math.min(spare, itemRoomFe));
    }

    // --- the Core boundary (FE <-> NE), at the server's configured ratio of FE per NE --------------------------

    /** FE room left in an item holding {@code amountNe} of {@code capacityNe} (rounded down). */
    public static long roomFe(long amountNe, long capacityNe, double neToFe) {
        long roomNe = Math.max(0L, capacityNe - Math.max(0L, amountNe));
        return neToFe <= 0 ? 0L : (long) Math.floor(roomNe * neToFe);
    }

    /** NE that {@code fe} buys (rounded down, so the companion never gives more than it pays for). */
    public static long neFor(long fe, double neToFe) {
        return neToFe <= 0 || fe <= 0 ? 0L : (long) Math.floor(fe / neToFe);
    }

    /** FE the companion pays for {@code ne} delivered (rounded up, so energy is never created). */
    public static long feCost(long ne, double neToFe) {
        return neToFe <= 0 || ne <= 0 ? 0L : (long) Math.ceil(ne * neToFe);
    }
}
