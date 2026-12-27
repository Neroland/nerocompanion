package za.co.neroland.nerocompanion.squad;

import java.util.Locale;

import com.mojang.serialization.Codec;

/** The colours a squad may have. New entries go at the end (the ordinal is sent over the network). */
public enum SquadColour {
    CYAN(0x37D6E6), AMBER(0xFFB52E), GREEN(0x5BE37A), VIOLET(0xA98BFF), RED(0xFF5F57), BLUE(0x4F9BFF), PINK(0xFF8AD0),
    WHITE(0xEAF2F7);

    public static final Codec<SquadColour> CODEC = Codec.STRING.xmap(SquadColour::byId, SquadColour::id);

    private final int rgb;

    SquadColour(int rgb) {
        this.rgb = rgb;
    }

    /** The colour without alpha. */
    public int rgb() {
        return this.rgb;
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public String langKey() {
        return "squad.nerocompanion.colour." + this.id();
    }

    public static SquadColour byId(String id) {
        for (SquadColour each : values()) {
            if (each.id().equals(id)) {
                return each;
            }
        }
        return CYAN;
    }

    public static SquadColour byOrdinal(int ordinal) {
        return values()[Math.floorMod(ordinal, values().length)];
    }
}
