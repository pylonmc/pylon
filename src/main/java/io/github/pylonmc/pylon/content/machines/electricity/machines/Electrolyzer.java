package io.github.pylonmc.pylon.content.machines.electricity.machines;

import io.github.pylonmc.pylon.PylonKeys;
import io.github.pylonmc.pylon.content.components.FluidInputHatch;
import io.github.pylonmc.pylon.content.components.FluidOutputHatch;
import io.github.pylonmc.pylon.recipes.ElectrolysisRecipe;
import io.github.pylonmc.rebar.block.MultiblockStructure;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.DirectionalRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.SimpleElectricRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.SimpleRebarMultiblock;
import io.github.pylonmc.rebar.block.interfaces.TickingRebarBlock;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.electricity.nodes.ElectricNodeType;
import io.github.pylonmc.rebar.fluid.RebarFluid;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import io.github.pylonmc.rebar.waila.WailaDisplay;

import java.util.List;

import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

public class Electrolyzer extends RebarBlock implements
        TickingRebarBlock,
        DirectionalRebarBlock,
        SimpleElectricRebarBlock,
        SimpleRebarMultiblock {

    public static MultiblockStructure STRUCTURE = new MultiblockStructure()
            .add("input", 0, -1, 2, PylonKeys.FLUID_INPUT_HATCH)
            .add("output1", -1, -1, 2, PylonKeys.FLUID_OUTPUT_HATCH)
            .add("output1", 1, -1, 2, PylonKeys.FLUID_OUTPUT_HATCH);

    static {
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = 0; z <= 1; z++) {
                    if (x == 0 && y == 0 && z == 0) continue;
                    STRUCTURE.add(x, y, z, PylonKeys.COPPER_COIL);
                }
            }
        }
    }

    @Getter
    private final double fluidPerSecond = getSettingOrThrow("fluid-per-second", ConfigAdapter.DOUBLE);

    public static class Item extends RebarItem {

        @Getter
        private final double powerUsage = getSettingOrThrow("power-usage", ConfigAdapter.DOUBLE);

        @Getter
        private final double fluidPerSecond = getSettingOrThrow("fluid-per-second", ConfigAdapter.DOUBLE);

        @SuppressWarnings("unused")
        public Item(@NotNull ItemStack stack) {
            super(stack);
        }

        @Override
        public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
            return List.of(
                    RebarArgument.of("power", UnitFormat.WATTS.format(powerUsage).decimalPlaces(2).selectPrefixAndRescale()),
                    RebarArgument.of("speed", UnitFormat.MILLIBUCKETS_PER_SECOND.format(fluidPerSecond).decimalPlaces(2))
            );
        }
    }

    @SuppressWarnings("unused")
    public Electrolyzer(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        setFacing(context.getFacing());
        setTickInterval(getSettingOrThrow("tick-interval", ConfigAdapter.INTEGER));
        createSimpleElectricPort(ElectricNodeType.CONSUMER, getFacing());
        setRequiredPower(getSettingOrThrow("power-usage", ConfigAdapter.DOUBLE));
    }

    @SuppressWarnings("unused")
    public Electrolyzer(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    public void tick() {
        if (!isFormedAndFullyLoaded() || !isPowered()) return;

        FluidInputHatch inputHatch = getMultiblockComponentOrThrow(FluidInputHatch.class, "input");

        ElectrolysisRecipe recipe = null;
        for (ElectrolysisRecipe candidate : ElectrolysisRecipe.RECIPE_TYPE) {
            if (candidate.input().matchesIgnoringAmount(inputHatch.getFluidType())) {
                recipe = candidate;
                break;
            }
        }
        if (recipe == null) return;

        FluidOutputHatch outputHatch1 = getMultiblockComponentOrThrow(FluidOutputHatch.class, "output1");
        if (!outputHatch1.canAddFluid(recipe.result1().fluid(), 0)) return;
        FluidOutputHatch outputHatch2 = getMultiblockComponentOrThrow(FluidOutputHatch.class, "output2");
        if (!outputHatch2.canAddFluid(recipe.result2().fluid(), 0)) return;

        double inputFluidAmount = Math.min(fluidPerSecond / getTicksPerSecond(), inputHatch.getFluidAmount());
        double ratio = inputFluidAmount / recipe.input().getAmount();
        ratio = Math.min(ratio, outputHatch1.getFluidSpaceRemaining() / recipe.result1().amount());
        ratio = Math.min(ratio, outputHatch2.getFluidSpaceRemaining() / recipe.result2().amount());
        if (ratio == 0) return;

        inputHatch.removeFluid(recipe.input().getAmount() * ratio);
        outputHatch1.addFluid(recipe.result1().fluid(), recipe.result1().amount() * ratio);
        outputHatch2.addFluid(recipe.result2().fluid(), recipe.result2().amount() * ratio);
    }

    @Override
    public @NonNull MultiblockStructure getStructure() {
        return STRUCTURE;
    }

    @Override
    public void onMultiblockFormed() {
        SimpleRebarMultiblock.super.onMultiblockFormed();
        List<RebarFluid> allowedFluids = ElectrolysisRecipe.RECIPE_TYPE.stream()
                .flatMap(recipe -> recipe.input().getFluids().stream())
                .distinct()
                .toList();
        getMultiblockComponentOrThrow(FluidInputHatch.class, "input").setAllowedFluids(allowedFluids);
    }

    @Override
    public @Nullable WailaDisplay getWaila(@NotNull Player player) {
        WailaDisplay display = WailaDisplay.of(this, player);
        if (!isPowered()) {
            display.add(Component.translatable(
                    "pylon.message.no_power",
                    RebarArgument.of("power",  UnitFormat.WATTS.format(getRequiredPower()).decimalPlaces(2).selectPrefixAndRescale())
            ));
        }
        return display;
    }
}