package za.co.neroland.nerocompanion.squad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Who has which squads: the limit per player, one squad per companion, and one player's rows apart from another's. */
class SquadBookTest {

    private static final int MAX = 3;

    private final UUID owner = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();
    private final SquadBook book = new SquadBook(Map.of());
    private int changes;

    @BeforeEach
    void listen() {
        book.onChange(() -> changes++);
    }

    private int squad(UUID player) {
        return book.create(player, MAX).orElseThrow().id();
    }

    @Test
    void aPlayerHasAtMostTheConfiguredNumberOfSquads() {
        for (int i = 0; i < MAX; i++) {
            assertTrue(book.create(owner, MAX).isPresent());
        }
        assertEquals(3, changes);
        assertTrue(book.create(owner, MAX).isEmpty());
        assertEquals(3, book.of(owner).size());
        assertEquals(3, changes, "a refused squad saves nothing");
        assertTrue(book.create(other, MAX).isPresent(), "the limit is per player");
        assertTrue(book.create(owner, 5).isPresent(), "a server may allow more");
    }

    @Test
    void aNewSquadIsEmptyAndRestsUnderAFreeNameAndColour() {
        for (int i = 0; i < 8; i++) {
            Squad made = book.create(owner, 8).orElseThrow();
            assertEquals(SquadState.STANDBY, made.state());
            assertTrue(made.members().isEmpty() && made.orders().isEmpty());
        }
        Set<Object> unique = new HashSet<>();
        book.of(owner).forEach(each -> assertTrue(unique.add(each.id()) && unique.add(each.callsign())
                && unique.add(each.colour())));
        assertTrue(book.create(owner, 20).isPresent(), "more squads than names still works");
    }

    @Test
    void aDisbandedSquadMakesRoomAndItsIdIsNeverSharedByTwo() {
        int first = squad(owner);
        int second = squad(owner);
        squad(owner);
        assertTrue(book.disband(owner, second));
        assertFalse(book.disband(owner, second));
        assertFalse(book.disband(other, first), "nobody disbands another player's squad");
        squad(owner);
        assertEquals(3, book.of(owner).stream().map(Squad::id).distinct().count());
        List.copyOf(book.of(owner)).forEach(each -> book.disband(owner, each.id()));
        assertTrue(book.owners().isEmpty(), "no empty row is kept for a player without squads");
    }

    @Test
    void aCompanionIsInAtMostOneSquad() {
        int first = squad(owner);
        int second = squad(owner);
        UUID bot = UUID.randomUUID();
        assertTrue(book.assign(owner, first, bot));
        assertTrue(book.assign(owner, second, bot));
        assertEquals(second, book.squadOf(owner, bot).orElseThrow().id());
        assertTrue(book.squad(owner, first).orElseThrow().members().isEmpty());
        assertFalse(book.assign(owner, second, bot), "already there");
        assertEquals(List.of(bot), book.squad(owner, second).orElseThrow().members());
        assertTrue(book.unassign(owner, bot));
        assertFalse(book.unassign(owner, bot));
        assertTrue(book.squadOf(owner, bot).isEmpty());
    }

    @Test
    void aFullOrMissingSquadLeavesTheCompanionWhereItWas() {
        int home = squad(owner);
        int full = squad(owner);
        for (int i = 0; i < Squad.MAX_MEMBERS; i++) {
            assertTrue(book.assign(owner, full, UUID.randomUUID()));
        }
        UUID bot = UUID.randomUUID();
        assertTrue(book.assign(owner, home, bot));
        assertFalse(book.assign(owner, full, bot));
        assertFalse(book.assign(owner, 99, bot));
        assertFalse(book.assign(other, home, bot), "another player's squad");
        assertEquals(home, book.squadOf(owner, bot).orElseThrow().id());
        assertEquals(Squad.MAX_MEMBERS, book.squad(owner, full).orElseThrow().members().size());
    }

    @Test
    void updatesReportOnlyRealChanges() {
        int id = squad(owner);
        changes = 0;
        assertTrue(book.update(owner, id, each -> each.withState(SquadState.GO)));
        assertFalse(book.update(owner, id, each -> each.withState(SquadState.GO)));
        assertFalse(book.update(owner, 42, each -> each.withState(SquadState.HOLD)));
        assertFalse(book.update(other, id, each -> each.withState(SquadState.HOLD)));
        assertFalse(book.update(owner, id, each -> new Squad(7, each.callsign(), each.colour(), each.state(),
                each.members(), each.orders())), "an edit never changes the id");
        assertEquals(1, changes);
        assertEquals(SquadState.GO, book.squad(owner, id).orElseThrow().state());
    }

    @Test
    void companionsThatChangedHandsArePruned() {
        int first = squad(owner);
        int second = squad(owner);
        UUID kept = UUID.randomUUID();
        UUID traded = UUID.randomUUID();
        UUID lost = UUID.randomUUID();
        book.assign(owner, first, kept);
        book.assign(owner, first, traded);
        book.assign(owner, second, lost);
        assertTrue(book.squadOf(other, traded).isEmpty(), "the new owner does not inherit the squad");
        book.prune(owner, kept::equals);
        assertEquals(List.of(kept), book.squad(owner, first).orElseThrow().members());
        assertTrue(book.squad(owner, second).orElseThrow().members().isEmpty());
        changes = 0;
        book.prune(owner, kept::equals);
        assertEquals(0, changes, "nothing to prune, nothing to save");
    }

    @Test
    void forgettingAPlayerLeavesEveryoneElse() {
        UUID bot = UUID.randomUUID();
        squad(owner);
        squad(owner);
        book.assign(other, squad(other), bot);
        changes = 0;
        assertTrue(book.forgetOwner(owner));
        assertEquals(1, changes, "the store is saved");
        assertTrue(book.of(owner).isEmpty());
        assertEquals(List.of(other), book.owners());
        assertEquals(Set.of(other), book.all().keySet());
        assertTrue(book.squadOf(other, bot).isPresent());
        assertFalse(book.forgetOwner(owner));
        assertEquals(1, changes);
    }

    @Test
    void whatTheBookHandsOutCannotChangeIt() {
        squad(owner);
        List<Squad> before = book.of(owner);
        Map<UUID, List<Squad>> all = book.all();
        squad(owner);
        assertEquals(1, before.size());
        assertEquals(1, all.get(owner).size());
        all.clear();
        assertEquals(2, book.of(owner).size());
    }
}
