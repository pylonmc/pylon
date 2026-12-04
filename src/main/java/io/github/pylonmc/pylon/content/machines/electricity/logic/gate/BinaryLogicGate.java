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
import io.github.pylonmc.rebar.entity.display.TextDisplayBuilder;
import io.github.pylonmc.rebar.entity.display.transform.TransformBuilder;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder;
import io.github.pylonmc.rebar.util.RebarUtils;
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
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

public abstract class BinaryLogicGate extends RebarBlock implements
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

    private ElectricProducerNode output;
    private ElectricConsumerNode input1;
    private ElectricConsumerNode input2;

    public BinaryLogicGate(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        setFacing(context.getFacing());
        setTickInterval(getSettingOrThrow("tick-interval", ConfigAdapter.INTEGER));
        addEntity("base", new ItemDisplayBuilder()
                .itemStack(ItemStackBuilder.of(Material.REDSTONE_BLOCK).addCustomModelDataString(getKey() + ":base"))
                .transformation(new TransformBuilder()
                        .lookAlong(getFacing())
                        .scale(1, 0.5, 0.5))
                .build(getBlock().getLocation().toCenterLocation()));
        addEntity("symbol", new TextDisplayBuilder()
                .text(String.valueOf(getSymbol()))
                .transformation(new TransformBuilder()
                        .lookAlong(getFacing())
                        .translate(0, -2.0 / 16, 0.25))
                .build(getBlock().getLocation().toCenterLocation()));

        addElectricPort(new ElectricPortSpec(
                new ElectricProducerNode("output", new BlockPosition(getBlock()), 0),
                getFacing().getOppositeFace(),
                0.25
        ).material(Material.ORANGE_CONCRETE));

        addElectricPort(new ElectricPortSpec(
                new ElectricConsumerNode("input1", new BlockPosition(getBlock()), PylonConfig.MIN_LOGIC_POWER),
                getFacing(),
                0.25
        ).offset(Vector.fromJOML(RebarUtils.rotateVectorToFace(new Vector3d(0.3, 0, 0), getFacing()))).material(Material.CYAN_CONCRETE));
        addElectricPort(new ElectricPortSpec(
                new ElectricConsumerNode("input2", new BlockPosition(getBlock()), PylonConfig.MIN_LOGIC_POWER),
                getFacing(),
                0.25
        ).offset(Vector.fromJOML(RebarUtils.rotateVectorToFace(new Vector3d(-0.3, 0, 0), getFacing()))).material(Material.CYAN_CONCRETE));
    }

    public BinaryLogicGate(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    public void postInitialise() {
        output = getElectricNodeOrThrow("output", ElectricProducerNode.class);
        input1 = getElectricNodeOrThrow("input1", ElectricConsumerNode.class);
        input2 = getElectricNodeOrThrow("input2", ElectricConsumerNode.class);
    }

    protected abstract char getSymbol();

    protected abstract boolean doTheLogickyBit(boolean input1, boolean input2);

    @Override
    public void tick() {
        if (doTheLogickyBit(input1.isPowered(), input2.isPowered())) {
            output.setPower(PylonConfig.MIN_LOGIC_POWER);
        } else {
            output.setPower(0);
        }
    }

    @Override
    public @Nullable WailaDisplay getWaila(@NotNull Player player) {
        return WailaDisplay.of(this, player)
                .add(Component.translatable("pylon.gui.logic." + (output.getPower() > 0)));
    }
}
