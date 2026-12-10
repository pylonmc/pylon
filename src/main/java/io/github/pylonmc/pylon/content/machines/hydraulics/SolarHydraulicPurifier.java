package io.github.pylonmc.pylon.content.machines.hydraulics;

import io.github.pylonmc.pylon.PylonFluids;
import io.github.pylonmc.pylon.PylonKeys;
import io.github.pylonmc.rebar.block.MultiblockStructure;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.interfaces.DirectionalRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.FluidBufferRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.SimpleRebarMultiblock;
import io.github.pylonmc.rebar.block.interfaces.TickingRebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.fluid.FluidPointType;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.util.ProgressBar;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import io.github.pylonmc.rebar.waila.WailaDisplay;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;


public class SolarHydraulicPurifier extends RebarBlock implements
        SimpleRebarMultiblock,
        DirectionalRebarBlock,
        FluidBufferRebarBlock,
        HydraulicPurifier,
        TickingRebarBlock {

    public final double purificationSpeed = getSettingOrThrow("purification-speed", ConfigAdapter.DOUBLE);
    public final double purificationEfficiency = getSettingOrThrow("purification-efficiency", ConfigAdapter.DOUBLE);
    public final double buffer = getSettingOrThrow("buffer", ConfigAdapter.DOUBLE);
    public final double rainSpeedFraction = getSettingOrThrow("rain-speed-fraction", ConfigAdapter.DOUBLE);
    public final int lensLayers = getSettingOrThrow("lens-layers", ConfigAdapter.INTEGER);
    public final int tickInterval = getSettingOrThrow("tick-interval", ConfigAdapter.INTEGER);

    public static class Item extends RebarItem {

        public final double purificationSpeed = getSettingOrThrow("purification-speed", ConfigAdapter.DOUBLE);
        public final double purificationEfficiency = getSettingOrThrow("purification-efficiency", ConfigAdapter.DOUBLE);
        public final double buffer = getSettingOrThrow("buffer", ConfigAdapter.DOUBLE);
        public final double rainSpeedFraction = getSettingOrThrow("rain-speed-fraction", ConfigAdapter.DOUBLE);

        public Item(@NotNull ItemStack stack) {
            super(stack);
        }

        @Override
        public @NotNull List<RebarArgument> getPlaceholders() {
            return List.of(
                    RebarArgument.of("rain_speed_percentage", UnitFormat.PERCENT.format(rainSpeedFraction * 100)),
                    RebarArgument.of("purification_speed", UnitFormat.MILLIBUCKETS_PER_SECOND.format(purificationSpeed)),
                    RebarArgument.of("purification_efficiency", UnitFormat.PERCENT.format(purificationEfficiency * 100)),
                    RebarArgument.of("buffer", UnitFormat.MILLIBUCKETS.format(buffer))
            );
        }
    }

    @SuppressWarnings("unused")
    public SolarHydraulicPurifier(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        setTickInterval(tickInterval);
        setFacing(context.getFacing());
        createFluidPoint(FluidPointType.INPUT, BlockFace.NORTH, context, false);
        createFluidPoint(FluidPointType.OUTPUT, BlockFace.SOUTH, context, false);
        createFluidBuffer(PylonFluids.DIRTY_HYDRAULIC_FLUID, buffer, true, false);
        createFluidBuffer(PylonFluids.HYDRAULIC_FLUID, buffer, false, true);
    }

    @SuppressWarnings("unused")
    public SolarHydraulicPurifier(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    private static final Map<Integer, MultiblockStructure> STRUCTURE_CACHE = new HashMap<>();

    @Override
    public @NotNull MultiblockStructure getStructure() {
        return STRUCTURE_CACHE.computeIfAbsent(lensLayers, SolarHydraulicPurifier::createMultiblockStructure);
    }

    private static @NotNull MultiblockStructure createMultiblockStructure(int layers) {
        MultiblockStructure structure = new MultiblockStructure();

        structure.add(0, 1, 0, PylonKeys.COPPER_FRAMED_GLASS);
        structure.add(0, 2, 0, PylonKeys.COPPER_FRAMED_GLASS);
        int k = 0;
        while (k < layers) {
            structure.add(0, 3 + k, 0, PylonKeys.COPPER_FRAMED_GLASS);
            k += 1;
        }
        structure.add(0, 3 + k, 0, PylonKeys.QUARTZ_CAP);

        for (int j = 1; j < layers + 1; j++) {
            // straight
            for (int i = -j; i <= j; i++) {
                structure.add(i, 1, j*2, PylonKeys.SOLAR_LENS);
                structure.add(i, 1, -j*2, PylonKeys.SOLAR_LENS);
                structure.add(j*2, 1, i, PylonKeys.SOLAR_LENS);
                structure.add(-j*2, 1, i, PylonKeys.SOLAR_LENS);
            }

            // diagonal
            for (int i = 1; i <= j; i++) {
                structure.add(j + i - 1, 1, j*2 - i, PylonKeys.SOLAR_LENS);
                structure.add(j + i, 1, j*2 - i, PylonKeys.SOLAR_LENS);

                structure.add(-(j + i - 1), 1, j*2 - i, PylonKeys.SOLAR_LENS);
                structure.add(-(j + i), 1, j*2 - i, PylonKeys.SOLAR_LENS);

                structure.add(j + i - 1, 1, -(j*2 - i), PylonKeys.SOLAR_LENS);
                structure.add(j + i, 1, -(j*2 - i), PylonKeys.SOLAR_LENS);

                structure.add(-(j + i - 1), 1, -(j*2 - i), PylonKeys.SOLAR_LENS);
                structure.add(-(j + i), 1, -(j*2 - i), PylonKeys.SOLAR_LENS);
            }
        }

        return structure;
    }

    @Override
    public void tick() {
        if (!isFormedAndFullyLoaded() || !getBlock().getWorld().isDayTime()) {
            return;
        }

        double multiplier = getBlock().getWorld().isClearWeather() ? 1.0 : rainSpeedFraction;
        double toPurify = Math.min(
                // maximum amount of dirty hydraulic fluid that can be purified this tick
                purificationSpeed * multiplier * getTickInterval() / 20.0,
                Math.min(
                        // amount of dirty hydraulic fluid available
                        fluidAmount(PylonFluids.DIRTY_HYDRAULIC_FLUID),
                        // how much dirty hydraulic fluid can be converted without overflowing the hydraulic fluid buffer
                        fluidSpaceRemaining(PylonFluids.HYDRAULIC_FLUID) / purificationEfficiency
                )
        );

        removeFluid(PylonFluids.DIRTY_HYDRAULIC_FLUID, toPurify);
        addFluid(PylonFluids.HYDRAULIC_FLUID, toPurify * purificationEfficiency);
    }

    @Override
    public @Nullable WailaDisplay getWaila(@NotNull Player player) {
        return WailaDisplay.of(this, player)
                .add(ProgressBar.fluidContents(
                        PylonFluids.DIRTY_HYDRAULIC_FLUID,
                        fluidCapacity(PylonFluids.DIRTY_HYDRAULIC_FLUID),
                        fluidAmount(PylonFluids.DIRTY_HYDRAULIC_FLUID)
                ))
                .add(ProgressBar.fluidContents(
                        PylonFluids.HYDRAULIC_FLUID,
                        fluidCapacity(PylonFluids.HYDRAULIC_FLUID),
                        fluidAmount(PylonFluids.HYDRAULIC_FLUID)
                ));
    }
}
