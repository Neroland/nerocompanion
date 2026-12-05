package za.co.neroland.nerocompanion.map;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import za.co.neroland.nerocompanion.charge.ChargingPadBlockEntity;
import za.co.neroland.nerocompanion.charge.CompanionBayBlockEntity;
import za.co.neroland.nerocompanion.config.NeroCompanionConfig;
import za.co.neroland.nerocompanion.energy.CompanionEnergy;
import za.co.neroland.nerocompanion.entity.CompanionEntity;
import za.co.neroland.nerocompanion.entity.CompanionMode;
import za.co.neroland.nerocompanion.entity.HomePos;
import za.co.neroland.nerocompanion.entity.Locomotion;
import za.co.neroland.nerocompanion.network.ServerActions;
import za.co.neroland.nerocompanion.recovery.LedgerEntry;
import za.co.neroland.nerocompanion.recovery.Recovery;
import za.co.neroland.nerolandcore.map.MapViewer;

/**
 * What the map provider reads from the world: the viewer's own ledger entries, where a loaded companion stands,
 * whether a home is a Bay or a charger, and a loaded companion's battery. The server implementation makes the same lookups as the link module's live view
 * (ledger, companion index, entity index, loaded block entity) and never loads a chunk.
 */
public interface CompanionMapSource {

    /** The viewer's own Recovery Ledger entries (every state). */
    List<LedgerEntry> entriesOf(MapViewer viewer);

    /** Where a LIVE entry's companion stands, if it is loaded and still the entry owner's. */
    Optional<HomePos> liveAt(MapViewer viewer, LedgerEntry entry);

    /** Whether this home is a Companion Bay (an unloaded home reads as a Bay, as in the link module). */
    boolean isBay(MapViewer viewer, HomePos home);

    /**
     * A loaded, active companion's battery, for the battery range (0.11.0).
     *
     * @param at              where it stands
     * @param type            its type (entity type id)
     * @param storedFe        charge it carries
     * @param capacityFe      its battery size
     * @param drainPerSecond  FE a second for what it is doing now, after chips
     * @param speedAttribute  its live movement speed (flying speed for a drone), blocks a tick
     */
    record Battery(HomePos at, Identifier type, long storedFe, long capacityFe, long drainPerSecond,
            double speedAttribute) {
    }

    /**
     * The battery of a LIVE entry's companion, if it is loaded, still the entry owner's and active (deployed,
     * following or working: not asleep). Default: none.
     */
    default Optional<Battery> battery(MapViewer viewer, LedgerEntry entry) {
        return Optional.empty();
    }

    /** Whether this home is a charger (a Bay or a Charging Pad). Default: a Bay. */
    default boolean isCharger(MapViewer viewer, HomePos home) {
        return isBay(viewer, home);
    }

    /** The low-battery percent (the companion's own low-battery alert and return-home line). */
    default int lowBatteryPercent() {
        return CompanionEnergy.DEFAULT_LOW_PERCENT;
    }

    CompanionMapSource SERVER = new CompanionMapSource() {
        @Override
        public List<LedgerEntry> entriesOf(MapViewer viewer) {
            MinecraftServer server = viewer.server();
            return server == null ? List.of() : Recovery.book(server).entriesOf(viewer.id());
        }

        @Override
        public Optional<HomePos> liveAt(MapViewer viewer, LedgerEntry entry) {
            MinecraftServer server = viewer.server();
            if (server == null) return Optional.empty();
            CompanionEntity companion = ServerActions.find(server, entry.companionId());
            UUID owner = entry.owner();
            if (companion == null || companion.isInert() || !owner.equals(companion.ownerId())) return Optional.empty();
            return Optional.of(Recovery.at(companion));
        }

        @Override
        public Optional<Battery> battery(MapViewer viewer, LedgerEntry entry) {
            MinecraftServer server = viewer.server();
            if (server == null || !entry.is(LedgerEntry.State.LIVE)) return Optional.empty();
            CompanionEntity companion = ServerActions.find(server, entry.companionId());
            UUID owner = entry.owner();
            if (companion == null || companion.isInert() || !owner.equals(companion.ownerId())) return Optional.empty();
            CompanionMode effective = companion.effectiveMode();
            if (effective == CompanionMode.SLEEP) return Optional.empty();
            long[] drains = companion.drains();
            CompanionEnergy.Activity activity = CompanionEnergy.activityFor(effective, companion.isPerched(),
                    companion.isWorking());
            long drain = switch (activity) {
                case SLEEP -> 0L;
                case IDLE -> drains[0];
                case ACTIVE -> drains[1];
            };
            double speed = companion.locomotion() == Locomotion.FLYING
                    ? companion.getAttributeValue(Attributes.FLYING_SPEED)
                    : companion.getAttributeValue(Attributes.MOVEMENT_SPEED);
            return Optional.of(new Battery(Recovery.at(companion), companion.typeId(), companion.energy().stored(),
                    companion.energy().capacity(), drain, speed));
        }

        @Override
        public boolean isCharger(MapViewer viewer, HomePos home) {
            MinecraftServer server = viewer.server();
            if (server == null) return false;
            for (ServerLevel level : server.getAllLevels()) {
                if (!home.isIn(level)) continue;
                if (!level.isLoaded(home.pos())) return true;
                BlockEntity block = level.getBlockEntity(home.pos());
                return block instanceof CompanionBayBlockEntity || block instanceof ChargingPadBlockEntity;
            }
            return false;
        }

        @Override
        public int lowBatteryPercent() {
            return NeroCompanionConfig.limits().lowBatteryPercent();
        }

        @Override
        public boolean isBay(MapViewer viewer, HomePos home) {
            MinecraftServer server = viewer.server();
            if (server == null) return false;
            for (ServerLevel level : server.getAllLevels()) {
                if (!home.isIn(level)) continue;
                if (!level.isLoaded(home.pos())) return true;
                BlockEntity block = level.getBlockEntity(home.pos());
                return block instanceof CompanionBayBlockEntity;
            }
            return false;
        }
    };
}
