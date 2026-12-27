package za.co.neroland.nerocompanion.squad;

/**
 * What the order rules ask about one companion. The engine asks lazily and each question at most once per pass, so a
 * list without an enemy rule never pays for a mob scan.
 */
public interface OrderFacts {

    int batteryPercent();

    boolean cargoFull();

    boolean ownerHurt();

    boolean enemyNear();

    boolean night();

    boolean jobFinished();

    /** Whether the companion can do {@code act} right now (chassis, chips, battery and target). */
    boolean canDo(OrderAct act);
}
