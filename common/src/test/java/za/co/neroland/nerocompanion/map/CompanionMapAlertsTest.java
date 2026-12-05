package za.co.neroland.nerocompanion.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;
import za.co.neroland.nerocompanion.alert.AlertText;
import za.co.neroland.nerocompanion.entity.HomePos;
import za.co.neroland.nerolandcore.link.LinkAlert;
import za.co.neroland.nerolandcore.map.MapAlert;
import za.co.neroland.nerolandcore.map.MapAlerts;

/** Located companion alerts: who gets them, where, their ids, and that a clear removes the same id. */
class CompanionMapAlertsTest {

    private static final Identifier OVERWORLD = Identifier.fromNamespaceAndPath("minecraft", "overworld");
    private static final HomePos SPOT = new HomePos(OVERWORLD, new BlockPos(120, 70, -40));

    @Test
    void lostAndLowBatteryAreLocatedWarningsAtTheCompanion() {
        UUID companion = UUID.randomUUID();
        MapAlert lost = CompanionMapAlerts.alert(AlertText.Kind.LOST, companion, SPOT).orElseThrow();
        assertEquals(AlertText.id(AlertText.Kind.LOST, companion), lost.id());
        assertEquals(CompanionMapAlerts.MODULE_ID, lost.moduleId());
        assertEquals(LinkAlert.Severity.WARN, lost.severity());
        assertEquals(OVERWORLD, lost.dimension().identifier());
        assertEquals(120, lost.x());
        assertEquals(70, lost.y());
        assertEquals(-40, lost.z());
        assertEquals("map.alert.nerocompanion.lost", lost.label().text());
        assertTrue(lost.label().args().isEmpty(), "no name, no player");
        assertEquals(MapAlert.MAX_TTL, lost.ttlSeconds());

        MapAlert low = CompanionMapAlerts.alert(AlertText.Kind.LOW_BATTERY, companion, SPOT).orElseThrow();
        assertEquals("map.alert.nerocompanion.low_battery", low.label().text());
        assertTrue(!low.id().equals(lost.id()), "one alert per kind and companion");

        for (AlertText.Kind kind : List.of(AlertText.Kind.RECOVERED, AlertText.Kind.SALVAGE_HELD,
                AlertText.Kind.BOND_LEVEL)) {
            assertTrue(CompanionMapAlerts.alert(kind, companion, SPOT).isEmpty(), kind + " has no located alert");
        }
    }

    @Test
    void raisedForTheOwnerAndClearedWithTheSameId() {
        UUID owner = UUID.randomUUID();
        UUID companion = UUID.randomUUID();
        List<UUID> raisedFor = new ArrayList<>();
        List<String> raised = new ArrayList<>();
        List<String> cleared = new ArrayList<>();
        BiConsumer<UUID, MapAlert> onRaise = (player, alert) -> {
            raisedFor.add(player);
            raised.add(alert.id());
        };
        BiConsumer<UUID, MapAlerts.Cleared> onClear = (player, c) -> {
            assertEquals(owner, player);
            cleared.add(c.id());
        };
        MapAlerts.onAlert(onRaise);
        MapAlerts.onCleared(onClear);
        try {
            CompanionMapAlerts.lost(owner, companion, Optional.of(SPOT));
            CompanionMapAlerts.lost(owner, companion, Optional.empty());
            CompanionMapAlerts.found(owner, companion);
            CompanionMapAlerts.lowBattery(owner, companion, SPOT);
            CompanionMapAlerts.charged(owner, companion);
        } finally {
            MapAlerts.removeAlertListener(onRaise);
            MapAlerts.removeClearedListener(onClear);
        }
        assertEquals(List.of(owner, owner), raisedFor, "only the owner, and nothing without a last-known spot");
        assertEquals(List.of(AlertText.id(AlertText.Kind.LOST, companion),
                AlertText.id(AlertText.Kind.LOW_BATTERY, companion)), raised);
        assertEquals(raised, cleared);
    }
}
