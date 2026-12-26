package za.co.neroland.nerocompanion.squad.beacon;

import java.util.List;
import java.util.UUID;

/**
 * Who may be awake above the normal companion limit (pure). A player with more companions out than
 * {@code maxCompanionsPerPlayer} needs the extra ones near a Squad Beacon: of those that are not near one, only the
 * first {@code limit} (in a fixed order, so nobody swaps places from second to second) stay awake.
 */
public final class BeaconRules {

    private BeaconRules() {
    }

    /**
     * @param companion the companion asking, itself not near a beacon
     * @param offBeacon every companion of the same owner that is not near a beacon, {@code companion} included
     * @param limit     the normal limit per player
     */
    public static boolean sleeps(UUID companion, List<UUID> offBeacon, int limit) {
        if (offBeacon.size() <= limit) {
            return false;
        }
        int before = 0;
        for (UUID other : offBeacon) {
            if (other.compareTo(companion) < 0) {
                before++;
            }
        }
        return before >= limit;
    }

    /** The limit per player for a deploy at a place: the higher beacon limit only with a beacon in range. */
    public static int limitAt(boolean beaconNear, int normal, int withBeacon) {
        return beaconNear ? Math.max(normal, withBeacon) : normal;
    }
}
