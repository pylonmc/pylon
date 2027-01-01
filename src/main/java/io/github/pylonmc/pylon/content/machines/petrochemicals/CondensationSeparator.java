package io.github.pylonmc.pylon.content.machines.petrochemicals;

import com.destroystokyo.paper.ParticleBuilder;
import io.github.pylonmc.pylon.Pylon;
import io.github.pylonmc.pylon.PylonFluids;
import io.github.pylonmc.pylon.PylonKeys;
import io.github.pylonmc.pylon.api.CoolantProperty;
import io.github.pylonmc.pylon.content.components.CondensationChamber;
import io.github.pylonmc.pylon.content.components.FluidInputHatch;
import io.github.pylonmc.pylon.content.components.FluidOutputHatch;
import io.github.pylonmc.pylon.recipes.CondensationSeparatorRecipe;
import io.github.pylonmc.rebar.block.MultiblockStructure;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.SimpleRebarMultiblock;
import io.github.pylonmc.rebar.block.interfaces.TickingRebarBlock;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.fluid.RebarFluid;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.recipe.ingredient.FluidWithAmount;
import io.github.pylonmc.rebar.registry.RebarRegistry;
import io.github.pylonmc.rebar.util.RebarUtils;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import io.github.pylonmc.rebar.util.position.BlockPosition;
import kotlin.Pair;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

import java.util.List;
import java.util.Random;

public class CondensationSeparator extends RebarBlock implements SimpleRebarMultiblock, TickingRebarBlock {

    private static final Random RANDOM = new Random();

    private static final MultiblockStructure STRUCTURE = new MultiblockStructure()
            // Left side
            .add("steam_input", -1, 0, 0, PylonKeys.FLUID_INPUT_HATCH)
            .add("coolant_input", -1, 0, 1, PylonKeys.FLUID_INPUT_HATCH)
            .add("output_1", -1, 0, 7, PylonKeys.FLUID_OUTPUT_HATCH)
            .add("output_2", -1, 0, 5, PylonKeys.FLUID_OUTPUT_HATCH)
            .add("output_3", -1, 0, 3, PylonKeys.FLUID_OUTPUT_HATCH)

            // Center
            .add(0, 0, 1, PylonKeys.BRONZE_FOUNDATION)
            .add(0, 0, 2, PylonKeys.BRONZE_FOUNDATION)
            .add(0, 0, 3, PylonKeys.BRONZE_FOUNDATION)
            .add(0, 0, 4, PylonKeys.BRONZE_FOUNDATION)
            .add(0, 0, 5, PylonKeys.BRONZE_FOUNDATION)
            .add(0, 0, 6, PylonKeys.BRONZE_FOUNDATION)
            .add(0, 0, 7, PylonKeys.BRONZE_FOUNDATION)
            .add(0, 0, 8, PylonKeys.BRONZE_FOUNDATION)
            .add("fluid_input", 0, 0, 9, PylonKeys.FLUID_INPUT_HATCH)
            .add(0, 1, 0, PylonKeys.IRON_SUPPORT_BEAM)
            .add(0, 1, 1, PylonKeys.IRON_SUPPORT_BEAM)
            .add(0, 1, 2, PylonKeys.IRON_SUPPORT_BEAM)
            .add(0, 1, 3, PylonKeys.IRON_SUPPORT_BEAM)
            .add(0, 1, 4, PylonKeys.IRON_SUPPORT_BEAM)
            .add(0, 1, 5, PylonKeys.IRON_SUPPORT_BEAM)
            .add(0, 1, 6, PylonKeys.IRON_SUPPORT_BEAM)
            .add(0, 1, 7, PylonKeys.IRON_SUPPORT_BEAM)
            .add(0, 1, 8, PylonKeys.IRON_SUPPORT_BEAM)
            .add("smokestack_cap_1", 0, 2, 7, PylonKeys.SMOKESTACK_CAP)
            .add("smokestack_cap_2", 0, 2, 5, PylonKeys.SMOKESTACK_CAP)
            .add("smokestack_cap_3", 0, 2, 3, PylonKeys.SMOKESTACK_CAP)
            .add(0, 2, 0, PylonKeys.REINFORCED_GLASS_CASING)
            .add(0, 2, 1, PylonKeys.REINFORCED_GLASS_CASING)

            // Right side
            .add(1, 0, 0, PylonKeys.STEEL_SUPPORT_BEAM)
            .add(1, 0, 1, PylonKeys.STEEL_SUPPORT_BEAM)
            .add(1, 1, 0, PylonKeys.STEEL_SUPPORT_BEAM)
            .add(1, 1, 1, PylonKeys.STEEL_SUPPORT_BEAM)
            .add(1, 2, 0, PylonKeys.REINFORCED_GLASS_CASING)
            .add(1, 2, 1, PylonKeys.REINFORCED_GLASS_CASING)
            .add(1, 0, 7, PylonKeys.STEEL_FOUNDATION)
            .add("chamber_1", 1, 1, 7, PylonKeys.CONDENSATION_CHAMBER)
            .add(2, 0, 7, PylonKeys.THERMAL_CONTROLLER)
            .add(1, 0, 5, PylonKeys.STEEL_FOUNDATION)
            .add("chamber_2", 1, 1, 5, PylonKeys.CONDENSATION_CHAMBER)
            .add(2, 0, 5, PylonKeys.THERMAL_CONTROLLER)
            .add(1, 0, 3, PylonKeys.STEEL_FOUNDATION)
            .add("chamber_3", 1, 1, 3, PylonKeys.CONDENSATION_CHAMBER)
            .add(2, 0, 3, PylonKeys.THERMAL_CONTROLLER)

            // Plating
            .add(1, 1, 2, PylonKeys.REINFORCED_PLATING)
            .enableSymmetryX()
            .add(1, 0, 2, PylonKeys.REINFORCED_PLATING)
            .add(1, 0, 4, PylonKeys.REINFORCED_PLATING)
            .add(1, 0, 6, PylonKeys.REINFORCED_PLATING)
            .add(1, 0, 8, PylonKeys.REINFORCED_PLATING)
            .add(1, 1, 8, PylonKeys.REINFORCED_PLATING)
            .add(1, 0, 9, PylonKeys.REINFORCED_PLATING)
            .add(1, 1, 9, PylonKeys.REINFORCED_PLATING);

    private final double steamUsage = getSettingOrThrow("steam-usage", ConfigAdapter.DOUBLE);
    private final double coolantUsage = getSettingOrThrow("coolant-usage", ConfigAdapter.DOUBLE);
    public final int tickInterval = getSettingOrThrow("tick-interval", ConfigAdapter.INTEGER);

    private @Nullable CondensationSeparatorRecipe lastRecipe;

    public static class Item extends RebarItem {

        private final double steamUsage = getSettingOrThrow("steam-usage", ConfigAdapter.DOUBLE);
        private final double coolantUsage = getSettingOrThrow("coolant-usage", ConfigAdapter.DOUBLE);

        public Item(@NotNull ItemStack stack) {
            super(stack);
        }

        @Override
        public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
            return List.of(
                    RebarArgument.of("steam-usage", UnitFormat.MILLIBUCKETS_PER_SECOND.format(steamUsage)),
                    RebarArgument.of("coolant-usage", UnitFormat.MILLIBUCKETS_PER_SECOND.format(coolantUsage))
            );
        }
    }

    public CondensationSeparator(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        setTickInterval(tickInterval);
        setFacing(context.getFacing());
    }

    public CondensationSeparator(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    public @NotNull MultiblockStructure getStructure() {
        return STRUCTURE;
    }

    @Override
    public void onMultiblockFormed() {
        SimpleRebarMultiblock.super.onMultiblockFormed();
        List<RebarFluid> coolants = RebarRegistry.FLUIDS.stream()
                .filter(fluid -> fluid.hasProperty(CoolantProperty.class))
                .toList();
        getMultiblockComponentOrThrow(FluidInputHatch.class, "fluid_input")
                .setAllowedFluids(CondensationSeparatorRecipe.getAllInputs());
        getMultiblockComponentOrThrow(FluidInputHatch.class, "steam_input")
                .setAllowedFluid(PylonFluids.STEAM);
        getMultiblockComponentOrThrow(FluidInputHatch.class, "coolant_input")
                .setAllowedFluids(coolants);
    }

    @Override
    public void onMultiblockUnformed(boolean partUnloaded) {
        SimpleRebarMultiblock.super.onMultiblockUnformed(partUnloaded);
        setPlayChamberAnimations(false);
    }

    @Override
    public void tick() {
        if (!isFormedAndFullyLoaded()) {
            return;
        }

        // Hatches
        FluidInputHatch fluidInput = getMultiblockComponentOrThrow(FluidInputHatch.class, "fluid_input");
        FluidInputHatch coolantInput = getMultiblockComponentOrThrow(FluidInputHatch.class, "coolant_input");
        FluidInputHatch steamInput = getMultiblockComponentOrThrow(FluidInputHatch.class, "steam_input");
        FluidOutputHatch output1 = getMultiblockComponentOrThrow(FluidOutputHatch.class, "output_1");
        FluidOutputHatch output2 = getMultiblockComponentOrThrow(FluidOutputHatch.class, "output_2");
        FluidOutputHatch output3 = getMultiblockComponentOrThrow(FluidOutputHatch.class, "output_3");

        // Coolant mutliplier
        RebarFluid coolantType = coolantInput.getFluidType();
        if (coolantType == null) {
            setPlayChamberAnimations(false);
            return;
        }

        if (!coolantType.hasProperty(CoolantProperty.class)) {
            return;
        }

        double coolantMultiplier = coolantType.getProperty(CoolantProperty.class).multiplier();

        // Determine recipe
        CondensationSeparatorRecipe recipe = null;
        if (lastRecipe != null && lastRecipe.input().matches(fluidInput.getFluidType(), fluidInput.getFluidAmount())) {
            recipe = lastRecipe;
        }
        if (recipe == null) {
            for (CondensationSeparatorRecipe otherRecipe : CondensationSeparatorRecipe.RECIPE_TYPE) {
                if (otherRecipe.input().matches(fluidInput.getFluidType(), fluidInput.getFluidAmount())) {
                    recipe = otherRecipe;
                    break;
                }
            }
        }
        lastRecipe = recipe;

        if (recipe == null) {
            setPlayChamberAnimations(false);
            return;
        }

        List<Pair<FluidOutputHatch, FluidWithAmount>> outputs = List.of(
                new Pair<>(output1, recipe.output1()),
                new Pair<>(output2, recipe.output2()),
                new Pair<>(output3, recipe.output3())
        );

        // Check that outputs have correct fluids already or are empty
        for (Pair<FluidOutputHatch, FluidWithAmount> output : outputs) {
            FluidOutputHatch outputHatch = output.getFirst();
            FluidWithAmount outputFluid = output.getSecond();
            if (outputHatch != null && outputFluid != null ) {
                boolean isCorrectFluid = outputHatch.getFluidType() == outputFluid.fluid();
                if (!isCorrectFluid) {
                    if (outputHatch.getFluidAmount() > 1.0e-6) {
                        setPlayChamberAnimations(false);
                        return;
                    }
                    outputHatch.setFluidType(outputFluid.fluid());
                }
            }
        }

        // Check what proportion of the recipe we can process
        double maxProportion = coolantMultiplier / getTicksPerSecond();
        double proportion = maxProportion;
        proportion = Math.min(proportion, fluidInput.getFluidAmount() / (maxProportion * recipe.input().getAmount()));
        proportion = Math.min(proportion, coolantInput.getFluidAmount() / (maxProportion * coolantUsage));
        proportion = Math.min(proportion, steamInput.getFluidAmount() / (maxProportion * steamUsage));
        for (Pair<FluidOutputHatch, FluidWithAmount> output : outputs) {
            FluidOutputHatch outputHatch = output.getFirst();
            FluidWithAmount outputFluid = output.getSecond();
            if (outputFluid != null) {
                proportion = Math.min(proportion, outputHatch.getFluidSpaceRemaining() / (maxProportion * outputFluid.amount()));
            }
        }
        if (proportion < 1.0e-6) {
            setPlayChamberAnimations(false);
            return;
        }

        // Process recipe
        fluidInput.removeFluid(proportion * recipe.input().getAmount());
        coolantInput.removeFluid(proportion * coolantUsage);
        steamInput.removeFluid(proportion * steamUsage);
        for (Pair<FluidOutputHatch, FluidWithAmount> output : outputs) {
            FluidOutputHatch outputHatch = output.getFirst();
            FluidWithAmount outputFluid = output.getSecond();
            if (outputFluid != null) {
                outputHatch.addFluid(proportion * outputFluid.amount());
            }
        }

        // Chamber animations and particles
        setPlayChamberAnimations(true);

        for (int i = 0; i < 3; i++) {
            CondensationChamber chamber = getMultiblockComponentOrThrow(CondensationChamber.class, "chamber_" + (i+1));
            if (chamber.isGoingDown()) {
                Location location = getMultiblockComponentOrThrow("smokestack_cap_" + (i+1))
                        .getBlock()
                        .getLocation()
                        .toCenterLocation()
                        .add(0, -0.2, 0);
                for (int j = 0; j < getTickInterval(); j++) {
                    Bukkit.getScheduler().runTaskLater(Pylon.getInstance(), () -> {
                        if (new BlockPosition(location).isChunkLoaded()) {
                            new ParticleBuilder(Particle.WHITE_SMOKE)
                                    .location(location)
                                    .offset(0.05, 0.0, 0.05)
                                    .count(5)
                                    .speed(0)
                                    .spawn();
                        }
                    }, j);
                }
            }
        }

        // Chimney particles
        Location location = getBlock()
                .getLocation()
                .toCenterLocation()
                .add(Vector.fromJOML(RebarUtils.rotateVectorToFace(new Vector3d(0.5, 2.3, 0.5), getFacing())));
        new ParticleBuilder(Particle.SMOKE)
                .location(location)
                .offset(0.2, 0.0, 0.2)
                .count(RANDOM.nextInt(8, 20))
                .speed(0)
                .spawn();
    }

    private void setPlayChamberAnimations(boolean playChamberAnimations) {
        for (int i = 0; i < 3; i++) {
            getMultiblockComponentOrThrow(CondensationChamber.class, "chamber_" + (i+1))
                    .setPlayAnimation(playChamberAnimations);
        }
    }
}
