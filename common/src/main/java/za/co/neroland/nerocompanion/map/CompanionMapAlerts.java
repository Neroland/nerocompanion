package za.co.neroland.nerocompanion.map;

import java.util.Optional;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import za.co.neroland.nerocompanion.NeroCompanionCommon;
import za.co.neroland.nerocompanion.alert.AlertText;
import za.co.neroland.nerocompanion.entity.HomePos;
import za.co.neroland.nerolandcore.link.LinkAlert;
import za.co.neroland.nerolandcore.map.MapAlert;
import za.co.neroland.nerolandcore.map.MapAlerts;
import za.co.neroland.nerolandcore.map.MapLabel;

/**
 * Located companion alerts for a map consumer (Core 1.27.0 {@link MapAlerts}, 0.11.0), beside the Core link alerts
 * {@code CompanionAlerts} raises:
 *
 * <ul>
 *   <li><b>Lost</b> (WARN): raised when a companion enters the Recovery Ledger as LOST (destroyed, or unseen long
 *       enough to count as stranded), at its last-known spot; cleared when it is found again, reclaimed, re-parked or
 *       forgotten.</li>
 *   <li><b>Low battery</b> (WARN): raised with the low-battery link alert, at the companion's spot then; cleared once
 *       its charge climbs back over the re-arm line, or when it leaves the world (recalled, parked, lost).</li>
 * </ul>
 *
 * <p><b>Who gets it.</b> Exactly the player the link alert goes to: the companion's recorded owner (owner UUID from
 * the entity or the ledger), never a nearby or nearest player. The position is the owner's own companion's, the same
 * spot the owner's own {@code companions} map layer already shows. The map alert is raised even when the owner opted
 * out of app pushes, because it is not a push: it lives only on the owner's in-game map. The stored link alert's body
 * still names no position (it is kept as text for the app).
 *
 * <p>Nothing is stored or logged: Core hands the alert to its listeners and forgets it. The id is the link alert's
 * (per kind and companion, no player id), so a raise replaces and a clear removes it. The label names the kind only,
 * never the companion's name. Every failure is swallowed: a map consumer is a nice-to-have.
 */
public final class CompanionMapAlerts {

    /** The module id the alerts carry (the link module's). */
    public static final String MODULE_ID = NeroCompanionCommon.MOD_ID;
    /** How long a consumer may show an alert, in seconds: Core's longest. */
    static final int TTL_SECONDS = MapAlert.MAX_TTL;

    private CompanionMapAlerts() {
    }

    /** The map alert id for {@code kind} about {@code companionId}: the link alert's id. Pure. */
    static String id(AlertText.Kind kind, UUID companionId) {
        return AlertText.id(kind, companionId);
    }

    /** The alert for {@code kind} at {@code at}, or empty for a kind that has no located alert. Pure. */
    static Optional<MapAlert> alert(AlertText.Kind kind, UUID companionId, HomePos at) {
        if (kind == null || companionId == null || at == null) {
            return Optional.empty();
        }
        String key = switch (kind) {
            case LOST -> "map.alert.nerocompanion.lost";
            case LOW_BATTERY -> "map.alert.nerocompanion.low_battery";
            case RECOVERED, SALVAGE_HELD, BOND_LEVEL -> null;
        };
        if (key == null) {
            return Optional.empty();
        }
        ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, at.dimension());
        BlockPos pos = at.pos();
        return Optional.of(MapAlert.of(id(kind, companionId), MODULE_ID, LinkAlert.Severity.WARN, dimension, pos,
                TTL_SECONDS).withLabel(MapLabel.translatable(key)));
    }

    /** The companion entered the ledger as LOST at {@code lastKnown}: raise for its owner. */
    public static void lost(UUID owner, UUID companionId, Optional<HomePos> lastKnown) {
        if (lastKnown == null || lastKnown.isEmpty()) {
            return;
        }
        raise(owner, AlertText.Kind.LOST, companionId, lastKnown.get());
    }

    /** The companion is back (found, reclaimed, parked or forgotten): clear its lost alert. */
    public static void found(UUID owner, UUID companionId) {
        clear(owner, AlertText.Kind.LOST, companionId);
    }

    /** The low-battery link alert fired for the companion at {@code at}: raise for its owner. */
    public static void lowBattery(UUID owner, UUID companionId, HomePos at) {
        raise(owner, AlertText.Kind.LOW_BATTERY, companionId, at);
    }

    /** Charged again, or left the world: clear its low-battery alert. */
    public static void charged(UUID owner, UUID companionId) {
        clear(owner, AlertText.Kind.LOW_BATTERY, companionId);
    }

    private static void raise(UUID owner, AlertText.Kind kind, UUID companionId, HomePos at) {
        if (owner == null || companionId == null) {
            return;
        }
        try {
            Optional<MapAlert> alert = alert(kind, companionId, at);
            if (alert.isPresent()) {
                MapAlerts.raise(owner, alert.get());
            }
        } catch (RuntimeException | LinkageError e) {
            NeroCompanionCommon.LOGGER.debug("[NeroCompanion] map alert skipped: {}", e.getClass().getSimpleName());
        }
    }

    private static void clear(UUID owner, AlertText.Kind kind, UUID companionId) {
        if (owner == null || companionId == null) {
            return;
        }
        try {
            MapAlerts.clear(owner, MODULE_ID, id(kind, companionId));
        } catch (RuntimeException | LinkageError e) {
            NeroCompanionCommon.LOGGER.debug("[NeroCompanion] map alert clear skipped: {}",
                    e.getClass().getSimpleName());
        }
    }
}
