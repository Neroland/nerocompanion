package za.co.neroland.nerocompanion.squad.beacon;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerocompanion.config.NeroCompanionConfig;
import za.co.neroland.nerocompanion.entity.CompanionEntity;
import za.co.neroland.nerocompanion.scheduler.CompanionIndex;
import za.co.neroland.nerocompanion.scheduler.CompanionLimits;

/**
 * The loaded Squad Beacons of each dimension (session memory, filled by the block entities as chunks load and unload;
 * no beacon has an owner) and the two questions they answer: how many companions may be deployed here, and may this
 * one stay awake.
 */
public final class SquadBeacons {

    private static final Map<String, Set<BlockPos>> LOADED = new ConcurrentHashMap<>();

    private SquadBeacons() {
    }

    private static String key(Level level) {
        return level.dimension().identifier().toString();
    }

    static void loaded(ServerLevel level, BlockPos pos) {
        LOADED.computeIfAbsent(key(level), k -> ConcurrentHashMap.newKeySet()).add(pos.immutable());
    }

    static void unloaded(Level level, BlockPos pos) {
        Set<BlockPos> set = LOADED.get(key(level));
        if (set != null) {
            set.remove(pos);
        }
    }

    public static void serverStopped() {
        LOADED.clear();
    }

    /** Whether a loaded beacon reaches {@code at}. */
    public static boolean near(ServerLevel level, Vec3 at) {
        Set<BlockPos> set = LOADED.get(key(level));
        if (set == null || set.isEmpty()) {
            return false;
        }
        double range = NeroCompanionConfig.squads().beaconRange();
        for (BlockPos pos : set) {
            if (pos.distToCenterSqr(at) <= range * range) {
                return true;
            }
        }
        return false;
    }

    /** The caps for deploying at {@code pos}: a beacon in range raises the limit per player, never the region's. */
    public static CompanionLimits limitsAt(ServerLevel level, BlockPos pos) {
        CompanionLimits limits = NeroCompanionConfig.limits();
        return limits.withMaxPerPlayer(BeaconRules.limitAt(near(level, Vec3.atCenterOf(pos)),
                limits.maxCompanionsPerPlayer(), NeroCompanionConfig.squads().beaconLimit()));
    }

    /** Whether {@code companion} is one of its owner's extra companions and out of every beacon's range. */
    public static boolean needsBeacon(ServerLevel level, CompanionEntity companion, int limit) {
        UUID owner = companion.ownerId();
        UUID id = companion.companionId();
        if (owner == null || id == null) {
            return false;
        }
        List<UUID> out = CompanionIndex.forServer(level.getServer()).entitiesOf(owner);
        if (out.size() <= limit || near(level, companion.position())) {
            return false;
        }
        List<UUID> offBeacon = new ArrayList<>();
        for (UUID entityId : out) {
            CompanionEntity other = find(level, entityId);
            if (other != null && other.companionId() != null && other.level() instanceof ServerLevel there
                    && (other == companion || !near(there, other.position()))) {
                offBeacon.add(other.companionId());
            }
        }
        if (!offBeacon.contains(id)) {
            offBeacon.add(id);
        }
        return BeaconRules.sleeps(id, offBeacon, limit);
    }

    private static CompanionEntity find(ServerLevel level, UUID entityId) {
        for (ServerLevel each : level.getServer().getAllLevels()) {
            Entity entity = each.getEntity(entityId);
            if (entity instanceof CompanionEntity companion && !companion.isRemoved()) {
                return companion;
            }
        }
        return null;
    }
}
