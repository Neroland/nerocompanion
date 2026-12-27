package za.co.neroland.nerocompanion.squad;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * Every player's squads (pure; persisted by {@link SquadLedger}). A companion is in at most one squad of its owner.
 * Everything is keyed by the owner, so a companion that changes hands is no longer found under its old squad.
 */
public final class SquadBook {

    private final Map<UUID, List<Squad>> squads = new LinkedHashMap<>();
    private Runnable onChange = () -> { };

    public SquadBook(Map<UUID, List<Squad>> stored) {
        stored.forEach((owner, list) -> {
            if (!list.isEmpty()) {
                this.squads.put(owner, new ArrayList<>(list));
            }
        });
    }

    public void onChange(Runnable listener) {
        this.onChange = listener;
    }

    /** Every owner's squads, for the codec. */
    public Map<UUID, List<Squad>> all() {
        Map<UUID, List<Squad>> copy = new LinkedHashMap<>();
        this.squads.forEach((owner, list) -> copy.put(owner, List.copyOf(list)));
        return copy;
    }

    public List<Squad> of(UUID owner) {
        List<Squad> list = this.squads.get(owner);
        return list == null ? List.of() : List.copyOf(list);
    }

    public Optional<Squad> squad(UUID owner, int id) {
        for (Squad squad : this.squads.getOrDefault(owner, List.of())) {
            if (squad.id() == id) {
                return Optional.of(squad);
            }
        }
        return Optional.empty();
    }

    /** The squad {@code owner} put {@code companion} in. */
    public Optional<Squad> squadOf(UUID owner, UUID companion) {
        for (Squad squad : this.squads.getOrDefault(owner, List.of())) {
            if (squad.members().contains(companion)) {
                return Optional.of(squad);
            }
        }
        return Optional.empty();
    }

    /** A new empty squad with the first callsign and colour the owner does not use yet; empty at {@code max} squads. */
    public Optional<Squad> create(UUID owner, int max) {
        List<Squad> list = this.squads.getOrDefault(owner, List.of());
        if (list.size() >= max) {
            return Optional.empty();
        }
        int id = 0;
        while (this.squad(owner, id).isPresent()) {
            id++;
        }
        Callsign callsign = Callsign.byOrdinal(id);
        for (Callsign each : Callsign.values()) {
            if (list.stream().noneMatch(squad -> squad.callsign() == each)) {
                callsign = each;
                break;
            }
        }
        SquadColour colour = SquadColour.byOrdinal(id);
        for (SquadColour each : SquadColour.values()) {
            if (list.stream().noneMatch(squad -> squad.colour() == each)) {
                colour = each;
                break;
            }
        }
        Squad fresh = new Squad(id, callsign, colour, SquadState.STANDBY, List.of(), OrderList.EMPTY);
        this.squads.computeIfAbsent(owner, key -> new ArrayList<>()).add(fresh);
        this.onChange.run();
        return Optional.of(fresh);
    }

    /** Applies {@code edit} to one squad. @return whether anything changed */
    public boolean update(UUID owner, int id, UnaryOperator<Squad> edit) {
        List<Squad> list = this.squads.get(owner);
        if (list == null) {
            return false;
        }
        for (int i = 0; i < list.size(); i++) {
            Squad squad = list.get(i);
            if (squad.id() == id) {
                Squad next = edit.apply(squad);
                if (next.equals(squad) || next.id() != id) {
                    return false;
                }
                list.set(i, next);
                this.onChange.run();
                return true;
            }
        }
        return false;
    }

    public boolean disband(UUID owner, int id) {
        List<Squad> list = this.squads.get(owner);
        if (list == null || !list.removeIf(squad -> squad.id() == id)) {
            return false;
        }
        if (list.isEmpty()) {
            this.squads.remove(owner);
        }
        this.onChange.run();
        return true;
    }

    /** Moves {@code companion} into squad {@code id}, out of any other squad of the same owner. */
    public boolean assign(UUID owner, int id, UUID companion) {
        Optional<Squad> target = this.squad(owner, id);
        if (target.isEmpty() || target.get().with(companion).equals(target.get())) {
            return false;
        }
        this.unassign(owner, companion);
        return this.update(owner, id, squad -> squad.with(companion));
    }

    public boolean unassign(UUID owner, UUID companion) {
        return this.squadOf(owner, companion).map(squad -> this.update(owner, squad.id(),
                each -> each.without(companion))).orElse(false);
    }

    /** Drops members that {@code owned} no longer knows as this owner's companions. */
    public void prune(UUID owner, Predicate<UUID> owned) {
        for (Squad squad : this.of(owner)) {
            this.update(owner, squad.id(), each -> each.withMembers(each.members().stream().filter(owned).toList()));
        }
    }

    /** Erasure and retention: every squad of {@code owner}. */
    public boolean forgetOwner(UUID owner) {
        if (this.squads.remove(owner) == null) {
            return false;
        }
        this.onChange.run();
        return true;
    }

    /** The owners with a squad (the retention sweep). */
    public List<UUID> owners() {
        return List.copyOf(this.squads.keySet());
    }
}
