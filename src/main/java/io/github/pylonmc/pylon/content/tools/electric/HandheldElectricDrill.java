package io.github.pylonmc.pylon.content.tools.electric;

import io.github.pylonmc.pylon.api.item.BatteryHoldingRebarItem;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.event.api.annotation.MultiHandler;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.interfaces.BlockBreakRebarItemHandler;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

public class HandheldElectricDrill extends BatteryHoldingRebarItem implements BlockBreakRebarItemHandler {

    @Getter
    private final double energyPerHardness = getSettingOrThrow("energy-per-hardness", ConfigAdapter.DOUBLE);

    public HandheldElectricDrill(@NotNull ItemStack stack) {
        super(stack);
    }

    @Override @MultiHandler(ignoreCancelled = true, priorities = { EventPriority.NORMAL, EventPriority.MONITOR })
    public void onBreakBlock(@NotNull BlockBreakEvent event, @NotNull EventPriority priority) {
        double energyUsed = event.getBlock().getType().getHardness() * energyPerHardness;
        if (priority == EventPriority.NORMAL) {
            if (getCharge() < energyUsed) {
                event.setCancelled(true);
            }
        } else {
            discharge(energyUsed);
        }
    }

    @Override
    public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
        List<RebarArgument> placeholders = new ArrayList<>(super.getPlaceholders());
        placeholders.add(RebarArgument.of("multiplier", UnitFormat.TIMES.format(energyPerHardness)));
        return placeholders;
    }
}
