package io.github.pylonmc.pylon.content.machines.hydraulics;

import io.github.pylonmc.pylon.PylonFluids;
import io.github.pylonmc.pylon.PylonKeys;
import io.github.pylonmc.pylon.content.components.FluidInputHatch;
import io.github.pylonmc.pylon.content.components.FluidOutputHatch;
import io.github.pylonmc.pylon.content.components.ItemOutputHatch;
import io.github.pylonmc.pylon.content.machines.simple.CoreDrill;
import io.github.pylonmc.rebar.block.MultiblockStructure;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.util.MachineUpdateReason;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;

public class HydraulicCoreDrill extends CoreDrill {

    public final int hydraulicFluidUsage = getSettingOrThrow("hydraulic-fluid-usage", ConfigAdapter.INTEGER);
    public final double hydraulicFluidPerRotation = hydraulicFluidUsage * rotationDuration / 20.0;

    private static final MultiblockStructure STRUCTURE = new MultiblockStructure()
            .add(0, 0, -1, PylonKeys.IRON_SUPPORT_BEAM)
            .add(0, -1, -1, PylonKeys.IRON_SUPPORT_BEAM)
            .add(0, -2, -1, PylonKeys.IRON_SUPPORT_BEAM)
            .add(0, 0, 1, PylonKeys.IRON_SUPPORT_BEAM)
            .add(0, -1, 1, PylonKeys.IRON_SUPPORT_BEAM)
            .add(0, -2, 1, PylonKeys.IRON_SUPPORT_BEAM)
            .add(0, -2, 3, Material.CAULDRON)

            .enableSymmetryX()
            .add(1, 0, 0, PylonKeys.IRON_SUPPORT_BEAM)
            .add(1, -1, 0, PylonKeys.IRON_SUPPORT_BEAM)
            .add(1, -2, 0, PylonKeys.IRON_SUPPORT_BEAM)
            .add(1, -2, -1, PylonKeys.BRONZE_GRATING)
            .add(1, -2, 1, PylonKeys.BRONZE_GRATING)
            .add(1, -2, 2, PylonKeys.BRONZE_GRATING)
            .disableSymmetryX()

            .add("item_output", 0, -1, 3, PylonKeys.ITEM_OUTPUT_HATCH)
            .add("fluid_input", 1, -2, 3, PylonKeys.FLUID_INPUT_HATCH)
            .add("fluid_output", -1, -2, 3, PylonKeys.FLUID_OUTPUT_HATCH);

    public static class Item extends CoreDrill.Item {

        public final int hydraulicFluidUsage = getSettingOrThrow("hydraulic-fluid-usage", ConfigAdapter.INTEGER);

        public Item(@NotNull ItemStack stack) {
            super(stack);
        }

        @Override
        public @NotNull List<RebarArgument> getPlaceholders() {
            List<RebarArgument> placeholders = new ArrayList<>(super.getPlaceholders());
            placeholders.add(RebarArgument.of("hydraulic-fluid-usage", UnitFormat.MILLIBUCKETS_PER_SECOND.format(hydraulicFluidUsage)));
            return placeholders;
        }
    }

    @SuppressWarnings("unused")
    public HydraulicCoreDrill(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
    }

    @SuppressWarnings("unused")
    public HydraulicCoreDrill(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    public @NotNull MultiblockStructure getStructure() {
        return STRUCTURE;
    }

    @Override
    public void tick() {
        if (!isFormedAndFullyLoaded()) {
            return;
        }

        FluidInputHatch inputHatch = getMultiblockComponentOrThrow(FluidInputHatch.class, "fluid_input");
        FluidOutputHatch outputHatch = getMultiblockComponentOrThrow(FluidOutputHatch.class, "fluid_output");
        ItemOutputHatch itemOutputHatch = getMultiblockComponentOrThrow(ItemOutputHatch.class, "item_output");

        if (inputHatch.getFluidAmount() < hydraulicFluidPerRotation
                || outputHatch.getFluidSpaceRemaining() < hydraulicFluidPerRotation
                || !itemOutputHatch.inventory.canHold(output)
        ) {
            return;
        }

        inputHatch.removeFluid(hydraulicFluidPerRotation);
        outputHatch.addFluid(hydraulicFluidPerRotation);

        if (!isProcessing()) {
            startCycle();
        }

        super.tick();
    }

    @Override
    public void onProcessFinished() {
        getMultiblockComponentOrThrow(ItemOutputHatch.class, "item_output")
                .inventory
                .addItem(new MachineUpdateReason(), output);
    }

    @Override
    public void onMultiblockFormed() {
        super.onMultiblockFormed();
        getMultiblockComponentOrThrow(FluidInputHatch.class, "fluid_input")
                .setAllowedFluid(PylonFluids.HYDRAULIC_FLUID);
        getMultiblockComponentOrThrow(FluidOutputHatch.class, "fluid_output")
                .setFluidType(PylonFluids.DIRTY_HYDRAULIC_FLUID);
    }
}
