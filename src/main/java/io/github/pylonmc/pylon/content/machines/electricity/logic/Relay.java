package io.github.pylonmc.pylon.content.machines.electricity.logic;

import io.github.pylonmc.pylon.PylonConfig;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.DirectionalRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.ElectricRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.EntityHolderRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.TickingRebarBlock;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.electricity.nodes.ElectricConnectorNode;
import io.github.pylonmc.rebar.electricity.nodes.ElectricConsumerNode;
import io.github.pylonmc.rebar.electricity.nodes.ElectricPortSpec;
import io.github.pylonmc.rebar.entity.display.ItemDisplayBuilder;
import io.github.pylonmc.rebar.entity.display.transform.TransformBuilder;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder;
import io.github.pylonmc.rebar.util.RebarUtils;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import io.github.pylonmc.rebar.util.position.BlockPosition;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;

public class Relay extends RebarBlock implements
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
    private ElectricConnectorNode connector1;
    private ElectricConnectorNode connector2;

    private final ItemStack onItem = ItemStackBuilder.of(Material.GREEN_CONCRETE).addCustomModelDataString(getKey() + ":on").build();
    private final ItemStack offItem = ItemStackBuilder.of(Material.RED_CONCRETE).addCustomModelDataString(getKey() + ":off").build();

    @SuppressWarnings("unused")
    public Relay(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        setFacing(context.getFacingVertical());
        setTickInterval(getSettingOrThrow("tick-interval", ConfigAdapter.INTEGER));
        addEntity("base", new ItemDisplayBuilder()
                .itemStack(offItem)
                .transformation(new TransformBuilder()
                        .lookAlong(getFacing())
                        .scale(1, 0.5, 0.5))
                .build(getBlock().getLocation().toCenterLocation()));

        addElectricPort(new ElectricPortSpec(
                new ElectricConsumerNode("input", new BlockPosition(getBlock()), PylonConfig.MIN_LOGIC_POWER),
                getFacing(),
                0.25
        ).material(Material.ORANGE_CONCRETE));

        addElectricPort(new ElectricPortSpec(
                new ElectricConnectorNode("connector1", new BlockPosition(getBlock())),
                RebarUtils.rotateFaceToReference(getFacing(), BlockFace.EAST)
        ));
        addElectricPort(new ElectricPortSpec(
                new ElectricConnectorNode("connector2", new BlockPosition(getBlock())),
                RebarUtils.rotateFaceToReference(getFacing(), BlockFace.WEST)
        ));
    }

    @SuppressWarnings("unused")
    public Relay(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    public void postInitialise() {
        input = getElectricNodeOrThrow("input", ElectricConsumerNode.class);
        connector1 = getElectricNodeOrThrow("connector1", ElectricConnectorNode.class);
        connector2 = getElectricNodeOrThrow("connector2", ElectricConnectorNode.class);
    }

    @Override
    public void tick() {
        if (input.isPowered()) {
            connector1.connect(connector2);
            getHeldEntityOrThrow(ItemDisplay.class, "base").setItemStack(onItem);
        } else {
            connector1.disconnectFrom(connector2);
            getHeldEntityOrThrow(ItemDisplay.class, "base").setItemStack(offItem);
        }
    }
}
