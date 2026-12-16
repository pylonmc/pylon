package io.github.pylonmc.pylon.content.machines.electricity;

import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.DirectionalRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.ElectricRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.EntityHolderRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.InteractRebarBlockHandler;
import io.github.pylonmc.rebar.electricity.ElectricNetwork;
import io.github.pylonmc.rebar.electricity.nodes.ElectricConnectorNode;
import io.github.pylonmc.rebar.electricity.nodes.ElectricNode;
import io.github.pylonmc.rebar.electricity.nodes.ElectricPortSpec;
import io.github.pylonmc.rebar.entity.display.ItemDisplayBuilder;
import io.github.pylonmc.rebar.entity.display.TextDisplayBuilder;
import io.github.pylonmc.rebar.entity.display.transform.TransformBuilder;
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder;
import io.github.pylonmc.rebar.util.PlayerInput;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import io.github.pylonmc.rebar.util.position.BlockPosition;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;

public class GridResistor extends RebarBlock implements
        DirectionalRebarBlock,
        EntityHolderRebarBlock,
        InteractRebarBlockHandler,
        ElectricRebarBlock {

    @SuppressWarnings("unused")
    public GridResistor(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        setFacing(context.getFacing());

        addEntity("body", new ItemDisplayBuilder()
                .itemStack(ItemStackBuilder.of(Material.WHITE_TERRACOTTA).addCustomModelDataString(getKey() + "/base"))
                .transformation(new TransformBuilder()
                        .lookAlong(getFacing())
                        .scale(0.5, 0.5, 1))
                .build(getBlock().getLocation().toCenterLocation()));
        addEntity("ring_digit_1", new ItemDisplayBuilder()
                .itemStack(ItemStackBuilder.of(Material.LIGHT_BLUE_CONCRETE).addCustomModelDataString(getKey() + "/ring_digit_1"))
                .transformation(new TransformBuilder()
                        .lookAlong(getFacing())
                        .translate(0, 0, -0.4)
                        .scale(0.5001, 0.5001, 0.1))
                .build(getBlock().getLocation().toCenterLocation()));
        addEntity("ring_digit_2", new ItemDisplayBuilder()
                .itemStack(ItemStackBuilder.of(Material.LIGHT_GRAY_CONCRETE).addCustomModelDataString(getKey() + "/ring_digit_2"))
                .transformation(new TransformBuilder()
                        .lookAlong(getFacing())
                        .translate(0, 0, -0.2)
                        .scale(0.5001, 0.5001, 0.1))
                .build(getBlock().getLocation().toCenterLocation()));
        addEntity("ring_multiplier", new ItemDisplayBuilder()
                .itemStack(ItemStackBuilder.of(Material.ORANGE_CONCRETE).addCustomModelDataString(getKey() + "/ring_multiplier"))
                .transformation(new TransformBuilder()
                        .lookAlong(getFacing())
                        .translate(0, 0, 0)
                        .scale(0.5001, 0.5001, 0.1))
                .build(getBlock().getLocation().toCenterLocation()));
        addEntity("ring_tolerance", new ItemDisplayBuilder()
                .itemStack(ItemStackBuilder.of(Material.GOLD_BLOCK).addCustomModelDataString(getKey() + "/ring_tolerance"))
                .transformation(new TransformBuilder()
                        .lookAlong(getFacing())
                        .translate(0, 0, 0.4)
                        .scale(0.5001, 0.5001, 0.1))
                .build(getBlock().getLocation().toCenterLocation()));
        addEntity("text", new TextDisplayBuilder()
                .billboard(Display.Billboard.VERTICAL)
                .build(getBlock().getLocation().toCenterLocation().add(0, 0.5, 0)));

        ElectricNode node1 = new ElectricConnectorNode("node1", new BlockPosition(getBlock()));
        ElectricNode node2 = new ElectricConnectorNode("node2", new BlockPosition(getBlock()));
        addElectricPort(new ElectricPortSpec(node1, getFacing()));
        addElectricPort(new ElectricPortSpec(node2, getFacing().getOppositeFace()));
        node1.connect(node2);

        setMaxPower(0);
    }

    @SuppressWarnings("unused")
    public GridResistor(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    public void onInteractedWith(@NotNull PlayerInteractEvent event, @NotNull EventPriority priority) {
        if (!event.getAction().isRightClick() || event.getHand() != EquipmentSlot.HAND || event.getPlayer().isSneaking()) return;

        Player player = event.getPlayer();
        player.sendMessage(Component.translatable("pylon.message.grid-resistor.enter"));
        PlayerInput.requestInput(player).thenAccept(answer -> {
            if (answer == null || !stillExists()) return;

            double input;
            try {
                input = Double.parseDouble(answer);
            } catch (NumberFormatException e) {
                input = -1;
            }

            if (input < 0) {
                player.sendMessage(Component.translatable("pylon.message.grid-resistor.invalid"));
                return;
            }

            setMaxPower(input);
        });
    }

    private void setMaxPower(double maxPower) {
        ElectricNode node1 = getElectricNodeOrThrow("node1");
        ElectricNode node2 = getElectricNodeOrThrow("node2");
        new ElectricNetwork.Edge(node1, node2).setPowerLimit(maxPower);
        new ElectricNetwork.Edge(node2, node1).setPowerLimit(maxPower);
        getHeldEntityOrThrow(TextDisplay.class, "text").text(UnitFormat.WATTS.format(maxPower).selectPrefixAndRescale().decimalPlaces(2).asComponent());
    }
}