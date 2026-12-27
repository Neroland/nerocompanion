package za.co.neroland.nerocompanion.squad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;

/** The stored form of the squads: a save reads back unchanged, and a damaged one costs as little as possible. */
class SquadLedgerTest {

    private static final Codec<SquadLedger> LEDGER = SquadLedger.CODEC;

    private static Squad squad() {
        return new Squad(1, Callsign.QUASAR, SquadColour.VIOLET, SquadState.HOLD,
                List.of(UUID.randomUUID(), UUID.randomUUID()), new OrderList(List.of(
                        new OrderRule(OrderWhen.BATTERY_BELOW, 40, OrderAct.GO_HOME),
                        new OrderRule(OrderWhen.OWNER_HURT, 0, OrderAct.GUARD))));
    }

    private static JsonElement json(String text) {
        return JsonParser.parseString(text);
    }

    private static JsonElement stored(String squads) {
        return json("{owners:[{owner:[1,2,3,4],squads:" + squads + "},{owner:[5,6,7,8],squads:[{id:0}]}]}");
    }

    @Test
    void aSquadSurvivesNbtAndJson() {
        Squad squad = squad();
        Tag nbt = Squad.CODEC.encodeStart(NbtOps.INSTANCE, squad).getOrThrow();
        assertEquals(squad, Squad.CODEC.parse(NbtOps.INSTANCE, nbt).getOrThrow());
        JsonElement json = Squad.CODEC.encodeStart(JsonOps.INSTANCE, squad).getOrThrow();
        assertEquals(squad, Squad.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
    }

    @Test
    void theStoreReadsBackWhatItWrote() {
        JsonElement in = stored("[{id:0,callsign:'nova',colour:'red',state:'go',members:[[9,9,9,9]],"
                + "orders:[{when:'night',do:'sleep'}]},{id:2,callsign:'vega'}]");
        SquadLedger ledger = LEDGER.parse(JsonOps.INSTANCE, in).getOrThrow();
        Tag nbt = LEDGER.encodeStart(NbtOps.INSTANCE, ledger).getOrThrow();
        SquadLedger back = LEDGER.parse(NbtOps.INSTANCE, nbt).getOrThrow();
        assertEquals(LEDGER.encodeStart(JsonOps.INSTANCE, ledger).getOrThrow(),
                LEDGER.encodeStart(JsonOps.INSTANCE, back).getOrThrow());
        String text = nbt.toString();
        assertTrue(text.contains("nova") && text.contains("vega") && text.contains("night"), text);
    }

    @Test
    void aSparseOrStrangeSquadReadsAsAHarmlessOne() {
        Squad bare = Squad.CODEC.parse(JsonOps.INSTANCE, json("{id:3}")).getOrThrow();
        assertEquals(new Squad(3, Callsign.ORION, SquadColour.CYAN, SquadState.STANDBY, List.of(), OrderList.EMPTY),
                bare);
        assertEquals(bare, Squad.CODEC.parse(JsonOps.INSTANCE,
                json("{id:3,callsign:'typed by a player',colour:'plaid',state:'attack'}")).getOrThrow());
    }

    @Test
    void oneRuleFromANewerVersionCostsOnlyThatRule() {
        SquadLedger ledger = LEDGER.parse(JsonOps.INSTANCE, stored("[{id:0,callsign:'nova',orders:["
                + "{when:'full_moon',do:'sleep'},{when:'night',do:'sleep'}]}]")).resultOrPartial(error -> { })
                .orElseThrow();
        String text = LEDGER.encodeStart(JsonOps.INSTANCE, ledger).getOrThrow().toString();
        assertTrue(text.contains("nova"), "the squad is still there: " + text);
        //? if >=1.20.5 {
        assertTrue(text.contains("night"), "with its other rule: " + text);
        //?}
        assertTrue(text.contains("[5,6,7,8]"), "and so is every other player: " + text);
    }
}
