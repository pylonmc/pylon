package io.github.pylonmc.pylon.content.tools.electric;

import io.github.pylonmc.pylon.content.machines.electricity.generation.SolarPanel;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

public class SolarPowerBank extends PowerBank {

    @Getter
    private final double rechargeRate = getSettingOrThrow("recharge-rate", ConfigAdapter.DOUBLE);

    @Getter
    private final double powerMultiplierWhenRaining = getSettingOrThrow("power-multiplier-when-raining", ConfigAdapter.DOUBLE);

    @Getter
    private final boolean worksAtNight = getSettingOrThrow("works-at-night", ConfigAdapter.BOOLEAN);

    public SolarPowerBank(@NotNull ItemStack stack) {
        super(stack);
    }

    @Override
    public void onTick(@NotNull Player player, int slot) {
        super.onTick(player, slot);

        World world = player.getWorld();
        if (world.isDayTime() && SolarPanel.canSeeSky(player.getLocation().getBlock())) {
            charge(rechargeRate * getSecondsPerTick() * (world.isClearWeather() ? 1 : powerMultiplierWhenRaining));
        }
    }

    @Override
    public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
        List<RebarArgument> placeholders = new ArrayList<>(super.getPlaceholders());
        placeholders.add(RebarArgument.of("recharge", UnitFormat.WATTS.format(rechargeRate).decimalPlaces(2).selectPrefixAndRescale()));
        return placeholders;
    }
}
