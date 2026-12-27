package za.co.neroland.nerocompanion.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocompanion.entity.CompanionMode;
import za.co.neroland.nerocompanion.network.payload.Payloads;
import za.co.neroland.nerocompanion.squad.Callsign;
import za.co.neroland.nerocompanion.squad.SquadColour;
import za.co.neroland.nerocompanion.squad.SquadState;
import za.co.neroland.nerocompanion.squad.SquadTag;

/** The HUD strip shows one line per squad and one per companion in no squad. */
class CompanionHudLinesTest {

    private static Payloads.HudEntry entry(int squad) {
        return new Payloads.HudEntry(UUID.randomUUID(), Optional.empty(), "", CompanionMode.FOLLOW, 50, 0,
                Payloads.HudEntry.LOADED, 1, 0, squad);
    }

    private static int tag(int id, SquadState state) {
        return SquadTag.pack(id, Callsign.ORION, SquadColour.CYAN, state);
    }

    @Test
    void membersOfASquadShareALineAndTheRestKeepTheirOwn() {
        Payloads.HudEntry alone = entry(SquadTag.NONE);
        Payloads.HudEntry a1 = entry(tag(0, SquadState.GO));
        Payloads.HudEntry b1 = entry(tag(1, SquadState.GO));
        Payloads.HudEntry a2 = entry(tag(0, SquadState.GO));
        Payloads.HudEntry alsoAlone = entry(SquadTag.NONE);
        assertEquals(List.of(List.of(alone), List.of(a1, a2), List.of(b1), List.of(alsoAlone)),
                CompanionHud.lines(List.of(alone, a1, b1, a2, alsoAlone)));
        assertEquals(List.of(), CompanionHud.lines(List.of()));
    }

    @Test
    void aStateThatReachedOnlySomeEntriesDoesNotSplitTheSquad() {
        Payloads.HudEntry fresh = entry(tag(2, SquadState.HOLD));
        Payloads.HudEntry stale = entry(tag(2, SquadState.STANDBY));
        assertEquals(1, CompanionHud.lines(List.of(fresh, stale)).size());
    }
}
