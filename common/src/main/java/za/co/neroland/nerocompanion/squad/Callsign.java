package za.co.neroland.nerocompanion.squad;

import java.util.Locale;

import com.mojang.serialization.Codec;

/**
 * The names a squad may have. A fixed list, never free text: nothing a player types ends up in the squad store, on
 * another player's screen or in the companion app. New entries go at the end (the ordinal is sent over the network).
 */
public enum Callsign {
    ORION, VEGA, ATLAS, COMET, NOVA, PULSAR, QUASAR, ZENITH;

    public static final Codec<Callsign> CODEC = Codec.STRING.xmap(Callsign::byId, Callsign::id);

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public String langKey() {
        return "squad.nerocompanion.callsign." + this.id();
    }

    public static Callsign byId(String id) {
        for (Callsign each : values()) {
            if (each.id().equals(id)) {
                return each;
            }
        }
        return ORION;
    }

    public static Callsign byOrdinal(int ordinal) {
        return values()[Math.floorMod(ordinal, values().length)];
    }
}
