package io.github.pylonmc.pylon.content.machines.hydraulics;

import io.github.pylonmc.pylon.PylonFluids;
import io.github.pylonmc.pylon.PylonItems;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockBreakContext;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.*;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.fluid.FluidPointType;
import io.github.pylonmc.rebar.fluid.RebarFluid;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.logistics.LogisticGroupType;
import io.github.pylonmc.rebar.util.MachineUpdateReason;
import io.github.pylonmc.rebar.util.ProgressBar;
import io.github.pylonmc.rebar.util.RebarUtils;
import io.github.pylonmc.rebar.util.gui.GuiItems;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import io.github.pylonmc.rebar.waila.WailaDisplay;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import lombok.Getter;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import xyz.xenondevs.invui.gui.Gui;
import xyz.xenondevs.invui.inventory.VirtualInventory;

public class MagneticHydraulicPurifier extends RebarBlock implements
        DirectionalRebarBlock,
        FluidBufferRebarBlock,
        GuiRebarBlock,
        VirtualInventoryRebarBlock,
        LogisticRebarBlock {

    @Getter
    private final double buffer = getSettingOrThrow("buffer", ConfigAdapter.DOUBLE);

    @Getter
    private final double dustPerBucket = getSettingOrThrow("dust-per-bucket", ConfigAdapter.DOUBLE);

    public static class Item extends RebarItem {

        public final double buffer = getSettingOrThrow("buffer", ConfigAdapter.DOUBLE);

        public Item(@NotNull ItemStack stack) {
            super(stack);
        }

        @Override
        public @NotNull List<RebarArgument> getPlaceholders() {
            return List.of(
                    RebarArgument.of("buffer", UnitFormat.MILLIBUCKETS.format(buffer))
            );
        }
    }

    @SuppressWarnings("unused")
    public MagneticHydraulicPurifier(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        setFacing(context.getFacing());
        createFluidPoint(FluidPointType.INPUT, BlockFace.UP);
        createFluidPoint(FluidPointType.OUTPUT, BlockFace.DOWN);
        createFluidBuffer(PylonFluids.HYDRAULIC_FLUID, buffer, false, true);
    }

    @SuppressWarnings("unused")
    public MagneticHydraulicPurifier(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    private final VirtualInventory inventory = new VirtualInventory(1);

    @Override
    public @NotNull Map<String, VirtualInventory> getVirtualInventories() {
        return Map.of("inventory", inventory);
    }

    @Override
    public void postInitialise() {
        createLogisticGroup("output", LogisticGroupType.OUTPUT, inventory);
        inventory.addPreUpdateHandler(RebarUtils.DISALLOW_PLAYERS_FROM_ADDING_ITEMS_HANDLER);
    }

    @Override
    public void onBlockBreak(@NotNull List<@NotNull ItemStack> drops, @NotNull BlockBreakContext context) {
        FluidBufferRebarBlock.super.onBlockBreak(drops, context);
        VirtualInventoryRebarBlock.super.onBlockBreak(drops, context);
    }

    @Override
    public double fluidAmountRequested(@NotNull RebarFluid fluid) {
        if (fluid == PylonFluids.DIRTY_HYDRAULIC_FLUID) {
            return fluidSpaceRemaining(PylonFluids.HYDRAULIC_FLUID);
        } else {
            return 0;
        }
    }

    @Override
    public void onFluidAdded(@NotNull RebarFluid fluid, double amount) {
        int dustAmount = getRandomDustAmount(amount);
        if (dustAmount > 0) {
            inventory.addItem(new MachineUpdateReason(), PylonItems.IRON_DUST.asQuantity(dustAmount));
        }
        addFluid(PylonFluids.HYDRAULIC_FLUID, amount);
    }

    private int getRandomDustAmount(double addedFluid) {
        // poisson distribution go brr
        double lambda = addedFluid * (dustPerBucket / 1000.0);

        int result = 0;
        double probability = Math.exp(-lambda);
        double cumulative = probability;

        double random = ThreadLocalRandom.current().nextDouble();

        while (random > cumulative) {
            result++;
            probability *= lambda / result;
            cumulative += probability;
        }

        return result;
    }

    @Override
    public @NotNull Gui createGui() {
        return Gui.builder()
                .setStructure("# # # # . # # # #")
                .addIngredient('.', inventory)
                .addIngredient('#', GuiItems.background())
                .build();
    }

    @Override
    public @Nullable WailaDisplay getWaila(@NotNull Player player) {
        return WailaDisplay.of(this, player)
                .add(ProgressBar.fluidContentsWithName(PylonFluids.HYDRAULIC_FLUID, buffer, fluidAmount(PylonFluids.HYDRAULIC_FLUID)));
    }
}