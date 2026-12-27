package za.co.neroland.nerocompanion.squad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;

/** The fixed lists behind a squad (callsign, colour, state, conditions, orders) and the packed HUD tag. */
class SquadListsTest {

    private static final int[] BAD = {Integer.MIN_VALUE, -128, -1, 8, 255, Integer.MAX_VALUE};

    @Test
    void everyIdAndOrdinalReadsBack() {
        for (Callsign each : Callsign.values()) {
            assertEquals(each, Callsign.byId(each.id()));
            assertEquals(each, Callsign.byOrdinal(each.ordinal()));
            assertEquals(each, Callsign.CODEC.parse(JsonOps.INSTANCE,
                    Callsign.CODEC.encodeStart(JsonOps.INSTANCE, each).getOrThrow()).getOrThrow());
        }
        for (SquadColour each : SquadColour.values()) {
            assertEquals(each, SquadColour.byId(each.id()));
            assertEquals(each, SquadColour.byOrdinal(each.ordinal()));
            assertEquals(each, SquadColour.CODEC.parse(JsonOps.INSTANCE,
                    SquadColour.CODEC.encodeStart(JsonOps.INSTANCE, each).getOrThrow()).getOrThrow());
            assertEquals(0, each.rgb() & 0xFF000000, "without alpha");
        }
        for (SquadState each : SquadState.values()) {
            assertEquals(each, SquadState.byId(each.id()));
            assertEquals(each, SquadState.byOrdinal(each.ordinal()));
        }
        for (OrderWhen each : OrderWhen.values()) {
            assertEquals(each, OrderWhen.byId(each.id()).orElseThrow());
            assertEquals(each, OrderWhen.byOrdinal(each.ordinal()));
        }
        for (OrderAct each : OrderAct.values()) {
            assertEquals(each, OrderAct.byId(each.id()).orElseThrow());
            assertEquals(each, OrderAct.byOrdinal(each.ordinal()));
        }
    }

    @Test
    void outOfRangeOrdinalsAndUnknownIdsNeverThrow() {
        for (int bad : BAD) {
            assertNotNull(Callsign.byOrdinal(bad));
            assertNotNull(SquadColour.byOrdinal(bad));
            assertNotNull(OrderWhen.byOrdinal(bad));
            assertNotNull(OrderAct.byOrdinal(bad));
            assertEquals(SquadState.STANDBY, SquadState.byOrdinal(bad), "an unknown state gives no order");
        }
        assertEquals(Callsign.ORION, Callsign.byId("my own name"));
        assertEquals(Callsign.ORION, Callsign.CODEC.parse(JsonOps.INSTANCE, new JsonPrimitive("typed")).getOrThrow());
        assertEquals(SquadColour.CYAN, SquadColour.byId(""));
        assertEquals(SquadState.STANDBY, SquadState.byId("attack"));
        assertTrue(OrderWhen.byId("full_moon").isEmpty());
        assertTrue(OrderAct.byId("explode").isEmpty());
    }

    @Test
    void theTagCarriesEveryCombinationInOneNumber() {
        Set<Integer> seen = new HashSet<>();
        for (int id : new int[] {0, 1, 7, 255}) {
            for (Callsign callsign : Callsign.values()) {
                for (SquadColour colour : SquadColour.values()) {
                    for (SquadState state : SquadState.values()) {
                        int tag = SquadTag.pack(id, callsign, colour, state);
                        assertTrue(tag >= 0, "never mistaken for NONE");
                        assertTrue(seen.add(tag));
                        assertEquals(id, SquadTag.key(tag));
                        assertEquals(callsign, SquadTag.callsign(tag));
                        assertEquals(colour, SquadTag.colour(tag));
                        assertEquals(state, SquadTag.state(tag));
                    }
                }
            }
        }
    }

    @Test
    void theKeyIsTheSquadAndNoneOrGarbageIsSafe() {
        assertEquals(SquadTag.key(SquadTag.pack(2, Callsign.ORION, SquadColour.CYAN, SquadState.GO)),
                SquadTag.key(SquadTag.pack(2, Callsign.NOVA, SquadColour.RED, SquadState.HOLD)));
        assertEquals(SquadTag.NONE, SquadTag.key(SquadTag.NONE));
        for (int bad : BAD) {
            SquadTag.key(bad);
            assertNotNull(SquadTag.callsign(bad));
            assertNotNull(SquadTag.colour(bad));
            assertNotNull(SquadTag.state(bad));
        }
    }
}
