package za.co.neroland.nerocompanion.squad.beacon;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import za.co.neroland.nerocompanion.config.NeroCompanionConfig;
import za.co.neroland.nerocompanion.entity.CompanionEntity;
import za.co.neroland.nerocompanion.registry.ModBlockEntities;

/** Keeps {@link SquadBeacons} in step with loaded chunks and lights the beacon while companions are in range. */
public class SquadBeaconBlockEntity extends BlockEntity {

    private static final int CHECK_TICKS = 40;

    public SquadBeaconBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SQUAD_BEACON.get(), pos, state);
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (level instanceof ServerLevel server) {
            SquadBeacons.loaded(server, this.worldPosition);
        }
    }

    /** Also called on chunk unload: only the session list is touched, never the world. */
    @Override
    public void setRemoved() {
        super.setRemoved();
        if (this.level instanceof ServerLevel) {
            SquadBeacons.unloaded(this.level, this.worldPosition);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SquadBeaconBlockEntity beacon) {
        if ((level.getGameTime() + pos.asLong()) % CHECK_TICKS != 0L) {
            return;
        }
        double range = NeroCompanionConfig.squads().beaconRange();
        boolean active = !level.getEntitiesOfClass(CompanionEntity.class, new AABB(pos).inflate(range),
                companion -> pos.distToCenterSqr(companion.position()) <= range * range).isEmpty();
        if (state.getValue(SquadBeaconBlock.ACTIVE) != active) {
            level.setBlock(pos, state.setValue(SquadBeaconBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
    }
}
