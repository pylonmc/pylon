package io.github.pylonmc.pylon.content.tools.electric;

import io.github.pylonmc.pylon.api.item.BatteryHoldingRebarItem;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.interfaces.InventoryTickerRebarItem;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

public class PersonalHeater extends BatteryHoldingRebarItem implements InventoryTickerRebarItem {

    @Getter
    private final double powerUsage = getSettingOrThrow("power-usage", ConfigAdapter.DOUBLE);

    @Getter(onMethod_ = @Override)
    private final long baseTickInterval = getSettingOrThrow("base-tick-interval", ConfigAdapter.LONG);

    public PersonalHeater(@NotNull ItemStack stack) {
        super(stack);
    }

    @Override
    public void onTick(@NotNull Player player, int slot) {
        if (player.getFreezeTicks() > 0 && tryDischarge(powerUsage * getSecondsPerTick())) {
            player.setFreezeTicks(0);
        }
    }

    @Override
    public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
        List<RebarArgument> placeholders = new ArrayList<>(super.getPlaceholders());
        placeholders.add(RebarArgument.of("usage", UnitFormat.WATTS.format(powerUsage).selectPrefixAndRescale().decimalPlaces(2)));
        return placeholders;
    }
}
