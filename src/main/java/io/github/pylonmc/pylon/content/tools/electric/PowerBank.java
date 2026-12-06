package io.github.pylonmc.pylon.content.tools.electric;

import io.github.pylonmc.pylon.api.item.BatteryHoldingRebarItem;
import io.github.pylonmc.pylon.api.item.ChargeableRebarItem;
import io.github.pylonmc.rebar.config.RebarConfig;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.electricity.ElectricityManager;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.item.interfaces.InventoryTickerRebarItem;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

public class PowerBank extends BatteryHoldingRebarItem implements InventoryTickerRebarItem {

    private final long tickInterval = getSettingOrThrow("base-tick-interval", ConfigAdapter.LONG);

    @Getter
    private final double chargeRate = getSettingOrThrow("charge-rate", ConfigAdapter.DOUBLE);

    public PowerBank(@NotNull ItemStack stack) {
        super(stack);
    }

    @Override
    public void onTick(@NotNull Player player, int slot) {
        List<ChargeableRebarItem> chargeableItems = new ArrayList<>();
        for (ItemStack stack : player.getInventory()) {
            ChargeableRebarItem chargeable = RebarItem.fromStack(stack, ChargeableRebarItem.class);
            if (chargeable != null && !(chargeable instanceof PowerBank) && chargeable.isRechargeable()) {
                chargeableItems.add(chargeable);
            }
        }

        double toConsume = Math.min(chargeRate * (getBaseTickInterval() * RebarConfig.INVENTORY_TICKER_BASE_RATE / 20.0), getCharge());
        double powerLeft = toConsume;
        while (powerLeft > ElectricityManager.EPSILON && !chargeableItems.isEmpty()) {
            double distr = powerLeft / chargeableItems.size();
            Iterator<ChargeableRebarItem> it = chargeableItems.iterator();
            while (it.hasNext()) {
                ChargeableRebarItem chargeable = it.next();
                if (chargeable.isFull()) {
                    it.remove();
                    continue;
                }
                powerLeft -= chargeable.charge(distr);
            }
        }

        discharge(toConsume - powerLeft);
    }

    @Override
    public long getBaseTickInterval() {
        return tickInterval;
    }

    @Override
    public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
        List<RebarArgument> placeholders = new ArrayList<>(super.getPlaceholders());
        placeholders.add(RebarArgument.of("rate", UnitFormat.WATTS.format(chargeRate).selectPrefixAndRescale().decimalPlaces(2)));
        return placeholders;
    }
}
