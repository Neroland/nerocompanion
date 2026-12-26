package za.co.neroland.nerocompanion.squad;

import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;

import za.co.neroland.nerocompanion.carry.CargoOps;
import za.co.neroland.nerocompanion.config.NeroCompanionConfig;
import za.co.neroland.nerocompanion.entity.CompanionEntity;
import za.co.neroland.nerocompanion.entity.CompanionMode;
import za.co.neroland.nerocompanion.entity.types.CarryBotEntity;

/**
 * What the squad asks of one companion right now, laid over its own mode: the companion's saved mode is never changed,
 * so it goes back to it when the squad stands down. Session memory only.
 *
 * <p>The rules are looked at in the companion's scheduler pass, at most once a second, and only while it is awake. An
 * order given straight to the companion (screen, Remote, app) takes it off the squad's orders until the next Go or Hold.
 */
public final class SquadOrders {

    private static final double ENEMY_RANGE = 12.0D;
    private static final int HURT_TICKS = 100;
    /** How long a rule the companion could not get on with is left alone. */
    private static final int PAUSE_TICKS = 600;
    private static final int DARK = 4;

    private final CompanionEntity companion;
    private final OrderEngine engine = new OrderEngine();
    @Nullable
    private OrderAct act;
    private boolean released;
    private long lastPass = Long.MIN_VALUE;

    public SquadOrders(CompanionEntity companion) {
        this.companion = companion;
    }

    /** What the squad asks for, or null when the companion follows its own mode. */
    @Nullable
    public OrderAct act() {
        return this.act;
    }

    /** Whether the companion was given an order of its own and waits for the next Go. */
    public boolean released() {
        return this.released;
    }

    /** The owner gave this companion an order directly. */
    public void release() {
        this.released = true;
        this.set(null);
        this.engine.reset();
    }

    /** The squad got a new Go, Hold or Stand down. */
    public void rejoin() {
        this.released = false;
        this.engine.reset();
        this.lastPass = Long.MIN_VALUE;
        this.companion.requestEvaluation();
    }

    /** The running act cannot get on (its cargo has nowhere to go, its target cannot be reached): try others first. */
    public void giveUp() {
        if (this.act != null) {
            this.engine.pause(this.act, this.companion.level().getGameTime() + PAUSE_TICKS);
            this.lastPass = Long.MIN_VALUE;
            this.companion.requestEvaluation();
        }
    }

    /** The once-a-second pass. */
    public void evaluate(ServerLevel level, @Nullable ServerPlayer owner) {
        long now = level.getGameTime();
        if (!OrderEngine.due(this.lastPass, now)) {
            return;
        }
        this.lastPass = now;
        Optional<Squad> squad = this.released ? Optional.empty() : Squads.of(this.companion);
        SquadState state = squad.map(Squad::state).orElse(SquadState.STANDBY);
        switch (state) {
            case HOLD -> {
                this.engine.reset();
                this.set(OrderAct.STAY);
            }
            case GO -> {
                NeroCompanionConfig.Squads rules = NeroCompanionConfig.squads();
                OrderRule rule = this.engine.decide(squad.get().orders().limit(rules.maxRules()),
                        new Facts(level, owner), now, rules.minRuleTicks());
                this.set(rule == null ? null : rule.act());
                if (this.act == OrderAct.UNLOAD && this.companion instanceof CarryBotEntity carry) {
                    carry.requestDeposit();
                }
            }
            default -> {
                this.engine.reset();
                this.set(null);
            }
        }
    }

    private void set(@Nullable OrderAct next) {
        if (next != this.act) {
            this.act = next;
            this.companion.orderChanged();
        }
    }

    /** The world behind the rules' questions. */
    private final class Facts implements OrderFacts {

        private final CompanionEntity self = SquadOrders.this.companion;
        private final ServerLevel level;
        @Nullable
        private final ServerPlayer owner;

        Facts(ServerLevel level, @Nullable ServerPlayer owner) {
            this.level = level;
            this.owner = owner != null && owner.level() == level ? owner : null;
        }

        @Override
        public int batteryPercent() {
            return this.self.energy().percent();
        }

        @Override
        public boolean cargoFull() {
            return this.self.cargoSlots() > 0 && !CargoOps.hasFreeSlot(this.self.cargo());
        }

        @Override
        public boolean ownerHurt() {
            if (this.owner == null || !this.owner.isAlive()) {
                return false;
            }
            return this.owner.getHealth() <= this.owner.getMaxHealth() * 0.5F || this.owner.getLastHurtByMob() != null
                    && this.owner.tickCount - this.owner.getLastHurtByMobTimestamp() < HURT_TICKS;
        }

        @Override
        public boolean enemyNear() {
            AABB around = this.self.getBoundingBox().inflate(ENEMY_RANGE);
            return !this.level.getEntitiesOfClass(Mob.class, around, mob -> mob instanceof Enemy && mob.isAlive()
                    && !mob.isNoAi()).isEmpty();
        }

        @Override
        public boolean night() {
            return this.level.getSkyDarken() >= DARK;
        }

        @Override
        public boolean jobFinished() {
            return this.self.supportsMode(CompanionMode.MINE) && this.self.job().isNone();
        }

        @Override
        public boolean canDo(OrderAct act) {
            if (this.self.modeDenial(act.mode()) != null) {
                return false;
            }
            return switch (act) {
                case GO_HOME -> this.self.canGoHome();
                case MINE -> !this.self.job().isNone();
                case UNLOAD -> this.self instanceof CarryBotEntity && CargoOps.occupied(this.self.cargo()) > 0;
                default -> true;
            };
        }
    }
}
