package za.co.neroland.nerocompanion.squad;

import org.jetbrains.annotations.Nullable;

/**
 * Picks the rule a companion follows: the first in the list that applies and that it can do. Pure, session-only, one
 * instance per companion.
 *
 * <p>Two things keep companions from flipping between rules. A battery rule that is running lets go only once the
 * battery is {@value #BATTERY_MARGIN} points above its value ({@value #CHARGED} percent when it sent the companion home
 * to charge). And a rule that runs keeps running for a minimum time, unless an {@link OrderWhen#urgent() urgent} rule
 * above it applies, or it can no longer be done.
 */
public final class OrderEngine {

    /** The shortest time between two passes over one companion's rules. */
    static final int PASS_TICKS = 20;
    static final int BATTERY_MARGIN = 10;
    static final int CHARGED = 95;

    @Nullable
    private OrderRule running;
    private long since;
    @Nullable
    private OrderAct paused;
    private long pausedUntil;

    /** Whether a pass is due: none ran yet ({@link Long#MIN_VALUE}), a second has gone by, or the clock went back. */
    static boolean due(long lastPass, long now) {
        return lastPass == Long.MIN_VALUE || now < lastPass || now - lastPass >= PASS_TICKS;
    }

    /** The rule being followed, or null when none applies. */
    @Nullable
    public OrderRule running() {
        return this.running;
    }

    /** Forgets everything (the squad stood down, or its companion left it). */
    public void reset() {
        this.running = null;
        this.since = 0L;
        this.paused = null;
        this.pausedUntil = 0L;
    }

    /** The companion could not get on with {@code act}: rules with it are skipped until {@code until}. */
    public void pause(OrderAct act, long until) {
        this.paused = act;
        this.pausedUntil = until;
    }

    /**
     * One pass, at most once a second per companion.
     *
     * @param minTicks how long a rule runs at least before a rule that is not urgent may replace it
     * @return the rule to follow, or null for "no rule applies: do your own thing"
     */
    @Nullable
    public OrderRule decide(OrderList orders, OrderFacts facts, long now, long minTicks) {
        Asked asked = new Asked(facts);
        OrderRule winner = null;
        for (OrderRule rule : orders.rules()) {
            if (this.applies(rule, asked) && this.possible(rule.act(), facts, now)) {
                winner = rule;
                break;
            }
        }
        if (winner == null ? this.running == null : winner.equals(this.running)) {
            return this.running;
        }
        if (this.running != null && now - this.since < minTicks && now >= this.since
                && !(winner != null && winner.when().urgent())
                && orders.rules().contains(this.running) && this.possible(this.running.act(), facts, now)) {
            return this.running;
        }
        this.running = winner;
        this.since = now;
        return winner;
    }

    private boolean possible(OrderAct act, OrderFacts facts, long now) {
        return !(act == this.paused && now < this.pausedUntil) && facts.canDo(act);
    }

    private boolean applies(OrderRule rule, Asked facts) {
        return switch (rule.when()) {
            case ALWAYS -> true;
            case BATTERY_BELOW -> facts.battery() < this.release(rule);
            case CARGO_FULL -> facts.cargoFull();
            case OWNER_HURT -> facts.ownerHurt();
            case ENEMY_NEAR -> facts.enemyNear();
            case DAYTIME -> !facts.night();
            case NIGHT -> facts.night();
            case JOB_FINISHED -> facts.jobFinished();
        };
    }

    /** The battery percent below which {@code rule} applies: its value, or the higher release point while it runs. */
    private int release(OrderRule rule) {
        if (!rule.equals(this.running)) {
            return rule.value();
        }
        return rule.act() == OrderAct.GO_HOME ? CHARGED : Math.min(100, rule.value() + BATTERY_MARGIN);
    }

    /** Asks each fact at most once per pass. */
    private static final class Asked {
        private final OrderFacts facts;
        private int battery = -1;
        private final Boolean[] seen = new Boolean[OrderWhen.values().length];

        Asked(OrderFacts facts) {
            this.facts = facts;
        }

        int battery() {
            if (this.battery < 0) {
                this.battery = Math.max(0, this.facts.batteryPercent());
            }
            return this.battery;
        }

        private boolean once(OrderWhen key, java.util.function.BooleanSupplier ask) {
            Boolean known = this.seen[key.ordinal()];
            if (known == null) {
                known = ask.getAsBoolean();
                this.seen[key.ordinal()] = known;
            }
            return known;
        }

        boolean cargoFull() {
            return this.once(OrderWhen.CARGO_FULL, this.facts::cargoFull);
        }

        boolean ownerHurt() {
            return this.once(OrderWhen.OWNER_HURT, this.facts::ownerHurt);
        }

        boolean enemyNear() {
            return this.once(OrderWhen.ENEMY_NEAR, this.facts::enemyNear);
        }

        boolean night() {
            return this.once(OrderWhen.NIGHT, this.facts::night);
        }

        boolean jobFinished() {
            return this.once(OrderWhen.JOB_FINISHED, this.facts::jobFinished);
        }
    }
}
