package za.co.neroland.nerocompanion.ai.repair;

import java.util.EnumSet;
import java.util.OptionalInt;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerocompanion.chip.ChipEffects;
import za.co.neroland.nerocompanion.energy.CompanionEnergy;
import za.co.neroland.nerocompanion.entity.CompanionEntity;
import za.co.neroland.nerocompanion.entity.type.CompanionType;
import za.co.neroland.nerocompanion.squad.Squads;

/**
 * REPAIR mode: every {@link RepairMath#SCAN_INTERVAL} ticks, while the online owner is within range in the same
 * dimension, pick the most-damaged repairable item among the owner's armour, off hand and hotbar and restore its
 * durability a few points a tick at {@link RepairMath#FE_PER_POINT} FE each, stopping at the
 * {@link RepairMath#RESERVE_PERCENT} % reserve. Only items that can take damage are touched; nothing is created,
 * moved or removed. Movement is left to the follow goal (this goal takes only LOOK), so the bot stays at the
 * owner's side while it works.
 */
public final class RepairGoal extends Goal {

    private final CompanionEntity bot;
    private int slot = -1;
    /** The squad mate being repaired; squad mates come before the owner's gear. */
    private CompanionEntity patient;
    private int nextScan;

    public RepairGoal(CompanionEntity bot, CompanionType type) {
        this.bot = bot;
        this.setFlags(EnumSet.of(Goal.Flag.LOOK));
    }

    private double rangeSq() {
        double range = RepairMath.range(ChipEffects.rangeBonus(this.bot.activeChips()));
        return range * range;
    }

    /** The owner, if online, in this level and within repair range. */
    private ServerPlayer ownerInRange() {
        ServerPlayer owner = this.bot.owner();
        if (owner == null || owner.level() != this.bot.level() || owner.isSpectator()) {
            return null;
        }
        return this.bot.distanceToSqr(owner) <= this.rangeSq() ? owner : null;
    }

    private boolean canAffordHealth() {
        CompanionEnergy energy = this.bot.energy();
        return RepairMath.affordablePoints(energy.stored(), energy.capacity(), RepairMath.POINTS_PER_HEALTH)
                >= RepairMath.POINTS_PER_HEALTH;
    }

    /** The nearest damaged squad mate in range, or null. */
    private CompanionEntity damagedMate() {
        for (CompanionEntity mate : Squads.matesNear(this.bot, Math.sqrt(this.rangeSq()))) {
            if (this.needsCare(mate)) {
                return mate;
            }
        }
        return null;
    }

    private boolean needsCare(CompanionEntity mate) {
        return mate.isAlive() && !mate.isRemoved() && mate.level() == this.bot.level()
                && mate.getHealth() < mate.getMaxHealth() && this.bot.distanceToSqr(mate) <= this.rangeSq();
    }

    /** One health point every {@link RepairMath#HEALTH_INTERVAL} ticks, paid from the bot's own battery. */
    private void care() {
        this.bot.getLookControl().setLookAt(this.patient, 10.0F, this.bot.getMaxHeadXRot());
        if (this.bot.tickCount % RepairMath.HEALTH_INTERVAL != 0 || !this.needsCare(this.patient)
                || !this.canAffordHealth()
                || !this.bot.energy().tryPay(RepairMath.cost(RepairMath.POINTS_PER_HEALTH))) {
            return;
        }
        this.patient.heal(1.0F);
        if (this.patient.getHealth() >= this.patient.getMaxHealth()) {
            this.bot.jobDone(za.co.neroland.nerocompanion.progression.CompanionProgress.Work.REPAIR);
            this.patient = null;
        }
    }

    private boolean canAffordAPoint() {
        CompanionEnergy energy = this.bot.energy();
        return RepairMath.affordablePoints(energy.stored(), energy.capacity(), 1) > 0;
    }

    @Override
    public boolean canUse() {
        if (this.bot.tickCount < this.nextScan) {
            return false;
        }
        this.nextScan = this.bot.tickCount + RepairMath.SCAN_INTERVAL;
        this.patient = this.canAffordHealth() ? this.damagedMate() : null;
        if (this.patient != null) {
            return true;
        }
        ServerPlayer owner = this.ownerInRange();
        if (owner == null || !this.canAffordAPoint()) {
            return false;
        }
        OptionalInt found = RepairTargets.mostDamaged(owner);
        this.slot = found.orElse(-1);
        return this.slot >= 0;
    }

    @Override
    public boolean canContinueToUse() {
        if (this.patient != null) {
            return this.canAffordHealth() && this.needsCare(this.patient);
        }
        if (this.slot < 0 || !this.canAffordAPoint()) {
            return false;
        }
        ServerPlayer owner = this.ownerInRange();
        return owner != null && RepairTargets.needsRepair(RepairTargets.stackAt(owner, this.slot));
    }

    @Override
    public void start() {
        this.bot.setWorking(true);
    }

    @Override
    public void stop() {
        this.bot.setWorking(false);
        this.patient = null;
        this.slot = -1;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (this.patient != null) {
            this.care();
            return;
        }
        ServerPlayer owner = this.ownerInRange();
        if (owner == null || this.slot < 0) {
            return;
        }
        this.bot.getLookControl().setLookAt(owner, 10.0F, this.bot.getMaxHeadXRot());
        ItemStack stack = RepairTargets.stackAt(owner, this.slot);
        if (!RepairTargets.needsRepair(stack)) {
            return;
        }
        int damage = stack.getDamageValue();
        double speed = ChipEffects.speedMultiplier(this.bot.activeChips());
        int wanted = Math.min(damage, RepairMath.pointsPerTick(speed));
        CompanionEnergy energy = this.bot.energy();
        int points = RepairMath.affordablePoints(energy.stored(), energy.capacity(), wanted);
        if (points <= 0 || !energy.tryPay(RepairMath.cost(points))) {
            return;
        }
        stack.setDamageValue(damage - points);
        if (damage - points <= 0) {
            this.bot.jobDone(za.co.neroland.nerocompanion.progression.CompanionProgress.Work.REPAIR);
            this.slot = -1;
        }
    }
}
