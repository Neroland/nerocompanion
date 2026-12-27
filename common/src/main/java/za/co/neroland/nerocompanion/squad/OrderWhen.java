package za.co.neroland.nerocompanion.squad;

import java.util.Locale;
import java.util.Optional;

/** The "when" half of an order rule. New entries go at the end (the ordinal is sent over the network). */
public enum OrderWhen {
    ALWAYS(false),
    /** The battery is below the rule's value in percent. */
    BATTERY_BELOW(false),
    /** Every cargo slot is taken. */
    CARGO_FULL(false),
    /** The owner is near and was just hit, or is at half health or less. */
    OWNER_HURT(true),
    /** A hostile mob is close to the companion. */
    ENEMY_NEAR(true),
    DAYTIME(false),
    NIGHT(false),
    /** A companion that can mine has no mining job left. */
    JOB_FINISHED(false);

    private final boolean urgent;

    OrderWhen(boolean urgent) {
        this.urgent = urgent;
    }

    /** Urgent rules take over at once; the others wait until the running rule has had its minimum time. */
    public boolean urgent() {
        return this.urgent;
    }

    public boolean hasValue() {
        return this == BATTERY_BELOW;
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public String langKey() {
        return "squad.nerocompanion.when." + this.id();
    }

    public static Optional<OrderWhen> byId(String id) {
        for (OrderWhen each : values()) {
            if (each.id().equals(id)) {
                return Optional.of(each);
            }
        }
        return Optional.empty();
    }

    public static OrderWhen byOrdinal(int ordinal) {
        return values()[Math.floorMod(ordinal, values().length)];
    }
}
