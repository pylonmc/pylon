package io.github.pylonmc.pylon.content.machines.electricity.logic;

import io.github.pylonmc.pylon.PylonConfig;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.DirectionalRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.RedstoneRebarBlockHandler;
import io.github.pylonmc.rebar.block.interfaces.SimpleElectricRebarBlock;
import io.github.pylonmc.rebar.electricity.nodes.ElectricConsumerNode;
import io.github.pylonmc.rebar.electricity.nodes.ElectricNodeType;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import java.util.List;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.CopperBulb;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockRedstoneEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;

public class LED extends RebarBlock implements
        DirectionalRebarBlock,
        SimpleElectricRebarBlock,
        RedstoneRebarBlockHandler {

    public static class Item extends RebarItem {

        @SuppressWarnings("unused")
        public Item(@NotNull ItemStack stack) {
            super(stack);
        }

        @Override
        public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
            return List.of(RebarArgument.of("power", UnitFormat.WATTS.format(PylonConfig.MIN_LOGIC_POWER).selectPrefixAndRescale().decimalPlaces(2)));
        }
    }

    @SuppressWarnings("unused")
    public LED(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        setFacing(context.getFacing());
        createSimpleElectricPort(ElectricNodeType.CONSUMER, getFacing());
        setRequiredPower(PylonConfig.MIN_LOGIC_POWER);
    }

    @SuppressWarnings("unused")
    public LED(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    public void postInitialise() {
        getElectricNodeOrThrow("consumer_0", ElectricConsumerNode.class).onPowerChange(power -> {
            CopperBulb bulb = getBlockDataAs(CopperBulb.class);
            bulb.setLit(power);
            bulb.setPowered(power);
            getBlock().setBlockData(bulb);
        });
    }

    @Override
    public void onRedstoneCurrentChange(@NotNull BlockRedstoneEvent event, @NotNull EventPriority priority) {
        event.setNewCurrent(event.getOldCurrent());
    }
}