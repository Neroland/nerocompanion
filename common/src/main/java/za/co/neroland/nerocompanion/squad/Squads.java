package za.co.neroland.nerocompanion.squad;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import za.co.neroland.nerocompanion.config.NeroCompanionConfig;
import za.co.neroland.nerocompanion.entity.CompanionEntity;
import za.co.neroland.nerocompanion.network.ServerActions;
import za.co.neroland.nerocompanion.recovery.LedgerEntry;
import za.co.neroland.nerocompanion.data.RecoveryLedger;

/** The squads as the running server sees them: who is loaded, and squad-wide orders. Server thread only. */
public final class Squads {

    private Squads() {
    }

    /** The squad {@code companion}'s owner put it in; empty while squads are switched off. */
    public static Optional<Squad> of(CompanionEntity companion) {
        if (!(companion.level() instanceof ServerLevel level) || companion.ownerId() == null
                || companion.companionId() == null || !NeroCompanionConfig.squads().enabled()) {
            return Optional.empty();
        }
        return SquadLedger.book(level.getServer()).squadOf(companion.ownerId(), companion.companionId());
    }

    /** The members of {@code squad} that are loaded and still {@code owner}'s. */
    public static List<CompanionEntity> loaded(MinecraftServer server, UUID owner, Squad squad) {
        List<CompanionEntity> out = new ArrayList<>();
        for (UUID id : squad.members()) {
            CompanionEntity member = ServerActions.find(server, id);
            if (member != null && owner.equals(member.ownerId())) {
                out.add(member);
            }
        }
        return out;
    }

    /** The other members of {@code companion}'s squad in its level within {@code range} blocks, nearest first. */
    public static List<CompanionEntity> matesNear(CompanionEntity companion, double range) {
        Optional<Squad> squad = of(companion);
        if (squad.isEmpty() || squad.get().members().size() < 2
                || !(companion.level() instanceof ServerLevel level)) {
            return List.of();
        }
        List<CompanionEntity> mates = new ArrayList<>();
        for (CompanionEntity mate : loaded(level.getServer(), companion.ownerId(), squad.get())) {
            if (mate != companion && mate.level() == level && mate.isAlive() && !mate.isInert()
                    && mate.distanceToSqr(companion) <= range * range) {
                mates.add(mate);
            }
        }
        mates.sort(java.util.Comparator.comparingDouble(mate -> mate.distanceToSqr(companion)));
        return mates;
    }

    /** Whether the two are in the same squad. */
    public static boolean mates(@Nullable CompanionEntity one, @Nullable CompanionEntity other) {
        return one != null && other != null && one.ownerId() != null && one.ownerId().equals(other.ownerId())
                && of(one).map(squad -> squad.members().contains(other.companionId())).orElse(false);
    }

    /** Go, Hold or Stand down for the whole squad: members that were sent off on their own fall in again. */
    public static boolean setState(MinecraftServer server, UUID owner, int id, SquadState state) {
        SquadBook book = SquadLedger.book(server);
        if (book.squad(owner, id).isEmpty()) {
            return false;
        }
        book.update(owner, id, squad -> squad.withState(state));
        book.squad(owner, id).ifPresent(squad -> loaded(server, owner, squad).forEach(member ->
                member.squadOrders().rejoin()));
        return true;
    }

    /** Whether {@code owner} still owns {@code companion}, wherever it is (deployed, parked, in a Capsule or lost). */
    public static boolean owns(MinecraftServer server, UUID owner, UUID companion) {
        for (LedgerEntry entry : RecoveryLedger.book(server).entriesOf(owner)) {
            if (entry.companionId().equals(companion)) {
                return true;
            }
        }
        return false;
    }

    /** Forgets members that are no longer {@code owner}'s. */
    public static void prune(MinecraftServer server, UUID owner) {
        List<UUID> owned = RecoveryLedger.book(server).entriesOf(owner).stream().map(LedgerEntry::companionId).toList();
        SquadLedger.book(server).prune(owner, owned::contains);
    }
}
