package za.co.neroland.nerocompanion.map;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import za.co.neroland.nerocompanion.NeroCompanionCommon;
import za.co.neroland.nerocompanion.entity.CompanionRecord;
import za.co.neroland.nerocompanion.entity.HomePos;
import za.co.neroland.nerocompanion.link.CompanionLinkModule;
import za.co.neroland.nerocompanion.recovery.LedgerEntry;
import za.co.neroland.nerocompanion.recovery.LedgerEntry.State;
import za.co.neroland.nerolandcore.map.MapBounds;
import za.co.neroland.nerolandcore.map.MapCard;
import za.co.neroland.nerolandcore.map.MapLabel;
import za.co.neroland.nerolandcore.map.MapLayerInfo;
import za.co.neroland.nerolandcore.map.MapLayerProvider;
import za.co.neroland.nerolandcore.map.MapLayerSink;
import za.co.neroland.nerolandcore.map.MapMarker;
import za.co.neroland.nerolandcore.map.MapRange;
import za.co.neroland.nerolandcore.map.MapScope;
import za.co.neroland.nerolandcore.map.MapViewer;

/**
 * Two {@link MapScope#OWNER} layers over the viewer's own Recovery Ledger entries, re-checked against the stored
 * owner exactly as the link module does (the link's rule is package-private, so it is re-implemented here and a
 * parity test keeps the two in step):
 *
 * <ul>
 *   <li>{@code companions}: a LIVE companion at its loaded entity's position, or at its last-known spot while
 *       unloaded; a LOST companion at its last-known spot (the reason this layer exists). Parked companions are on
 *       the Bay layer; a companion in a Capsule has no position.</li>
 *   <li>{@code home_bays}: the same Bays the link's {@code bay} section lists (where the viewer's companions are
 *       parked, plus homes that are Bays), numbered the same way.</li>
 * </ul>
 *
 * <p><b>Core 1.27.0 answers (0.11.0).</b> Each companion marker carries a {@link MapCard} on the link module's
 * {@code roster} section narrowed to that one companion by its {@code companion} parameter (the id the roster already
 * gives its owner), with no actions: the module's only action, {@code companion}, takes an op and a companion id, so it
 * is not a parameterless action a card may offer. {@link #ranges}: the battery range of the viewer's own active
 * companion with the lowest charge in the viewer's dimension ({@link BatteryReach}), with the viewer's own chargers
 * (the Bays and Charging Pads their companions call home or are parked in, from the Recovery Ledger) as safe points.
 * Located alerts are raised by {@link CompanionMapAlerts}.
 *
 * <p>A companion's name is the owner's own text and appears only on the owner's own marker. Marker ids are the
 * companion id or the Bay's block position; neither names a player. Positions are read on each query, never kept.
 */
public final class CompanionMapLayerProvider implements MapLayerProvider {

    private static final List<MapLayerInfo> LAYERS = List.of(
            MapLayerInfo.of(CompanionMapLayers.COMPANIONS, "map.layer.nerocompanion.companions",
                    CompanionMapLayers.ICON_COMPANION, MapScope.OWNER),
            MapLayerInfo.of(CompanionMapLayers.HOME_BAYS, "map.layer.nerocompanion.home_bays",
                    CompanionMapLayers.ICON_BAY, MapScope.OWNER));

    private final CompanionMapSource source;

    public CompanionMapLayerProvider(CompanionMapSource source) {
        this.source = source;
    }

    @Override
    public String modId() {
        return NeroCompanionCommon.MOD_ID;
    }

    @Override
    public List<MapLayerInfo> layers() {
        return LAYERS;
    }

    private record Placed(MapMarker.Builder marker, BlockPos pos) { }

    @Override
    public void query(MapViewer viewer, ResourceKey<Level> dimension, MapBounds bounds, MapLayerSink sink) {
        if (viewer == null || dimension == null || bounds == null) return;
        List<LedgerEntry> entries = own(source.entriesOf(viewer), viewer.id());
        if (entries.isEmpty()) return;
        Identifier dim = dimension.identifier();
        int originX = viewer.position().map(BlockPos::getX).orElse(bounds.centreX());
        int originZ = viewer.position().map(BlockPos::getZ).orElse(bounds.centreZ());

        if (!sink.isFull(CompanionMapLayers.COMPANIONS)) {
            List<Placed> companions = new ArrayList<>();
            for (LedgerEntry entry : entries) {
                Placed placed = companion(viewer, entry, dimension, dim, bounds);
                if (placed != null) companions.add(placed);
            }
            emit(companions, CompanionMapLayers.COMPANIONS, originX, originZ, sink);
        }

        if (!sink.isFull(CompanionMapLayers.HOME_BAYS)) {
            List<HomePos> bays = bays(viewer, entries);
            List<Placed> placed = new ArrayList<>();
            for (int i = 0; i < bays.size(); i++) {
                HomePos bay = bays.get(i);
                if (!bay.dimension().equals(dim) || !bounds.contains(bay.pos().getX(), bay.pos().getZ())) continue;
                int parked = 0;
                for (LedgerEntry entry : entries) {
                    if (entry.is(State.PARKED) && entry.bay().filter(bay::equals).isPresent()) parked++;
                }
                placed.add(new Placed(MapMarker.builder(bayId(bay), CompanionMapLayers.HOME_BAYS, dimension, bay.pos())
                        .label(MapLabel.translatable("map.nerocompanion.home_bay", Integer.toString(i + 1)))
                        .detail(MapLabel.translatable("map.nerocompanion.home_bay.parked", Integer.toString(parked))),
                        bay.pos()));
            }
            emit(placed, CompanionMapLayers.HOME_BAYS, originX, originZ, sink);
        }
    }

    private Placed companion(MapViewer viewer, LedgerEntry entry, ResourceKey<Level> dimension, Identifier dim,
            MapBounds bounds) {
        boolean lost = entry.is(State.LOST);
        if (!lost && !entry.is(State.LIVE)) return null;
        Optional<HomePos> live = lost ? Optional.empty() : source.liveAt(viewer, entry);
        Optional<HomePos> at = live.isPresent() ? live : entry.lastKnown();
        if (at.isEmpty() || !at.get().dimension().equals(dim)) return null;
        BlockPos pos = at.get().pos();
        if (!bounds.contains(pos.getX(), pos.getZ())) return null;
        CompanionRecord record = entry.snapshot();
        MapMarker.Builder marker = MapMarker.builder(companionId(entry), CompanionMapLayers.COMPANIONS, dimension, pos)
                .label(name(record))
                .card(companionCard(entry));
        if (lost) {
            marker.icon(CompanionMapLayers.ICON_LOST).detail(MapLabel.translatable("map.nerocompanion.companion.lost"));
        } else if (live.isEmpty()) {
            marker.detail(MapLabel.translatable("map.nerocompanion.companion.last_seen"));
        }
        return new Placed(marker, pos);
    }

    private static void emit(List<Placed> placed, Identifier layer, int x, int z, MapLayerSink sink) {
        placed.sort(Comparator.comparingLong(p -> distanceSq(p.pos(), x, z)));
        for (Placed p : placed) {
            if (sink.isFull(layer)) return;
            sink.marker(p.marker().build());
        }
    }

    /** The viewer's entries, re-checked against the stored owner (never trust a source to have scoped). */
    static List<LedgerEntry> own(List<LedgerEntry> entries, UUID viewer) {
        List<LedgerEntry> out = new ArrayList<>();
        for (LedgerEntry entry : entries) {
            if (viewer.equals(entry.owner())) out.add(entry);
        }
        return out;
    }

    /**
     * The viewer's Bays in the link module's order: Bays they have companions parked in, then homes that are Bays,
     * sorted by dimension and position so the numbering matches the link's {@code bay} section.
     */
    List<HomePos> bays(MapViewer viewer, List<LedgerEntry> entries) {
        Set<HomePos> found = new LinkedHashSet<>();
        for (LedgerEntry entry : entries) {
            if (entry.is(State.PARKED) && entry.bay().isPresent()) found.add(entry.bay().get());
        }
        for (LedgerEntry entry : entries) {
            entry.snapshot().home().filter(h -> !found.contains(h) && source.isBay(viewer, h)).ifPresent(found::add);
        }
        List<HomePos> ordered = new ArrayList<>(found);
        ordered.sort(Comparator.comparing((HomePos p) -> p.dimension().toString())
                .thenComparingInt(p -> p.pos().getX()).thenComparingInt(p -> p.pos().getY())
                .thenComparingInt(p -> p.pos().getZ()));
        return ordered;
    }

    /** The owner's own name for the companion, else its type's lang key. */
    static MapLabel name(CompanionRecord record) {
        Optional<String> name = record.name().filter(n -> !n.isBlank());
        if (name.isPresent()) return MapLabel.literal(name.get());
        Identifier type = record.type();
        return MapLabel.translatable("entity." + type.getNamespace() + "." + type.getPath().replace('/', '.'));
    }

    /**
     * The card on one of the viewer's companion markers: the link module's {@code roster} section narrowed to this
     * companion (type, charge, mode, bond level). The parameter is the companion id the roster already gives its
     * owner; the roster answers only the requester's own companions, so another player's id shows an empty list.
     */
    public static MapCard companionCard(LedgerEntry entry) {
        return MapCard.of(CompanionLinkModule.MODULE_ID, CompanionLinkModule.SECTION_ROSTER)
                .withParam(CompanionLinkModule.PARAM_COMPANION, entry.companionId().toString());
    }

    // --- Core 1.27.0: the battery range (0.11.0) ------------------------------------------------

    @Override
    public List<MapRange> ranges(MapViewer viewer) {
        if (viewer == null || !viewer.online()) return List.of();
        ResourceKey<Level> here = viewer.dimension().orElse(null);
        BlockPos at = viewer.position().orElse(null);
        if (here == null || at == null) return List.of();
        Identifier dim = here.identifier();
        List<LedgerEntry> entries = own(source.entriesOf(viewer), viewer.id());
        List<BatteryReach.Candidate> candidates = new ArrayList<>();
        java.util.Map<String, CompanionMapSource.Battery> batteries = new java.util.HashMap<>();
        for (LedgerEntry entry : entries) {
            if (!entry.is(State.LIVE)) continue;
            Optional<CompanionMapSource.Battery> battery = source.battery(viewer, entry);
            if (battery.isEmpty() || !battery.get().at().dimension().equals(dim)) continue;
            CompanionMapSource.Battery b = battery.get();
            String key = entry.companionId().toString();
            batteries.put(key, b);
            candidates.add(new BatteryReach.Candidate(key, b.storedFe(), b.capacityFe(), b.drainPerSecond(),
                    BatteryReach.travelSpeed(b.speedAttribute())));
        }
        Optional<BatteryReach.Candidate> lowest = BatteryReach.lowest(candidates);
        if (lowest.isEmpty()) return List.of();
        BatteryReach.Candidate c = lowest.get();
        CompanionMapSource.Battery battery = batteries.get(c.key());
        int reach = BatteryReach.reachBlocks(c.storedFe(), c.drainPerSecond(), c.blocksPerSecond());
        int warn = BatteryReach.warnBlocks(c.capacityFe(), source.lowBatteryPercent(), c.drainPerSecond(),
                c.blocksPerSecond());
        List<MapRange.SafePoint> safe = BatteryReach.nearest(at.getX(), at.getZ(), chargers(viewer, entries, dim),
                BatteryReach.MAX_SAFE_POINTS);
        return List.of(new MapRange(CompanionMapLayers.BATTERY_RANGE, here, reach, warn,
                CompanionMapLayers.ICON_BATTERY, rangeLabel(battery.type()), 0, safe));
    }

    /**
     * The viewer's own chargers in {@code dim}: the Bays their companions are parked in and the Bays and Charging Pads
     * their companions call home. Chargers record no owner; the Recovery Ledger's owner UUID is what makes them the
     * viewer's.
     */
    List<MapRange.SafePoint> chargers(MapViewer viewer, List<LedgerEntry> entries, Identifier dim) {
        Set<HomePos> found = new LinkedHashSet<>();
        for (LedgerEntry entry : entries) {
            if (entry.is(State.PARKED)) entry.bay().ifPresent(found::add);
        }
        for (LedgerEntry entry : entries) {
            entry.snapshot().home().filter(h -> !found.contains(h) && source.isCharger(viewer, h)).ifPresent(found::add);
        }
        List<MapRange.SafePoint> out = new ArrayList<>();
        for (HomePos charger : found) {
            if (charger.dimension().equals(dim)) {
                out.add(new MapRange.SafePoint(charger.pos().getX(), charger.pos().getZ()));
            }
        }
        return out;
    }

    /** "Carry Bot battery": a lang key per shipped type, the generic one for any other. Never the companion's name. */
    static MapLabel rangeLabel(Identifier type) {
        if (type != null && NeroCompanionCommon.MOD_ID.equals(type.getNamespace())
                && CompanionMapLayers.RANGE_TYPES.contains(type.getPath())) {
            return MapLabel.translatable("map.range.nerocompanion.battery." + type.getPath());
        }
        return MapLabel.translatable("map.range.nerocompanion.battery");
    }

    static String companionId(LedgerEntry entry) {
        return "companion/" + entry.companionId();
    }

    static String bayId(HomePos bay) {
        return "bay/" + bay.pos().getX() + "_" + bay.pos().getY() + "_" + bay.pos().getZ();
    }

    private static long distanceSq(BlockPos pos, int x, int z) {
        long dx = (long) pos.getX() - x;
        long dz = (long) pos.getZ() - z;
        return dx * dx + dz * dz;
    }
}
