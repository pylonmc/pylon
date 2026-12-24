package io.github.pylonmc.pylon.api.item;

public interface ChargeableRebarItem {

    double getCharge();

    void setCharge(double charge);

    double getCapacity();

    boolean isRechargeable();

    default boolean isFull() {
        return getCharge() == getCapacity();
    }

    /**
     * @return the amount of charge that was actually used
     */
    default double charge(double charge) {
        double oldCharge = getCharge();
        setCharge(Math.clamp(oldCharge + charge, 0, getCapacity()));
        return getCharge() - oldCharge;
    }

    /**
     * @return the amount of charge actually discharged
     */
    default double discharge(double charge) {
        double oldCharge = getCharge();
        setCharge(Math.clamp(getCharge() - charge, 0, getCapacity()));
        return oldCharge - getCharge();
    }

    /**
     * If the amount of charge in this item is greater than the amount to discharge, discharges that amount and returns true.
     * Otherwise, returns false.
     */
    default boolean tryDischarge(double charge) {
        return getCharge() >= charge && discharge(charge) > 0;
    }
}
