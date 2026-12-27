package za.co.neroland.nerocompanion.squad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;

/** Editing one order rule and a list of them: bounds, order, caps and the codecs. */
class OrderListTest {

    private static final int MAX = 8;
    private static final OrderRule HOME = new OrderRule(OrderWhen.BATTERY_BELOW, 30, OrderAct.GO_HOME);
    private static final OrderRule GUARD = new OrderRule(OrderWhen.ENEMY_NEAR, 0, OrderAct.GUARD);
    private static final OrderRule MINE = new OrderRule(OrderWhen.ALWAYS, 0, OrderAct.MINE);

    @Test
    void theBatteryValueIsSteppedAndBounded() {
        int[][] cases = {{Integer.MIN_VALUE, 10}, {-5, 10}, {0, 10}, {10, 10}, {34, 30}, {36, 40}, {90, 90},
                {100, 90}, {Integer.MAX_VALUE, 90}};
        for (int[] each : cases) {
            assertEquals(each[1], new OrderRule(OrderWhen.BATTERY_BELOW, each[0], OrderAct.GO_HOME).value());
        }
        for (OrderWhen when : OrderWhen.values()) {
            assertEquals(when.hasValue() ? 50 : 0, new OrderRule(when, 50, OrderAct.STAY).value(), when.id());
        }
    }

    @Test
    void steppingTheValueWrapsAtBothEnds() {
        assertEquals(40, HOME.stepValue(1).value());
        assertEquals(20, HOME.stepValue(-1).value());
        assertEquals(40, HOME.stepValue(99).value(), "one step, whatever the client sends");
        assertEquals(10, new OrderRule(OrderWhen.BATTERY_BELOW, 90, OrderAct.GO_HOME).stepValue(1).value());
        assertEquals(90, new OrderRule(OrderWhen.BATTERY_BELOW, 10, OrderAct.GO_HOME).stepValue(-1).value());
        assertEquals(MINE, MINE.stepValue(1));
    }

    @Test
    void changingOneHalfKeepsTheOther() {
        assertEquals(new OrderRule(OrderWhen.BATTERY_BELOW, OrderRule.DEFAULT_BATTERY, OrderAct.MINE),
                MINE.withWhen(OrderWhen.BATTERY_BELOW));
        assertEquals(new OrderRule(OrderWhen.NIGHT, 0, OrderAct.GO_HOME), HOME.withWhen(OrderWhen.NIGHT));
        assertEquals(new OrderRule(OrderWhen.BATTERY_BELOW, 30, OrderAct.SLEEP), HOME.withAct(OrderAct.SLEEP));
    }

    @Test
    void aListStopsAtTheServersLimitAndNeverPassesTheHardCap() {
        OrderList list = OrderList.EMPTY;
        for (int i = 0; i < 20; i++) {
            list = list.add(OrderRule.NEW, MAX);
        }
        assertEquals(MAX, list.size());
        assertEquals(list, list.add(OrderRule.NEW, MAX));
        assertEquals(3, list.limit(3).size());
        assertEquals(0, list.limit(-1).size());
        assertEquals(list, list.limit(MAX));
        for (int i = 0; i < 40; i++) {
            list = list.add(OrderRule.NEW, Integer.MAX_VALUE);
        }
        assertEquals(OrderList.HARD_CAP, list.size());
        assertEquals(OrderList.HARD_CAP, new OrderList(Collections.nCopies(500, MINE)).size());
        assertEquals(0, OrderList.EMPTY.add(MINE, 0).size());
    }

    @Test
    void movingRemovingAndReplacingKeepTheRest() {
        OrderList list = new OrderList(List.of(HOME, GUARD, MINE));
        assertEquals(List.of(GUARD, HOME, MINE), list.move(0, 1).rules());
        assertEquals(List.of(HOME, MINE, GUARD), list.move(2, -1).rules());
        assertEquals(list, list.move(0, -1));
        assertEquals(list, list.move(2, 1));
        assertEquals(List.of(HOME, MINE), list.remove(1).rules());
        assertEquals(List.of(HOME, HOME, MINE), list.set(1, HOME).rules());
        assertEquals(List.of(HOME, GUARD, MINE), list.rules(), "edits never change the list they start from");
        for (int bad : new int[] {Integer.MIN_VALUE, -1, 3, Integer.MAX_VALUE}) {
            assertFalse(list.has(bad));
            assertEquals(list, list.remove(bad));
            assertEquals(list, list.set(bad, MINE));
            assertEquals(list, list.move(bad, 1));
            assertEquals(list, list.move(bad, -1));
        }
    }

    @Test
    void theListIsImmutable() {
        List<OrderRule> source = new ArrayList<>(List.of(HOME));
        OrderList list = new OrderList(source);
        source.add(MINE);
        assertEquals(1, list.size());
        assertThrows(UnsupportedOperationException.class, () -> list.rules().add(MINE));
    }

    @Test
    void everyRuleSurvivesNbtAndJson() {
        for (OrderWhen when : OrderWhen.values()) {
            List<OrderRule> rules = new ArrayList<>();
            for (OrderAct act : OrderAct.values()) {
                rules.add(new OrderRule(when, 60, act));
            }
            OrderList list = new OrderList(rules);
            Tag nbt = OrderList.CODEC.encodeStart(NbtOps.INSTANCE, list).getOrThrow();
            assertEquals(list, OrderList.CODEC.parse(NbtOps.INSTANCE, nbt).getOrThrow());
            JsonElement json = OrderList.CODEC.encodeStart(JsonOps.INSTANCE, list).getOrThrow();
            assertEquals(list, OrderList.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
        }
        assertTrue(OrderList.CODEC.parse(JsonOps.INSTANCE,
                OrderList.CODEC.encodeStart(JsonOps.INSTANCE, OrderList.EMPTY).getOrThrow()).getOrThrow().isEmpty());
    }

    @Test
    void storedValuesOutOfRangeAreClampedAndUnknownIdsAreRefusedWithoutAnException() {
        assertEquals(new OrderRule(OrderWhen.BATTERY_BELOW, 90, OrderAct.GO_HOME), OrderRule.CODEC.parse(
                JsonOps.INSTANCE, JsonParser.parseString("{when:'battery_below',value:5000,do:'go_home'}"))
                .getOrThrow());
        assertTrue(OrderRule.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{when:'full_moon',do:'stay'}"))
                .error().isPresent());
        assertTrue(OrderRule.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{when:'always',do:'explode'}"))
                .error().isPresent());
    }
}
