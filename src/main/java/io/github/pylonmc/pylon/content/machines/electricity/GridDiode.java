package io.github.pylonmc.pylon.content.machines.electricity;

import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.DirectionalRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.ElectricRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.EntityHolderRebarBlock;
import io.github.pylonmc.rebar.electricity.ElectricNetwork;
import io.github.pylonmc.rebar.electricity.nodes.ElectricConnectorNode;
import io.github.pylonmc.rebar.electricity.nodes.ElectricNode;
import io.github.pylonmc.rebar.electricity.nodes.ElectricPortSpec;
import io.github.pylonmc.rebar.entity.display.ItemDisplayBuilder;
import io.github.pylonmc.rebar.entity.display.transform.TransformBuilder;
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder;
import io.github.pylonmc.rebar.util.position.BlockPosition;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;

public class GridDiode extends RebarBlock implements
        DirectionalRebarBlock,
        EntityHolderRebarBlock,
        ElectricRebarBlock {

    @SuppressWarnings("unused")
    public GridDiode(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        setFacing(context.getFacing());
        addEntity("body", new ItemDisplayBuilder()
                .itemStack(ItemStackBuilder.of(Material.GRAY_CONCRETE).addCustomModelDataString(getKey() + "/base"))
                .transformation(new TransformBuilder()
                        .lookAlong(getFacing())
                        .scale(0.5, 0.5, 1))
                .build(getBlock().getLocation().toCenterLocation()));
        addEntity("ring", new ItemDisplayBuilder()
                .itemStack(ItemStackBuilder.of(Material.LIGHT_GRAY_CONCRETE).addCustomModelDataString(getKey() + "/ring"))
                .transformation(new TransformBuilder()
                        .lookAlong(getFacing())
                        .translate(0, 0, -0.4)
                        .scale(0.5001, 0.5001, 0.1))
                .build(getBlock().getLocation().toCenterLocation()));
        ElectricNode node1 = new ElectricConnectorNode("node1", new BlockPosition(getBlock()));
        ElectricNode node2 = new ElectricConnectorNode("node2", new BlockPosition(getBlock()));
        addElectricPort(new ElectricPortSpec(node1, getFacing()).material(Material.LIME_CONCRETE));
        addElectricPort(new ElectricPortSpec(node2, getFacing().getOppositeFace()).material(Material.RED_CONCRETE));
        node1.connect(node2);
        new ElectricNetwork.Edge(node1, node2).setUnidirectional(true);
    }

    @SuppressWarnings("unused")
    public GridDiode(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }
}