package io.github.pylonmc.pylon.content.machines.hydraulics;

import com.destroystokyo.paper.ParticleBuilder;
import io.github.pylonmc.pylon.Pylon;
import io.github.pylonmc.pylon.PylonFluids;
import io.github.pylonmc.pylon.PylonKeys;
import io.github.pylonmc.pylon.content.components.FluidInputHatch;
import io.github.pylonmc.pylon.content.components.FluidOutputHatch;
import io.github.pylonmc.pylon.content.components.LiseletteCollector;
import io.github.pylonmc.pylon.util.PylonUtils;
import io.github.pylonmc.rebar.block.MultiblockStructure;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.interfaces.DirectionalRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.SimpleRebarMultiblock;
import io.github.pylonmc.rebar.block.interfaces.TickingRebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import java.util.List;
import java.util.Random;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;


public class LiseletteHydraulicPurifier extends RebarBlock implements
        SimpleRebarMultiblock,
        DirectionalRebarBlock,
        HydraulicPurifier,
        TickingRebarBlock {

    private static final Random RANDOM = new Random();

    public static final List<String> COLLECTOR_LABELS = List.of(
            "collector_1",
            "collector_2",
            "collector_3",
            "collector_4",
            "collector_5",
            "collector_6",
            "collector_7",
            "collector_8"
    );

    private static final MultiblockStructure STRUCTURE = new MultiblockStructure()
            .add(0, -1, 0, PylonKeys.STEEL_SUPPORT_BEAM)
            .add(0, -2, 0, PylonKeys.STEEL_SUPPORT_BEAM)
            .add(0, -3, 0, PylonKeys.STEEL_SUPPORT_BEAM)
            .add("fluid_output", 1, -3, 0, PylonKeys.FLUID_OUTPUT_HATCH)
            .add("fluid_input", -1, -3, 0, PylonKeys.FLUID_INPUT_HATCH)
            .add(0, 1, 0, PylonKeys.STEEL_SUPPORT_BEAM)
            .add(0, 2, 0, PylonKeys.STEEL_SUPPORT_BEAM)
            .add(1, 2, 0, PylonKeys.COPPER_FRAMED_GLASS)
            .add(-1, 2, 0, PylonKeys.COPPER_FRAMED_GLASS)
            .add("collector_1", 3, 0, 0, PylonKeys.LISELETTE_COLLECTOR)
            .add("collector_2", 2, 0, 2, PylonKeys.LISELETTE_COLLECTOR)
            .add("collector_3", 0, 0, 3, PylonKeys.LISELETTE_COLLECTOR)
            .add("collector_4", -2, 0, 2, PylonKeys.LISELETTE_COLLECTOR)
            .add("collector_5", -3, 0, 0, PylonKeys.LISELETTE_COLLECTOR)
            .add("collector_6", -2, 0, -2, PylonKeys.LISELETTE_COLLECTOR)
            .add("collector_7", 0, 0, -3, PylonKeys.LISELETTE_COLLECTOR)
            .add("collector_8", 2, 0, -2, PylonKeys.LISELETTE_COLLECTOR);

    public final double maxFluidPurifiedPerStrike = getSettingOrThrow("max-fluid-purified-per-strike", ConfigAdapter.DOUBLE);
    public final double strikeChance = getSettingOrThrow("strike-chance", ConfigAdapter.DOUBLE);
    public final double purificationEfficiency = getSettingOrThrow("purification-efficiency", ConfigAdapter.DOUBLE);
    public final int tickInterval = getSettingOrThrow("tick-interval", ConfigAdapter.INTEGER);
    public final int maxHeight = getSettingOrThrow("max-height", ConfigAdapter.INTEGER);

    public static class Item extends RebarItem {

        public final double maxFluidPurifiedPerStrike = getSettingOrThrow("max-fluid-purified-per-strike", ConfigAdapter.DOUBLE);
        public final double strikeChance = getSettingOrThrow("strike-chance", ConfigAdapter.DOUBLE);
        public final double purificationEfficiency = getSettingOrThrow("purification-efficiency", ConfigAdapter.DOUBLE);
        public final int tickInterval = getSettingOrThrow("tick-interval", ConfigAdapter.INTEGER);
        public final int maxHeight = getSettingOrThrow("max-height", ConfigAdapter.INTEGER);

        public Item(@NotNull ItemStack stack) {
            super(stack);
        }

        @Override
        public @NotNull List<RebarArgument> getPlaceholders() {
            return List.of(
                    RebarArgument.of("max-purification-speed", UnitFormat.MILLIBUCKETS_PER_SECOND.format(maxFluidPurifiedPerStrike * strikeChance * 20 / tickInterval).decimalPlaces(0)),
                    RebarArgument.of("purification-efficiency", UnitFormat.PERCENT.format(purificationEfficiency * 100)),
                    RebarArgument.of("max-height", maxHeight)
            );
        }
    }

    @SuppressWarnings("unused")
    public LiseletteHydraulicPurifier(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        setTickInterval(tickInterval);
        setFacing(context.getFacing());
    }

    @SuppressWarnings("unused")
    public LiseletteHydraulicPurifier(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    public @NotNull MultiblockStructure getStructure() {
        return STRUCTURE;
    }

    @Override
    public void onMultiblockFormed() {
        SimpleRebarMultiblock.super.onMultiblockFormed();
        getMultiblockComponentOrThrow(FluidInputHatch.class, "fluid_input").setAllowedFluid(PylonFluids.DIRTY_HYDRAULIC_FLUID);
        getMultiblockComponentOrThrow(FluidOutputHatch.class, "fluid_output").setFluidType(PylonFluids.HYDRAULIC_FLUID);
    }

    @Override
    public void tick() {
        if (!isFormedAndFullyLoaded()) {
            return;
        }

        if (getBlock().getY() > maxHeight) {
            return;
        }

        FluidInputHatch inputHatch = getMultiblockComponentOrThrow(FluidInputHatch.class, "fluid_input");
        FluidOutputHatch outputHatch = getMultiblockComponentOrThrow(FluidOutputHatch.class, "fluid_output");

        if (RANDOM.nextDouble() < strikeChance) {
            int collectorIndex = RANDOM.nextInt(COLLECTOR_LABELS.size() - 1);
            String collectorLabel = COLLECTOR_LABELS.get(collectorIndex);
            Location collectorLocation = getMultiblockBlockOrThrow(collectorLabel).getLocation().toCenterLocation();
            new ParticleBuilder(Particle.PORTAL)
                    .speed(0.5)
                    .count(100)
                    .location(collectorLocation)
                    .spawn();

            Bukkit.getScheduler().runTaskLater(Pylon.getInstance(), () -> {
                if (!isChunkLoaded()) {
                    return;
                }
                PylonUtils.drawParticleLine(
                        getBlock().getLocation().toCenterLocation(),
                        collectorLocation,
                        0.1,
                        location -> new ParticleBuilder(Particle.END_ROD)
                                .location(location)
                                .speed(0)
                                .spawn()
                );
                double speed = 1.0 - ((double) getBlock().getY() + 64) / (maxHeight + 64);
                double toPurify = Math.min(
                        speed * maxFluidPurifiedPerStrike,
                        Math.min(
                                inputHatch.getFluidAmount(),
                                outputHatch.getFluidSpaceRemaining() / purificationEfficiency
                        )
                );
                inputHatch.removeFluid(toPurify);
                outputHatch.addFluid(toPurify * purificationEfficiency);
            }, 45);

            for (int i = 0; i < 15; i++) {
                int j = i;
                Bukkit.getScheduler().runTaskLater(Pylon.getInstance(), () -> {
                    if (!isChunkLoaded()) {
                        return;
                    }
                    getMultiblockComponentOrThrow(LiseletteCollector.class, collectorLabel)
                            .getHeldEntityOrThrow(ItemDisplay.class, "shell")
                            .setBrightness(new Display.Brightness(j, 0));
                }, 45 + i);
            }
        }
    }
}
