package za.co.neroland.nerocompanion.squad;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * One order: when {@code when} holds, do {@code act}. {@code value} is the battery percent of
 * {@link OrderWhen#BATTERY_BELOW} and 0 for every other condition. It never names a place or a player.
 */
public record OrderRule(OrderWhen when, int value, OrderAct act) {

    public static final int MIN_BATTERY = 10;
    public static final int MAX_BATTERY = 90;
    public static final int BATTERY_STEP = 10;
    public static final int DEFAULT_BATTERY = 30;

    private static final Codec<OrderWhen> WHEN = Codec.STRING.comapFlatMap(id -> OrderWhen.byId(id)
            .map(DataResult::success).orElseGet(() -> DataResult.error(() -> "unknown order condition")), OrderWhen::id);
    private static final Codec<OrderAct> ACT = Codec.STRING.comapFlatMap(id -> OrderAct.byId(id)
            .map(DataResult::success).orElseGet(() -> DataResult.error(() -> "unknown order")), OrderAct::id);

    public static final Codec<OrderRule> CODEC = RecordCodecBuilder.create(i -> i.group(
            WHEN.fieldOf("when").forGetter(OrderRule::when),
            Codec.INT.optionalFieldOf("value", 0).forGetter(OrderRule::value),
            ACT.fieldOf("do").forGetter(OrderRule::act)
    ).apply(i, OrderRule::new));

    /** What the "add rule" button makes. */
    public static final OrderRule NEW = new OrderRule(OrderWhen.ALWAYS, 0, OrderAct.FOLLOW);

    public OrderRule {
        value = when.hasValue() ? clampBattery(value) : 0;
    }

    private static int clampBattery(int value) {
        int bounded = Math.max(MIN_BATTERY, Math.min(MAX_BATTERY, value));
        return Math.round(bounded / (float) BATTERY_STEP) * BATTERY_STEP;
    }

    public OrderRule withWhen(OrderWhen next) {
        return new OrderRule(next, next.hasValue() && !this.when.hasValue() ? DEFAULT_BATTERY : this.value, this.act);
    }

    /** One battery step up or down, wrapping round at the ends; unchanged for a condition without a value. */
    public OrderRule stepValue(int direction) {
        if (!this.when.hasValue()) {
            return this;
        }
        int next = this.value + Integer.signum(direction) * BATTERY_STEP;
        return new OrderRule(this.when, next > MAX_BATTERY ? MIN_BATTERY : next < MIN_BATTERY ? MAX_BATTERY : next,
                this.act);
    }

    public OrderRule withAct(OrderAct next) {
        return new OrderRule(this.when, this.value, next);
    }
}
