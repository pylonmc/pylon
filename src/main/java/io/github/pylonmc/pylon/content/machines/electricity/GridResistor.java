package io.github.pylonmc.pylon.content.machines.electricity;

import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.ConfirmationDialogGuiRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.DirectionalRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.ElectricRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.EntityHolderRebarBlock;
import io.github.pylonmc.rebar.datatypes.RebarSerializers;
import io.github.pylonmc.rebar.electricity.ElectricNetwork;
import io.github.pylonmc.rebar.electricity.nodes.ElectricConnectorNode;
import io.github.pylonmc.rebar.electricity.nodes.ElectricNode;
import io.github.pylonmc.rebar.electricity.nodes.ElectricPortSpec;
import io.github.pylonmc.rebar.entity.display.ItemDisplayBuilder;
import io.github.pylonmc.rebar.entity.display.TextDisplayBuilder;
import io.github.pylonmc.rebar.entity.display.transform.TransformBuilder;
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import io.github.pylonmc.rebar.util.position.BlockPosition;
import io.github.pylonmc.rebar.waila.WailaDisplay;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.persistence.PersistentDataKey;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import java.math.BigDecimal;
import java.util.List;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;

public class GridResistor extends RebarBlock implements
        DirectionalRebarBlock,
        EntityHolderRebarBlock,
        ConfirmationDialogGuiRebarBlock,
        ElectricRebarBlock {

    private static final PersistentDataKey<BigDecimal> MAX_POWER_KEY = PersistentDataKey.of(
            pylonKey("max_power"),
            RebarSerializers.BIG_DECIMAL
    );

    private BigDecimal maxPowerExact;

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

        setMaxPower(BigDecimal.ZERO);
    }

    @SuppressWarnings("unused")
    public GridResistor(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
        maxPowerExact = pdc.getOrDefault(MAX_POWER_KEY, BigDecimal.ZERO);
    }

    @Override
    public @NotNull DialogBase createDialogBase() {
        return DialogBase.builder(getNameTranslationKey())
                .inputs(List.of(
                        DialogInput.text("value", Component.translatable("pylon.gui.grid-resistor.hint"))
                                .initial(maxPowerExact.stripTrailingZeros().toPlainString())
                                .build()
                ))
                .build();
    }

    @Override
    public void onYesAction(@NotNull DialogResponseView response, @NotNull Audience audience) {
        BigDecimal answer;
        try {
            //noinspection DataFlowIssue
            answer = new BigDecimal(response.getText("value"));
        } catch (NumberFormatException _) {
            answer = BigDecimal.ONE.negate();
        }
        if (answer.signum() == -1) {
            audience.sendMessage(Component.translatable("pylon.gui.grid-resistor.invalid"));
            return;
        }
        setMaxPower(answer);
    }

    private void setMaxPower(BigDecimal maxPowerExact) {
        this.maxPowerExact = maxPowerExact;
        double maxPower = maxPowerExact.doubleValue();
        ElectricNode node1 = getElectricNodeOrThrow("node1");
        ElectricNode node2 = getElectricNodeOrThrow("node2");
        new ElectricNetwork.Edge(node1, node2).setPowerLimit(maxPower);
        new ElectricNetwork.Edge(node2, node1).setPowerLimit(maxPower);
        getHeldEntityOrThrow(TextDisplay.class, "text").text(UnitFormat.WATTS.format(maxPowerExact).selectPrefixAndRescale().decimalPlaces(2).asComponent());
    }

    @Override
    public @Nullable WailaDisplay getWaila(@NotNull Player player) {
        return WailaDisplay.of(this, player)
                .add(UnitFormat.WATTS.format(maxPowerExact).selectPrefixAndRescale().decimalPlaces(2));
    }
}