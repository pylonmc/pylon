package io.github.pylonmc.pylon.content.tools.electric;

import io.github.pylonmc.pylon.PylonConfig;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.item.interfaces.WireRebarItem;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

public class LogicWire extends RebarItem implements WireRebarItem {
    public LogicWire(@NotNull ItemStack stack) {
        super(stack);
    }

    @Override
    public double getMaxPower() {
        return PylonConfig.MIN_LOGIC_POWER;
    }

    @Override
    public @NotNull Material getDisplayMaterial() {
        return Material.IRON_BLOCK;
    }

    @Override
    public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
        return List.of(RebarArgument.of("max-power", UnitFormat.WATTS.format(getMaxPower()).selectPrefixAndRescale()));
    }
}
