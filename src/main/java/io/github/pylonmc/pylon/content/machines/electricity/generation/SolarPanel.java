package io.github.pylonmc.pylon.content.machines.electricity.generation;

import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.DirectionalRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.SimpleElectricRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.TickingRebarBlock;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.electricity.nodes.ElectricPortSpec;
import io.github.pylonmc.rebar.electricity.nodes.ElectricProducerNode;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import io.github.pylonmc.rebar.util.position.BlockPosition;
import io.github.pylonmc.rebar.waila.WailaDisplay;
import java.util.List;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class SolarPanel extends RebarBlock implements
        DirectionalRebarBlock,
        TickingRebarBlock,
        SimpleElectricRebarBlock {

    @Getter
    private final double powerProduction = getSettingOrThrow("power-production", ConfigAdapter.DOUBLE);

    public static class Item extends RebarItem {

        @Getter
        private final double powerProduction = getSettingOrThrow("power-production", ConfigAdapter.DOUBLE);

        @SuppressWarnings("unused")
        public Item(@NotNull ItemStack stack) {
            super(stack);
        }

        @Override
        public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
            return List.of(RebarArgument.of("power", UnitFormat.WATTS.format(powerProduction).selectPrefixAndRescale().decimalPlaces(2)));
        }
    }

    @SuppressWarnings("unused")
    public SolarPanel(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        setFacing(context.getFacing());
        setTickInterval(getSettingOrThrow("tick-interval", ConfigAdapter.INTEGER));
        addElectricPort(new ElectricPortSpec(new ElectricProducerNode("producer_0", new BlockPosition(getBlock()), 0), getFacing()).offset(new Vector(0, -0.3125, 0)));
    }

    @SuppressWarnings("unused")
    public SolarPanel(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    public void tick() {
        if (getBlock().getWorld().isDayTime()) {
            setPowerProduced(powerProduction);
        } else {
            setPowerProduced(0);
        }
    }

    @Override
    public @Nullable WailaDisplay getWaila(@NotNull Player player) {
        return WailaDisplay.of(this, player)
                .add(Component.translatable("pylon.message.producing-power", RebarArgument.of("power", UnitFormat.WATTS.format(getPowerProduced()).decimalPlaces(2))));
    }
}