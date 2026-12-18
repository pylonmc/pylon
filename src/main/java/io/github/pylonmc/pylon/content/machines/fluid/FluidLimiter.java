package io.github.pylonmc.pylon.content.machines.fluid;

import io.github.pylonmc.pylon.util.NumberInputButton;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.DirectionalRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.FluidTankRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.GuiRebarBlock;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.datatypes.RebarSerializers;
import io.github.pylonmc.rebar.entity.display.ItemDisplayBuilder;
import io.github.pylonmc.rebar.entity.display.transform.TransformBuilder;
import io.github.pylonmc.rebar.fluid.FluidPointType;
import io.github.pylonmc.rebar.fluid.RebarFluid;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder;
import io.github.pylonmc.rebar.util.ProgressBar;
import io.github.pylonmc.rebar.util.gui.GuiItems;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import io.github.pylonmc.rebar.waila.WailaDisplay;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import xyz.xenondevs.invui.gui.Gui;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;

public class FluidLimiter extends RebarBlock implements DirectionalRebarBlock, FluidTankRebarBlock, GuiRebarBlock {

        private static final NamespacedKey MAX_FLOW_RATE_KEY = pylonKey("amount");

        public final ItemStackBuilder mainStack = ItemStackBuilder.of(Material.WHITE_CONCRETE)
                        .addCustomModelDataString(getKey() + ":main");
        public final ItemStackBuilder verticalStack = ItemStackBuilder.of(Material.CYAN_TERRACOTTA)
                        .addCustomModelDataString(getKey() + ":vertical");

        public final int buffer = getSettingOrThrow("buffer", ConfigAdapter.INTEGER);
        public final int minAmount = getSettingOrThrow("min-amount", ConfigAdapter.INTEGER);
        public final int maxAmount = getSettingOrThrow("max-amount", ConfigAdapter.INTEGER);

        public int maxFlowRate;

        @SuppressWarnings("unused")
        public FluidLimiter(@NotNull Block block, @NotNull BlockCreateContext context) {
                super(block, context);

                setCapacity(buffer);
                setFacing(context.getFacing());

                addEntity("main", new ItemDisplayBuilder()
                                .itemStack(mainStack)
                                .transformation(new TransformBuilder()
                                                .lookAlong(getFacing())
                                                .scale(0.25, 0.25, 0.5))
                                .build(block.getLocation().toCenterLocation()));
                addEntity("vertical", new ItemDisplayBuilder()
                                .itemStack(verticalStack)
                                .transformation(new TransformBuilder()
                                                .lookAlong(getFacing())
                                                .scale(0.2, 0.3, 0.45))
                                .build(block.getLocation().toCenterLocation()));

                createFluidPoint(FluidPointType.INPUT, BlockFace.NORTH, context, false, 0.25F);
                createFluidPoint(FluidPointType.OUTPUT, BlockFace.SOUTH, context, false, 0.25F);

                maxFlowRate = minAmount;
        }

        @SuppressWarnings({ "unused", "DataFlowIssue" })
        public FluidLimiter(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
                super(block, pdc);
                this.maxFlowRate = pdc.get(MAX_FLOW_RATE_KEY, RebarSerializers.INTEGER);
        }

        @Override
        public void postInitialise() {
                setDisableBlockTextureEntity(true);
        }

        @Override
        public void write(@NotNull PersistentDataContainer pdc) {
                pdc.set(MAX_FLOW_RATE_KEY, RebarSerializers.INTEGER, maxFlowRate);
        }

        public static class Item extends RebarItem {

                public final int minAmount = getSettingOrThrow("min-amount", ConfigAdapter.INTEGER);
                public final int maxAmount = getSettingOrThrow("max-amount", ConfigAdapter.INTEGER);

                public Item(@NotNull ItemStack stack) {
                        super(stack);
                }

                @Override
                public @NotNull List<RebarArgument> getPlaceholders() {
                        return List.of(
                                        RebarArgument.of(
                                                        "min-amount",
                                                        UnitFormat.MILLIBUCKETS.format(minAmount)),
                                        RebarArgument.of(
                                                        "max-amount",
                                                        UnitFormat.MILLIBUCKETS.format(maxAmount)));
                }
        }

        @Override
        public @Nullable WailaDisplay getWaila(@NotNull Player player) {
                return WailaDisplay.of(this, player)
                                .add(ProgressBar.fluidContentsWithName(
                                                getFluidType(),
                                                getFluidCapacity(),
                                                getFluidAmount()))
                                .add(UnitFormat.MILLIBUCKETS_PER_SECOND.format(maxFlowRate));
        }

        @Override
        public boolean isAllowedFluid(@NotNull RebarFluid fluid) {
                return true;
        }

        @Override
        public double fluidAmountRequested(@NotNull RebarFluid fluid) {
                return Math.min(maxFlowRate, FluidTankRebarBlock.super.fluidAmountRequested(fluid));
        }

        @Override
        public @NotNull Gui createGui() {
                return Gui.builder()
                                .setStructure("# # # # m # # # #")
                                .addIngredient('#', GuiItems.background())
                                .addIngredient('m', NumberInputButton.builder()
                                                .material(Material.WHITE_CONCRETE)
                                                .name(Component.translatable("pylon.gui.max-flow-rate"))
                                                .increment(10)
                                                .shiftIncrement(100)
                                                .min(minAmount)
                                                .max(maxAmount)
                                                .valueGetter(() -> maxFlowRate)
                                                .valueSetter(value -> maxFlowRate = value)
                                                .valueFormatter(UnitFormat.MILLIBUCKETS_PER_SECOND::format)
                                                .key(pylonKey(getKey() + "/max_flow_rate"))
                                                .reopenWindow(this::open)
                                                .build())
                                .build();
        }
}
