package io.github.pylonmc.pylon.content.machines.diesel.machines;

import com.destroystokyo.paper.ParticleBuilder;
import io.github.pylonmc.pylon.PylonFluids;
import io.github.pylonmc.pylon.PylonKeys;
import io.github.pylonmc.pylon.content.components.FluidInputHatch;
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
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;


public class DieselCoreDrill extends CoreDrill {

    public final int dieselUsage = getSettingOrThrow("diesel-usage", ConfigAdapter.INTEGER);
    public final double dieselPerRotation = dieselUsage * rotationDuration / 20.0;

    private static final MultiblockStructure STRUCTURE = new MultiblockStructure()
            .add(0, 0, 1, PylonKeys.SMOKESTACK_RING)
            .add(0, 0, -1, PylonKeys.STEEL_SUPPORT_BEAM)

            .add(0, -1, 1, PylonKeys.SMOKESTACK_RING)
            .add(0, -1, -1, PylonKeys.STEEL_SUPPORT_BEAM)

            .add(0, -2, 1, PylonKeys.SMOKESTACK_RING)
            .add(0, -2, -1, PylonKeys.STEEL_SUPPORT_BEAM)

            .add(0, -3, 0, PylonKeys.BRONZE_FOUNDATION)
            .add(0, -3, 1, PylonKeys.BRONZE_FOUNDATION)

            .enableSymmetryX()
            .add(1, 0, 0, PylonKeys.STEEL_SUPPORT_BEAM)
            .add(1, -1, 0, PylonKeys.STEEL_SUPPORT_BEAM)
            .add(1, -2, 0, PylonKeys.STEEL_SUPPORT_BEAM)
            .add(1, -2, 1, PylonKeys.BRONZE_GRATING)
            .add(1, -2, -1, PylonKeys.BRONZE_GRATING)
            .add(1, -3, 0, PylonKeys.BRONZE_FOUNDATION)
            .add(1, -3, 1, PylonKeys.BRONZE_GRATING)
            .add(1, -3, -1, PylonKeys.BRONZE_GRATING)
            .add(1, -3, 2, PylonKeys.BRONZE_GRATING)
            .disableSymmetryX()

            .add("smokestack_cap", 0, 1, 1, PylonKeys.SMOKESTACK_CAP)
            .add("item_output", 0, -3, -1, PylonKeys.ITEM_OUTPUT_HATCH)
            .add("fluid_input", 0, -3, 2, PylonKeys.FLUID_INPUT_HATCH);

    public static class Item extends CoreDrill.Item {

        public final int dieselUsage = getSettingOrThrow("diesel-usage", ConfigAdapter.INTEGER);

        public Item(@NotNull ItemStack stack) {
            super(stack);
        }

        @Override
        public @NotNull List<RebarArgument> getPlaceholders() {
            List<RebarArgument> placeholders = new ArrayList<>(super.getPlaceholders());
            placeholders.add(RebarArgument.of("diesel-usage", UnitFormat.MILLIBUCKETS_PER_SECOND.format(dieselUsage)));
            return placeholders;
        }
    }

    @SuppressWarnings("unused")
    public DieselCoreDrill(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
    }

    @SuppressWarnings("unused")
    public DieselCoreDrill(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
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

        if (!isProcessing()) {
            startCycle();
            return;
        }

        FluidInputHatch fluidInputHatch = getMultiblockComponentOrThrow(FluidInputHatch.class, "fluid_input");
        ItemOutputHatch itemOutputHatch = getMultiblockComponentOrThrow(ItemOutputHatch.class, "item_output");

        if (fluidInputHatch.getFluidAmount() < dieselPerRotation || !itemOutputHatch.inventory.canHold(output)) {
            return;
        }

        fluidInputHatch.removeFluid(dieselPerRotation);

        new ParticleBuilder(Particle.CAMPFIRE_COSY_SMOKE)
                .location(getMultiblockBlock("smokestack_cap").getLocation().toCenterLocation())
                .offset(0, 1, 0)
                .count(0)
                .speed(0.05)
                .spawn();

        super.tick();

        if (!isProcessing()) {
            startCycle();
        }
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
                .setAllowedFluid(PylonFluids.BIODIESEL);
    }
}
