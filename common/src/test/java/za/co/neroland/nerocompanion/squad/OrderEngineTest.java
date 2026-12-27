package za.co.neroland.nerocompanion.squad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Which rule wins: first from the top that applies and can be done, hysteresis on the battery, a minimum time per
 * rule, urgent rules at once, and what a pass costs.
 */
class OrderEngineTest {

    /** Five seconds, the default minimum time. */
    private static final long MIN = 100L;

    private static final OrderRule CHARGE = new OrderRule(OrderWhen.BATTERY_BELOW, 30, OrderAct.GO_HOME);
    private static final OrderRule REST = new OrderRule(OrderWhen.BATTERY_BELOW, 30, OrderAct.STAY);
    private static final OrderRule GUARD = new OrderRule(OrderWhen.ENEMY_NEAR, 0, OrderAct.GUARD);
    private static final OrderRule UNLOAD = new OrderRule(OrderWhen.CARGO_FULL, 0, OrderAct.UNLOAD);
    private static final OrderRule MINE = new OrderRule(OrderWhen.ALWAYS, 0, OrderAct.MINE);
    private static final OrderRule FOLLOW = new OrderRule(OrderWhen.ALWAYS, 0, OrderAct.FOLLOW);

    private final Facts facts = new Facts();
    private final OrderEngine engine = new OrderEngine();

    /** Facts the test sets, counting every question. */
    private static final class Facts implements OrderFacts {
        private int battery = 100;
        private boolean full;
        private boolean hurt;
        private boolean enemy;
        private boolean night;
        private boolean finished;
        private final Set<OrderAct> able = EnumSet.allOf(OrderAct.class);
        private final int[] asked = new int[6];
        private long abilities;

        @Override
        public int batteryPercent() {
            asked[0]++;
            return battery;
        }

        @Override
        public boolean cargoFull() {
            asked[1]++;
            return full;
        }

        @Override
        public boolean ownerHurt() {
            asked[2]++;
            return hurt;
        }

        @Override
        public boolean enemyNear() {
            asked[3]++;
            return enemy;
        }

        @Override
        public boolean night() {
            asked[4]++;
            return night;
        }

        @Override
        public boolean jobFinished() {
            asked[5]++;
            return finished;
        }

        @Override
        public boolean canDo(OrderAct act) {
            abilities++;
            return able.contains(act);
        }
    }

    private OrderRule at(long now, OrderRule... rules) {
        return engine.decide(new OrderList(List.of(rules)), facts, now, MIN);
    }

    @Test
    void theFirstRuleThatAppliesWins() {
        assertEquals(MINE, at(0, CHARGE, GUARD, MINE, FOLLOW));
        facts.battery = 20;
        facts.enemy = true;
        engine.reset();
        assertEquals(CHARGE, at(0, CHARGE, GUARD, MINE));
        engine.reset();
        assertEquals(GUARD, at(0, GUARD, CHARGE, MINE), "the order of the list decides");
        assertEquals(GUARD, engine.running());
    }

    @Test
    void aRuleItCannotDoIsSkipped() {
        facts.able.remove(OrderAct.MINE);
        assertEquals(FOLLOW, at(0, MINE, FOLLOW));
        facts.able.remove(OrderAct.FOLLOW);
        engine.reset();
        assertNull(at(0, MINE, FOLLOW), "nothing left: its own mode");
    }

    @Test
    void aRunningRuleItCanNoLongerDoIsLeftAtOnce() {
        assertEquals(MINE, at(0, MINE, FOLLOW));
        facts.able.remove(OrderAct.MINE);
        assertEquals(FOLLOW, at(20, MINE, FOLLOW), "no waiting for the minimum time");
    }

    @Test
    void noRulesOrNoneThatAppliesMeansNoOrder() {
        assertNull(at(0));
        assertNull(at(20, CHARGE, GUARD, UNLOAD));
        assertNull(engine.running());
    }

    @Test
    void everyConditionReadsItsOwnFact() {
        for (OrderWhen when : OrderWhen.values()) {
            Facts own = new Facts();
            OrderList list = new OrderList(List.of(new OrderRule(when, 50, OrderAct.FOLLOW)));
            boolean before = new OrderEngine().decide(list, own, 0, MIN) != null;
            assertEquals(when == OrderWhen.ALWAYS || when == OrderWhen.DAYTIME, before, when.id());
            own.battery = 49;
            own.full = own.hurt = own.enemy = own.night = own.finished = true;
            boolean after = new OrderEngine().decide(list, own, 0, MIN) != null;
            assertEquals(when != OrderWhen.DAYTIME, after, when.id());
        }
    }

    @Test
    void aBatteryRuleStartsBelowItsValueNotAtIt() {
        facts.battery = 30;
        assertEquals(MINE, at(0, CHARGE, MINE));
        facts.battery = 29;
        assertEquals(CHARGE, at(1_000, CHARGE, MINE));
    }

    @Test
    void sentHomeItChargesUpBeforeItGoesBackToWork() {
        facts.battery = 29;
        assertEquals(CHARGE, at(0, CHARGE, MINE));
        long now = 0;
        for (int battery = 30; battery < 95; battery++) {
            facts.battery = battery;
            now += 1_000;
            assertEquals(CHARGE, at(now, CHARGE, MINE), "still charging at " + battery);
        }
        facts.battery = 95;
        assertEquals(MINE, at(now + 1_000, CHARGE, MINE));
        facts.battery = 94;
        assertEquals(MINE, at(now + 2_000, CHARGE, MINE), "and does not turn straight round");
    }

    @Test
    void aBatteryThatHoversAtTheValueDoesNotFlipTheOrder() {
        facts.battery = 31;
        OrderRule last = at(0, REST, MINE);
        int changes = 0;
        for (int i = 1; i <= 500; i++) {
            facts.battery = i % 2 == 0 ? 31 : 29;
            OrderRule next = at(i * 20L, REST, MINE);
            changes += next.equals(last) ? 0 : 1;
            last = next;
        }
        assertEquals(1, changes, "into the rule once, and it stays there");
        facts.battery = 40;
        assertEquals(MINE, at(20_000, REST, MINE), "ten points above the value it lets go");
    }

    @Test
    void theHighestValueStillLetsGoOnAFullBattery() {
        OrderRule rest = new OrderRule(OrderWhen.BATTERY_BELOW, 90, OrderAct.STAY);
        OrderRule home = new OrderRule(OrderWhen.BATTERY_BELOW, 90, OrderAct.GO_HOME);
        for (OrderRule rule : List.of(rest, home)) {
            engine.reset();
            facts.battery = 80;
            assertEquals(rule, at(0, rule, MINE));
            facts.battery = 100;
            assertEquals(MINE, at(1_000, rule, MINE));
        }
    }

    @Test
    void aRuleRunsForItsMinimumTime() {
        facts.full = true;
        assertEquals(UNLOAD, at(1_000, UNLOAD, MINE));
        facts.full = false;
        assertEquals(UNLOAD, at(1_000 + MIN - 1, UNLOAD, MINE));
        assertEquals(MINE, at(1_000 + MIN, UNLOAD, MINE));
        facts.full = true;
        assertEquals(MINE, at(1_000 + 2 * MIN - 1, UNLOAD, MINE), "each new rule starts its own time");
        assertEquals(UNLOAD, at(1_000 + 2 * MIN, UNLOAD, MINE));
    }

    @Test
    void theMinimumTimeAlsoHoldsWhenNoOtherRuleApplies() {
        facts.enemy = true;
        assertEquals(GUARD, at(0, GUARD));
        facts.enemy = false;
        assertEquals(GUARD, at(MIN - 1, GUARD), "the enemy stepped back for a moment");
        assertNull(at(MIN, GUARD));
    }

    @Test
    void aFactThatFlickersEverySecondChangesTheOrderAtMostOncePerMinimumTime() {
        OrderRule last = null;
        long lastChange = Long.MIN_VALUE / 2;
        for (long now = 0; now < 20_000; now += 20) {
            facts.full = now / 20 % 2 == 0;
            OrderRule next = at(now, UNLOAD, MINE);
            if (!next.equals(last)) {
                assertTrue(now - lastChange >= MIN, "changed after " + (now - lastChange) + " ticks");
                last = next;
                lastChange = now;
            }
        }
    }

    @Test
    void anUrgentRuleTakesOverAtOnce() {
        assertEquals(MINE, at(0, GUARD, MINE));
        facts.enemy = true;
        assertEquals(GUARD, at(1, GUARD, MINE));
        engine.reset();
        OrderRule help = new OrderRule(OrderWhen.OWNER_HURT, 0, OrderAct.FOLLOW);
        assertEquals(MINE, at(0, help, MINE));
        facts.hurt = true;
        assertEquals(help, at(1, help, MINE));
    }

    @Test
    void anUrgentRuleBelowTheRunningOneWaitsItsTurn() {
        facts.battery = 10;
        facts.enemy = true;
        assertEquals(CHARGE, at(0, CHARGE, GUARD, MINE));
        assertEquals(CHARGE, at(5_000, CHARGE, GUARD, MINE), "the list is read from the top");
    }

    @Test
    void anEditedListTakesEffectAtOnceWhenTheRunningRuleIsGone() {
        assertEquals(MINE, at(0, MINE));
        assertEquals(FOLLOW, at(1, FOLLOW), "the removed rule is not kept for its minimum time");
        assertNull(at(2), "nor when the whole list is cleared");
    }

    @Test
    void aPausedOrderIsSkippedUntilItsTime() {
        assertEquals(MINE, at(0, MINE, FOLLOW));
        engine.pause(OrderAct.MINE, 600);
        assertEquals(FOLLOW, at(1, MINE, FOLLOW));
        assertEquals(FOLLOW, at(599, MINE, FOLLOW));
        assertEquals(MINE, at(600, MINE, FOLLOW));
        engine.pause(OrderAct.MINE, 10_000);
        engine.reset();
        assertNull(engine.running());
        assertEquals(MINE, at(601, MINE, FOLLOW), "a new Go forgets the pause");
    }

    @Test
    void aClockThatGoesBackDoesNotFreezeTheOrder() {
        facts.full = true;
        assertEquals(UNLOAD, at(1_000_000, UNLOAD, MINE));
        facts.full = false;
        assertEquals(MINE, at(5, UNLOAD, MINE));
    }

    @Test
    void aPassRunsAtMostOnceASecond() {
        assertTrue(OrderEngine.due(Long.MIN_VALUE, 0), "the first one at once");
        assertFalse(OrderEngine.due(100, 100));
        assertFalse(OrderEngine.due(100, 119));
        assertTrue(OrderEngine.due(100, 120));
        assertTrue(OrderEngine.due(100, 5), "the clock went back");
        long last = Long.MIN_VALUE;
        int passes = 0;
        for (long now = 0; now < 20 * 60; now++) {
            if (OrderEngine.due(last, now)) {
                last = now;
                passes++;
            }
        }
        assertEquals(60, passes, "one minute of ticks");
    }

    @Test
    void onlyTheFactsThatMatterAreAsked() {
        at(0, CHARGE, UNLOAD, MINE);
        assertEquals(0, facts.asked[3], "no enemy rule, no mob scan");
        engine.reset();
        at(0, MINE, GUARD);
        assertEquals(0, facts.asked[3], "a rule above already won");
    }

    @Test
    void aHundredCompanionsWithEightRulesAskEachFactAtMostOncePerPass() {
        List<OrderRule> rules = new ArrayList<>();
        // Eight rules that ask, with every fact but the last asked by two of them; the acts are ones nobody can do.
        for (OrderWhen when : List.of(OrderWhen.ENEMY_NEAR, OrderWhen.OWNER_HURT, OrderWhen.ENEMY_NEAR,
                OrderWhen.BATTERY_BELOW, OrderWhen.OWNER_HURT, OrderWhen.CARGO_FULL, OrderWhen.BATTERY_BELOW,
                OrderWhen.ALWAYS)) {
            rules.add(new OrderRule(when, 50, OrderAct.GUARD));
        }
        OrderList list = new OrderList(rules);
        int companions = 100;
        int passes = 1_000;
        facts.battery = 5;
        facts.enemy = facts.hurt = facts.full = true;
        facts.able.clear();
        List<OrderEngine> engines = new ArrayList<>();
        for (int i = 0; i < companions; i++) {
            engines.add(new OrderEngine());
        }
        // The counts are the budget; the time bound only catches a hang.
        Assertions.assertTimeout(Duration.ofMinutes(1), () -> {
            for (int pass = 0; pass < passes; pass++) {
                for (OrderEngine each : engines) {
                    each.decide(list, facts, pass * 20L, MIN);
                }
            }
        });
        int most = companions * passes;
        for (int asked : facts.asked) {
            assertTrue(asked <= most, asked + " questions for " + most + " passes");
        }
        assertEquals(most, facts.asked[3], "two enemy rules, one mob scan");
        assertTrue(facts.abilities <= (long) most * (rules.size() + 1), "at most one check per rule and the running one");
    }
}
