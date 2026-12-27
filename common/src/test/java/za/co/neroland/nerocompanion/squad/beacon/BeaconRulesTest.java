package za.co.neroland.nerocompanion.squad.beacon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

/** Six companions near a Squad Beacon, four elsewhere, and which of the extra ones sleep. */
class BeaconRulesTest {

    private static final int NORMAL = 4;
    private static final int BEACON = 6;

    private static List<UUID> companions(int count) {
        List<UUID> out = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            out.add(UUID.randomUUID());
        }
        return out;
    }

    private static List<UUID> asleep(List<UUID> offBeacon) {
        return offBeacon.stream().filter(each -> BeaconRules.sleeps(each, offBeacon, NORMAL)).toList();
    }

    @Test
    void theHigherLimitNeedsABeaconAndIsNeverALowerOne() {
        assertEquals(6, BeaconRules.limitAt(true, NORMAL, BEACON));
        assertEquals(4, BeaconRules.limitAt(false, NORMAL, BEACON));
        assertEquals(10, BeaconRules.limitAt(true, 10, BEACON), "a server that allows more anyway");
    }

    @Test
    void upToTheNormalLimitNobodySleeps() {
        for (int count = 1; count <= NORMAL; count++) {
            assertTrue(asleep(companions(count)).isEmpty());
        }
    }

    @Test
    void withNoBeaconNearExactlyTheExtraOnesSleep() {
        assertEquals(1, asleep(companions(5)).size());
        assertEquals(2, asleep(companions(6)).size());
        assertEquals(60, asleep(companions(64)).size());
    }

    @Test
    void theOnesNearABeaconDoNotCount() {
        List<UUID> six = companions(6);
        assertTrue(asleep(six.subList(0, 4)).isEmpty(), "two at the beacon, four away: all awake");
        assertEquals(1, asleep(six.subList(0, 5)).size(), "one walked out of range");
    }

    @Test
    void whoSleepsDoesNotDependOnTheOrderTheyAreFoundIn() {
        List<UUID> six = companions(6);
        List<UUID> first = asleep(six).stream().sorted().toList();
        for (int i = 0; i < 20; i++) {
            Collections.shuffle(six);
            assertEquals(first, asleep(six).stream().sorted().toList(), "nobody swaps places");
        }
        UUID one = six.get(0);
        assertFalse(BeaconRules.sleeps(one, List.of(one), NORMAL));
        assertTrue(BeaconRules.sleeps(one, List.of(one), 0), "a limit of none");
    }
}
