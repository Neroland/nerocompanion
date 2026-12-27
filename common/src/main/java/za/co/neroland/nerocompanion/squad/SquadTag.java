package za.co.neroland.nerocompanion.squad;

import za.co.neroland.nerocompanion.entity.CompanionEntity;

/**
 * The squad a HUD entry belongs to, packed into one number (pure but for {@link #of}): the squad's id, callsign,
 * colour and state. {@link #NONE} means "in no squad".
 */
public final class SquadTag {

    public static final int NONE = -1;

    private SquadTag() {
    }

    public static int pack(int id, Callsign callsign, SquadColour colour, SquadState state) {
        return (id & 0xFF) << 16 | callsign.ordinal() << 8 | colour.ordinal() << 4 | state.ordinal();
    }

    /** The same squad has the same key, whatever its name and state. */
    public static int key(int tag) {
        return tag < 0 ? NONE : tag >> 16;
    }

    public static Callsign callsign(int tag) {
        return Callsign.byOrdinal(tag >> 8 & 0xFF);
    }

    public static SquadColour colour(int tag) {
        return SquadColour.byOrdinal(tag >> 4 & 0xF);
    }

    public static SquadState state(int tag) {
        return SquadState.byOrdinal(tag & 0xF);
    }

    public static int of(CompanionEntity companion) {
        return Squads.of(companion).map(squad -> pack(squad.id(), squad.callsign(), squad.colour(), squad.state()))
                .orElse(NONE);
    }
}
