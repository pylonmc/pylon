package io.github.pylonmc.pylon.content.machines.electricity.logic;

import io.github.pylonmc.pylon.PylonConfig;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.DirectionalRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.FluidTankRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.SimpleElectricRebarBlock;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.datatypes.RebarSerializers;
import io.github.pylonmc.rebar.electricity.nodes.ElectricConsumerNode;
import io.github.pylonmc.rebar.electricity.nodes.ElectricNodeType;
import io.github.pylonmc.rebar.entity.display.ItemDisplayBuilder;
import io.github.pylonmc.rebar.entity.display.transform.TransformBuilder;
import io.github.pylonmc.rebar.fluid.FluidPointType;
import io.github.pylonmc.rebar.fluid.RebarFluid;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder;
import io.github.pylonmc.rebar.util.ProgressBar;
import io.github.pylonmc.rebar.util.RebarUtils;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import io.github.pylonmc.rebar.waila.WailaDisplay;
import java.util.List;
import kotlin.Pair;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;


public class ElectricFluidValve extends RebarBlock implements
        FluidTankRebarBlock,
        SimpleElectricRebarBlock,
        DirectionalRebarBlock {

    public static final NamespacedKey ENABLED_KEY = pylonKey("enabled");

    private boolean open;

    public final double buffer = getSettingOrThrow("buffer", ConfigAdapter.DOUBLE);

    public static class Item extends RebarItem {

        public final double buffer = getSettingOrThrow("buffer", ConfigAdapter.DOUBLE);

        public Item(@NotNull ItemStack stack) {
            super(stack);
        }

        @Override
        public @NotNull List<RebarArgument> getPlaceholders() {
            return List.of(
                    RebarArgument.of("buffer", UnitFormat.MILLIBUCKETS.format(buffer)),
                    RebarArgument.of("power", UnitFormat.WATTS.format(PylonConfig.MIN_LOGIC_POWER).selectPrefixAndRescale().decimalPlaces(2))
            );
        }
    }

    public final ItemStackBuilder closedStack = ItemStackBuilder.of(Material.CYAN_TERRACOTTA)
            .addCustomModelDataString(getKey() + ":closed");
    public final ItemStackBuilder openStack = ItemStackBuilder.of(Material.WHITE_CONCRETE)
            .addCustomModelDataString(getKey() + ":open");

    @SuppressWarnings("unused")
    public ElectricFluidValve(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);

        setCapacity(buffer);
        setFacing(context.getFacing());
        createFluidPoint(FluidPointType.INPUT, BlockFace.NORTH, context, false, 0.5F);
        createFluidPoint(FluidPointType.OUTPUT, BlockFace.SOUTH, context, false, 0.5F);
        addEntity("main", new ItemDisplayBuilder()
                .itemStack(closedStack)
                .transformation(new TransformBuilder()
                        .lookAlong(RebarUtils.rotateFaceToReference(getFacing(), BlockFace.NORTH).getDirection().toVector3d())
                        .scale(0.5, 0.5, 1)
                )
                .build(getBlock().getLocation().toCenterLocation())
        );

        open = false;

        createSimpleElectricPort(ElectricNodeType.CONSUMER, RebarUtils.rotateFaceToReference(getFacing(), BlockFace.EAST), 0.25F);
        setRequiredPower(PylonConfig.MIN_LOGIC_POWER);
    }

    @SuppressWarnings({"unused", "DataFlowIssue"})
    public ElectricFluidValve(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);

        open = pdc.get(ENABLED_KEY, RebarSerializers.BOOLEAN);
    }

    @Override
    public void postInitialise() {
        setDisableBlockTextureEntity(true);
        getElectricNodeOrThrow("consumer_0", ElectricConsumerNode.class).onPowerChange(power -> {
            open = power;
            getHeldEntityOrThrow(ItemDisplay.class, "main").setItemStack((open ? openStack : closedStack).build());
        });
    }

    @Override
    public void write(@NotNull PersistentDataContainer pdc) {
        pdc.set(ENABLED_KEY, RebarSerializers.BOOLEAN, open);
    }

    @Override
    public @Nullable WailaDisplay getWaila(@NotNull Player player) {
        return WailaDisplay.of(this, player)
                .add(Component.translatable("pylon.message.valve." + (open ? "open" : "closed")))
                .add(ProgressBar.fluidContentsWithName(
                        getFluidType(),
                        getFluidCapacity(),
                        getFluidAmount()
                ));
    }

    @Override
    public double fluidAmountRequested(@NotNull RebarFluid fluid) {
        if (!open) {
            return 0.0;
        }
        return FluidTankRebarBlock.super.fluidAmountRequested(fluid);
    }

    @Override
    public @NotNull List<Pair<@NotNull RebarFluid, @NotNull Double>> getSuppliedFluids() {
        if (!open) {
            return List.of();
        }
        return FluidTankRebarBlock.super.getSuppliedFluids();
    }

    @Override
    public boolean isAllowedFluid(@NotNull RebarFluid fluid) {
        return true;
    }
}
