package io.github.pylonmc.pylon.content.machines.electricity.generation;

import io.github.pylonmc.pylon.PylonFluids;
import io.github.pylonmc.pylon.PylonKeys;
import io.github.pylonmc.pylon.content.components.FluidInputHatch;
import io.github.pylonmc.pylon.content.components.FluidOutputHatch;
import io.github.pylonmc.rebar.block.BlockStorage;
import io.github.pylonmc.rebar.block.MultiblockStructure;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.SimpleRebarMultiblock;
import io.github.pylonmc.rebar.block.interfaces.TickingRebarBlock;
import io.github.pylonmc.rebar.config.ConfigSection;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import io.github.pylonmc.rebar.waila.WailaDisplay;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class ThermalDifferenceGenerator extends RebarBlock implements
        SimpleRebarMultiblock,
        TickingRebarBlock {

    private static final Map<Biome, BiomeTemperature> BIOME_TEMPERATURES = ConfigSection.fromSettings(PylonKeys.THERMAL_DIFFERENCE_GENERATOR).getOrThrow(
            "biomes",
            ConfigAdapter.MAP.from(ConfigAdapter.BIOME, ConfigAdapter.ENUM.from(BiomeTemperature.class))
    );

    public static @NotNull BiomeTemperature getBiomeTemperature(@NotNull Biome biome) {
        return BIOME_TEMPERATURES.getOrDefault(biome, BiomeTemperature.NORMAL);
    }

    @Getter
    private double efficiency = 0;

    @Getter
    private final double baseRate = getSettingOrThrow("base-rate", ConfigAdapter.DOUBLE);

    @Getter
    private final double steamToWaterRatio = getSettingOrThrow("steam-to-water-ratio", ConfigAdapter.DOUBLE);

    @SuppressWarnings("unused")
    public ThermalDifferenceGenerator(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        setTickInterval(getSettingOrThrow("tick-interval", ConfigAdapter.INTEGER));
    }

    @SuppressWarnings("unused")
    public ThermalDifferenceGenerator(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    public void tick() {
        if (!isFormedAndFullyLoaded()) return;

        Location location = getBlock().getLocation();
        if (location.getWorld().getEnvironment() != World.Environment.NORMAL) return;

        FluidInputHatch inputHatch = getMultiblockComponentOrThrow(FluidInputHatch.class, "input");
        if (inputHatch.getFluidType() == null) return;
        FluidOutputHatch outputHatch = getMultiblockComponentOrThrow(FluidOutputHatch.class, "output");

        double secondsPassed = getTickInterval() / 20.0;
        double consumption = Math.min(baseRate * efficiency * secondsPassed, inputHatch.getFluidAmount());
        double production = Math.min(consumption * steamToWaterRatio, outputHatch.getFluidSpaceRemaining());
        double actualConsumption = production / steamToWaterRatio;

        inputHatch.removeFluid(actualConsumption);
        outputHatch.addFluid(PylonFluids.STEAM, production);
    }

    public static MultiblockStructure STRUCTURE = new MultiblockStructure()
            .add("input", 0, 0, 1, PylonKeys.FLUID_INPUT_HATCH)
            .add("output", 0, 0, -1, PylonKeys.FLUID_OUTPUT_HATCH)
            .add(0, -1, 0, PylonKeys.GEOTHERMAL_PIPE);

    @Override
    public @NotNull MultiblockStructure getStructure() {
        return STRUCTURE;
    }

    @Override
    public boolean isPartOfMultiblock(@NotNull Block otherBlock) {
        return SimpleRebarMultiblock.super.isPartOfMultiblock(otherBlock)
                || (getBlock().getX() == otherBlock.getX() && getBlock().getZ() == otherBlock.getZ() && getBlock().getY() > otherBlock.getY());
    }

    @Override
    public void onMultiblockFormed() {
        SimpleRebarMultiblock.super.onMultiblockFormed();
        getMultiblockComponentOrThrow(FluidInputHatch.class, "input").setAllowedFluid(PylonFluids.WATER);
        onMultiblockRefreshed();
    }

    @Override
    public void onMultiblockRefreshed() {
        efficiency = 0;
        if (getBlock().getWorld().getEnvironment() != World.Environment.NORMAL) return;
        Block bottom = getBlock().getRelative(BlockFace.DOWN);
        while (BlockStorage.isRebarBlock(bottom, PylonKeys.GEOTHERMAL_PIPE)) {
            bottom = bottom.getRelative(BlockFace.DOWN);
        }
        bottom = bottom.getRelative(BlockFace.UP);

        double bottomAddition = getBiomeTemperature(bottom.getComputedBiome()).getTemperature();
        double topAddition = getBiomeTemperature(getBlock().getComputedBiome()).getTemperature();
        double bottomTemp = baseTemperatureOf(bottom) + bottomAddition;
        double topTemp = baseTemperatureOf(getBlock()) + topAddition;
        efficiency = Math.abs(bottomTemp - topTemp);
    }

    /**
     * Returns a value such that the top of the world is 0 and the bottom is 1. Block y is minned to the surface.
     */
    private static double baseTemperatureOf(Block block) {
        World world = block.getWorld();
        int worldgenSurface = world.getHighestBlockYAt(block.getX(), block.getZ(), HeightMap.WORLD_SURFACE_WG);
        int y = Math.min(block.getY(), worldgenSurface);
        double scaled = (double) (y - world.getMinHeight()) / (world.getMaxHeight() - world.getMinHeight());
        return 1 - scaled;
    }

    @Override
    public @Nullable WailaDisplay getWaila(@NotNull Player player) {
        return WailaDisplay.of(this, player)
                .add(UnitFormat.MILLIBUCKETS_PER_SECOND.format(baseRate * efficiency).decimalPlaces(2));
    }

    @Getter
    @AllArgsConstructor
    public enum BiomeTemperature {
        FROZEN(-1),
        COLD(0.5),
        NORMAL(0),
        WARM(0.5),
        HOT(1);
        private final double temperature;
    }
}