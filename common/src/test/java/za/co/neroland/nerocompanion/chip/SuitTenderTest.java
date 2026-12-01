package za.co.neroland.nerocompanion.chip;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Suit Tender rules: who is served, from how far, and how much energy moves per pass. */
class SuitTenderTest {

    private static final int RANGE = 32;

    private static SuitTender.Facts facts(boolean chip, boolean online, boolean same, double distance, boolean asleep,
            boolean energyItem) {
        return new SuitTender.Facts(chip, online, same, distance * distance, asleep, energyItem);
    }

    @Test
    void servesTheOwnerNearbyWearingAnEnergyChestpiece() {
        assertTrue(SuitTender.eligible(facts(true, true, true, 4.0D, false, true), RANGE));
        assertTrue(SuitTender.eligible(facts(true, true, true, 32.0D, false, true), RANGE));
    }

    @Test
    void needsTheChipTheOwnerOnlineAndInTheSameDimension() {
        assertFalse(SuitTender.eligible(facts(false, true, true, 4.0D, false, true), RANGE));
        assertFalse(SuitTender.eligible(facts(true, false, true, 4.0D, false, true), RANGE));
        assertFalse(SuitTender.eligible(facts(true, true, false, 4.0D, false, true), RANGE));
    }

    @Test
    void stopsBeyondTheServiceRange() {
        assertFalse(SuitTender.eligible(facts(true, true, true, 32.5D, false, true), RANGE));
        assertFalse(SuitTender.eligible(new SuitTender.Facts(true, true, true, Double.MAX_VALUE, false, true), RANGE));
        assertFalse(SuitTender.eligible(facts(true, true, true, 1.0D, false, true), -5));
    }

    @Test
    void nothingWhileAsleepOrWithoutAnEnergyItemInTheChestSlot() {
        assertFalse(SuitTender.eligible(facts(true, true, true, 4.0D, true, true), RANGE));
        assertFalse(SuitTender.eligible(facts(true, true, true, 4.0D, false, false), RANGE));
    }

    @Test
    void reserveIsTheLowLinePlusTwentyPercent() {
        assertEquals(7_200L, SuitTender.reserveFe(24_000L, 10));
        assertEquals(24_000L, SuitTender.reserveFe(24_000L, 95));
        assertEquals(4_800L, SuitTender.reserveFe(24_000L, -3));
    }

    @Test
    void givesAtMostTheRatePerPass() {
        assertEquals(SuitTender.FE_PER_SECOND, SuitTender.feToGive(24_000L, 24_000L, 10, 1_000_000L));
    }

    @Test
    void givesNoMoreThanTheItemHasRoomFor() {
        assertEquals(150L, SuitTender.feToGive(24_000L, 24_000L, 10, 150L));
        assertEquals(0L, SuitTender.feToGive(24_000L, 24_000L, 10, 0L));
    }

    @Test
    void neverDipsTheCompanionBelowItsReserve() {
        // reserve 7 200 FE of 24 000 at the default 10 % low line
        assertEquals(100L, SuitTender.feToGive(7_300L, 24_000L, 10, 1_000_000L));
        assertEquals(0L, SuitTender.feToGive(7_200L, 24_000L, 10, 1_000_000L));
        assertEquals(0L, SuitTender.feToGive(1_000L, 24_000L, 10, 1_000_000L));
    }

    @Test
    void convertsAtTheCoreBoundaryWithoutCreatingEnergy() {
        assertEquals(400L, SuitTender.roomFe(600L, 1_000L, 1.0D));
        assertEquals(1_000L, SuitTender.roomFe(600L, 1_000L, 2.5D));
        assertEquals(0L, SuitTender.roomFe(1_200L, 1_000L, 1.0D));
        assertEquals(0L, SuitTender.roomFe(0L, 1_000L, 0.0D));
        assertEquals(160L, SuitTender.neFor(400L, 2.5D));
        assertEquals(133L, SuitTender.neFor(400L, 3.0D));
        assertEquals(399L, SuitTender.feCost(133L, 3.0D));
        assertEquals(0L, SuitTender.neFor(400L, 0.0D));
        assertEquals(0L, SuitTender.feCost(0L, 2.0D));
        for (long fe = 1L; fe <= 500L; fe++) {
            for (double ratio : new double[] {0.25D, 1.0D, 2.5D, 3.0D, 7.0D}) {
                assertTrue(SuitTender.feCost(SuitTender.neFor(fe, ratio), ratio) <= fe,
                        "paid more than offered at " + fe + " FE, ratio " + ratio);
            }
        }
    }
}
