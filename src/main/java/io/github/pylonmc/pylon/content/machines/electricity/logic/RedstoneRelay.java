package io.github.pylonmc.pylon.content.machines.electricity.logic;

import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.DirectionalRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.ElectricRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.NoteRebarBlockHandler;
import io.github.pylonmc.rebar.block.interfaces.RedstoneRebarBlockHandler;
import io.github.pylonmc.rebar.electricity.nodes.ElectricConnectorNode;
import io.github.pylonmc.rebar.electricity.nodes.ElectricPortSpec;
import io.github.pylonmc.rebar.util.position.BlockPosition;
import org.bukkit.block.Block;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockRedstoneEvent;
import org.bukkit.event.block.NotePlayEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;

public class RedstoneRelay extends RebarBlock implements
        ElectricRebarBlock,
        DirectionalRebarBlock,
        NoteRebarBlockHandler,
        RedstoneRebarBlockHandler {

    private ElectricConnectorNode connector1;
    private ElectricConnectorNode connector2;

    @SuppressWarnings("unused")
    public RedstoneRelay(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        setFacing(context.getFacingVertical());

        addElectricPort(new ElectricPortSpec(
                new ElectricConnectorNode("connector1", new BlockPosition(getBlock())),
                getFacing()
        ));
        addElectricPort(new ElectricPortSpec(
                new ElectricConnectorNode("connector2", new BlockPosition(getBlock())),
                getFacing().getOppositeFace()
        ));
    }

    @SuppressWarnings("unused")
    public RedstoneRelay(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    public void postInitialise() {
        connector1 = getElectricNodeOrThrow("connector1", ElectricConnectorNode.class);
        connector2 = getElectricNodeOrThrow("connector2", ElectricConnectorNode.class);
    }

    @Override
    public void onRedstoneCurrentChange(@NotNull BlockRedstoneEvent event, @NotNull EventPriority priority) {
        if (event.getNewCurrent() == 0) {
            connector1.disconnectFrom(connector2);
        } else {
            connector1.connect(connector2);
        }
    }

    @Override
    public void onPlayNote(@NotNull NotePlayEvent event, @NotNull EventPriority priority) {
        event.setCancelled(true);
    }
}