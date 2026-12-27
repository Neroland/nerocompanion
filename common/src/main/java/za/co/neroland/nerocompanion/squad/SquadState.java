package za.co.neroland.nerocompanion.squad;

import java.util.Locale;

import com.mojang.serialization.Codec;

/** What a squad as a whole is doing. */
public enum SquadState {
    /** Every member follows its own mode; the rules rest. */
    STANDBY,
    /** The rules run. */
    GO,
    /** Every member stays where it is. */
    HOLD;

    public static final Codec<SquadState> CODEC = Codec.STRING.xmap(SquadState::byId, SquadState::id);

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public String langKey() {
        return "squad.nerocompanion.state." + this.id();
    }

    public static SquadState byId(String id) {
        for (SquadState each : values()) {
            if (each.id().equals(id)) {
                return each;
            }
        }
        return STANDBY;
    }

    public static SquadState byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : STANDBY;
    }
}
