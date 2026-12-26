package za.co.neroland.nerocompanion.squad;

import java.util.Locale;
import java.util.Optional;

import za.co.neroland.nerocompanion.entity.CompanionMode;

/**
 * The "do" half of an order rule: one of the modes a companion already has, some with a target. An act never adds a
 * power; a companion whose chassis and chips do not support the mode skips the rule. New entries go at the end (the
 * ordinal is sent over the network).
 */
public enum OrderAct {
    FOLLOW(CompanionMode.FOLLOW),
    /** Hold the spot the companion stands on. */
    STAY(CompanionMode.STAY),
    /** Go to the companion's home pad or Bay and charge there. */
    GO_HOME(CompanionMode.STAY),
    GUARD(CompanionMode.GUARD),
    /** Work on the companion's own marked mining area. */
    MINE(CompanionMode.MINE),
    /** Gather loose items around the owner. */
    CARRY(CompanionMode.CARRY),
    /** Take the cargo to the bound container, or to the owner when there is none. */
    UNLOAD(CompanionMode.CARRY),
    REPAIR(CompanionMode.REPAIR),
    SCOUT(CompanionMode.SCOUT),
    SLEEP(CompanionMode.SLEEP);

    private final CompanionMode mode;

    OrderAct(CompanionMode mode) {
        this.mode = mode;
    }

    /** The existing mode this act runs. */
    public CompanionMode mode() {
        return this.mode;
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public String langKey() {
        return "squad.nerocompanion.do." + this.id();
    }

    public static Optional<OrderAct> byId(String id) {
        for (OrderAct each : values()) {
            if (each.id().equals(id)) {
                return Optional.of(each);
            }
        }
        return Optional.empty();
    }

    public static OrderAct byOrdinal(int ordinal) {
        return values()[Math.floorMod(ordinal, values().length)];
    }
}
