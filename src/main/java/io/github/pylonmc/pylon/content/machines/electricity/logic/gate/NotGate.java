package io.github.pylonmc.pylon.content.machines.electricity.logic.gate;

import io.github.pylonmc.pylon.PylonConfig;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.DirectionalRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.ElectricRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.EntityHolderRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.TickingRebarBlock;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.electricity.nodes.ElectricConsumerNode;
import io.github.pylonmc.rebar.electricity.nodes.ElectricPortSpec;
import io.github.pylonmc.rebar.electricity.nodes.ElectricProducerNode;
import io.github.pylonmc.rebar.entity.display.ItemDisplayBuilder;
import io.github.pylonmc.rebar.entity.display.transform.TransformBuilder;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import io.github.pylonmc.rebar.util.position.BlockPosition;
import io.github.pylonmc.rebar.waila.WailaDisplay;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class NotGate extends RebarBlock implements
        ElectricRebarBlock,
        EntityHolderRebarBlock,
        DirectionalRebarBlock,
        TickingRebarBlock {

    public static final class Item extends RebarItem {

        public Item(@NotNull ItemStack stack) {
            super(stack);
        }

        @Override
        public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
            return List.of(RebarArgument.of("power", UnitFormat.WATTS.format(PylonConfig.MIN_LOGIC_POWER).decimalPlaces(2).selectPrefixAndRescale()));
        }
    }

    private ElectricConsumerNode input;
    private ElectricProducerNode output;

    @SuppressWarnings("unused")
    public NotGate(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        setFacing(context.getFacing());
        setTickInterval(getSettingOrThrow("tick-interval", ConfigAdapter.INTEGER));
        addEntity("base", new ItemDisplayBuilder()
                .itemStack(ItemStackBuilder.of(Material.REDSTONE_BLOCK).addCustomModelDataString(getKey() + ":base"))
                .transformation(new TransformBuilder()
                        .lookAlong(getFacing())
                        .scale(0.5, 0.5, 1))
                .build(getBlock().getLocation().toCenterLocation()));
        addEntity("torch", new ItemDisplayBuilder()
                .itemStack(ItemStackBuilder.of(Material.REDSTONE_TORCH).addCustomModelDataString(getKey() + ":torch"))
                .transformation(new TransformBuilder()
                        .lookAlong(getFacing())
                        .translate(0, 0.5, 0)
                        .scale(0.5, 0.5, 0.5))
                .build(getBlock().getLocation().toCenterLocation()));

        addElectricPort(new ElectricPortSpec(
                new ElectricConsumerNode("input", new BlockPosition(getBlock()), PylonConfig.MIN_LOGIC_POWER),
                getFacing()
        ).material(Material.CYAN_CONCRETE));

        addElectricPort(new ElectricPortSpec(
                new ElectricProducerNode("output", new BlockPosition(getBlock()), 0),
                getFacing().getOppositeFace()
        ).material(Material.ORANGE_CONCRETE));
    }

    @SuppressWarnings("unused")
    public NotGate(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    public void postInitialise() {
        input = getElectricNodeOrThrow("input", ElectricConsumerNode.class);
        output = getElectricNodeOrThrow("output", ElectricProducerNode.class);
    }

    @Override
    public void tick() {
        output.setPower(input.isPowered() ? 0 : PylonConfig.MIN_LOGIC_POWER);
    }

    @Override
    public @Nullable WailaDisplay getWaila(@NotNull Player player) {
        return WailaDisplay.of(this, player)
                .add(Component.translatable("pylon.gui.logic." + (output.getPower() > 0)));
    }
}