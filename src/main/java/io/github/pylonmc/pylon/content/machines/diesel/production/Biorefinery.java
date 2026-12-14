package io.github.pylonmc.pylon.content.machines.diesel.production;

import com.destroystokyo.paper.ParticleBuilder;
import io.github.pylonmc.pylon.PylonFluids;
import io.github.pylonmc.pylon.PylonKeys;
import io.github.pylonmc.pylon.content.components.FluidInputHatch;
import io.github.pylonmc.pylon.content.components.FluidOutputHatch;
import io.github.pylonmc.pylon.content.components.ItemInputHatch;
import io.github.pylonmc.rebar.block.MultiblockStructure;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.DirectionalRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.ProcessorRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.SimpleRebarMultiblock;
import io.github.pylonmc.rebar.block.interfaces.TickingRebarBlock;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.fluid.FluidManager;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.item.interfaces.VanillaFurnaceFuel;
import io.github.pylonmc.rebar.util.ProgressBar;
import io.github.pylonmc.rebar.util.RebarUtils;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import io.github.pylonmc.rebar.waila.WailaDisplay;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ItemType;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class Biorefinery extends RebarBlock implements
        DirectionalRebarBlock,
        SimpleRebarMultiblock,
        ProcessorRebarBlock,
        TickingRebarBlock {

    public final int tickInterval = getSettingOrThrow("tick-interval", ConfigAdapter.INTEGER);
    public final double biodieselPerSecond = getSettingOrThrow("biodiesel-per-second", ConfigAdapter.DOUBLE);
    public final double ethanolPerMbOfBiodiesel = getSettingOrThrow("ethanol-per-mb-of-biodiesel", ConfigAdapter.DOUBLE);
    public final double plantOilPerMbOfBiodiesel = getSettingOrThrow("plant-oil-per-mb-of-biodiesel", ConfigAdapter.DOUBLE);

    private static final MultiblockStructure STRUCTURE = new MultiblockStructure()
            // foundation
            .add("biodiesel_output", 0, 0, -1, PylonKeys.FLUID_OUTPUT_HATCH)
            .add("ethanol_input", -1, 0, 0, PylonKeys.FLUID_INPUT_HATCH)
            .add(1, 0, 0, PylonKeys.BRONZE_FOUNDATION)
            .add("plant_oil_input", 2, 0, 0, PylonKeys.FLUID_INPUT_HATCH)
            .add(0, 0, 1, PylonKeys.BRONZE_FOUNDATION)
            .add(0, 0, 2, PylonKeys.BRONZE_FOUNDATION)
            .add(0, 0, 3, PylonKeys.BRONZE_FOUNDATION)
            .add(-1, 0, 3, PylonKeys.BRONZE_FOUNDATION)
            .add("fuel_input", 1, 0, 3, PylonKeys.ITEM_INPUT_HATCH)
            .add(0, 0, 4, PylonKeys.BRONZE_FOUNDATION)

            // tower
            .add(0, 1, 0, PylonKeys.DISTILLATION_TOWER_RING)
            .add(0, 2, 0, PylonKeys.DISTILLATION_TOWER_RING)
            .add(0, 3, 0, PylonKeys.DISTILLATION_TOWER_RING)
            .add(0, 4, 0, PylonKeys.DISTILLATION_TOWER_RING)
            .add(1, 1, 0, PylonKeys.SMOKESTACK_RING)
            .add(1, 2, 0, PylonKeys.SMOKESTACK_RING)
            .add(1, 3, 0, PylonKeys.SMOKESTACK_RING)
            .add(1, 4, 0, PylonKeys.SMOKESTACK_RING)
            .add("tower_smokestack_cap", 1, 5, 0, PylonKeys.SMOKESTACK_CAP)

            // burner smokestack
            .add(0, 1, 3, PylonKeys.SMOKESTACK_RING)
            .add(0, 2, 3, PylonKeys.SMOKESTACK_RING)
            .add(0, 3, 3, PylonKeys.SMOKESTACK_RING)
            .add("burner_smokestack_cap", 0, 4, 3, PylonKeys.SMOKESTACK_CAP)

            // casing
            .add(-1, 0, 1, PylonKeys.REINFORCED_PLATING)
            .add(-1, 1, 1, PylonKeys.REINFORCED_PLATING)
            .add(-1, 0, -1, PylonKeys.REINFORCED_PLATING)
            .add(-1, 1, -1, PylonKeys.REINFORCED_PLATING)

            .add(1, 0, 1, PylonKeys.REINFORCED_PLATING)
            .add(1, 1, 1, PylonKeys.REINFORCED_PLATING)
            .add(1, 0, -1, PylonKeys.REINFORCED_PLATING)
            .add(1, 1, -1, PylonKeys.REINFORCED_PLATING)

            .add(2, 0, 1, PylonKeys.REINFORCED_PLATING)
            .add(2, 1, 1, PylonKeys.REINFORCED_PLATING)
            .add(2, 0, -1, PylonKeys.REINFORCED_PLATING)
            .add(2, 1, -1, PylonKeys.REINFORCED_PLATING)

            .add(0, 1, 1, PylonKeys.REINFORCED_PLATING)
            .add(0, 1, 2, PylonKeys.REINFORCED_PLATING)
            .add(1, 1, 3, PylonKeys.REINFORCED_PLATING)
            .add(-1, 1, 3, PylonKeys.REINFORCED_PLATING)
            .add(0, 1, 4, PylonKeys.REINFORCED_PLATING)

            .add(-1, 3, -1, PylonKeys.REINFORCED_PLATING)
            .add(-1, 3, 0, PylonKeys.REINFORCED_PLATING)
            .add(-1, 3, 1, PylonKeys.REINFORCED_PLATING)
            .add(0, 3, 1, PylonKeys.REINFORCED_PLATING)
            .add(1, 3, 1, PylonKeys.REINFORCED_PLATING)
            .add(1, 3, -1, PylonKeys.REINFORCED_PLATING)
            .add(0, 3, -1, PylonKeys.REINFORCED_PLATING);

    public static class Item extends RebarItem {

        public final double biodieselPerSecond = getSettingOrThrow("biodiesel-per-second", ConfigAdapter.DOUBLE);
        public final double ethanolPerMbOfBiodiesel = getSettingOrThrow("ethanol-per-mb-of-biodiesel", ConfigAdapter.DOUBLE);
        public final double plantOilPerMbOfBiodiesel = getSettingOrThrow("plant-oil-per-mb-of-biodiesel", ConfigAdapter.DOUBLE);

        public Item(@NotNull ItemStack stack) {
            super(stack);
        }

        @Override
        public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
            return List.of(
                    RebarArgument.of("biodiesel-per-second", UnitFormat.MILLIBUCKETS_PER_SECOND.format(biodieselPerSecond)),
                    RebarArgument.of("ethanol-per-mb-of-biodiesel", UnitFormat.MILLIBUCKETS.format(ethanolPerMbOfBiodiesel)),
                    RebarArgument.of("plant-oil-per-mb-of-biodiesel", UnitFormat.MILLIBUCKETS.format(plantOilPerMbOfBiodiesel))
            );
        }
    }

    public Biorefinery(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        setFacing(context.getFacing());
        setTickInterval(tickInterval);
    }

    public Biorefinery(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    public @NotNull MultiblockStructure getStructure() {
        return STRUCTURE;
    }

    @Override
    public void onMultiblockFormed() {
        SimpleRebarMultiblock.super.onMultiblockFormed();
        getMultiblockComponentOrThrow(FluidInputHatch.class, "ethanol_input").setAllowedFluid(PylonFluids.ETHANOL);
        getMultiblockComponentOrThrow(FluidInputHatch.class, "plant_oil_input").setAllowedFluid(PylonFluids.PLANT_OIL);
        getMultiblockComponentOrThrow(FluidOutputHatch.class, "biodiesel_output").setFluidType(PylonFluids.BIODIESEL);
    }

    @Override
    public void tick() {
        if (!isFormedAndFullyLoaded()) {
            return;
        }

        // Tick production
        if (isProcessing()) {
            progressProcess(getTickInterval());
            FluidInputHatch ethanolInputHatch = getMultiblockComponentOrThrow(FluidInputHatch.class, "ethanol_input");
            FluidInputHatch plantOilInputHatch = getMultiblockComponentOrThrow(FluidInputHatch.class, "plant_oil_input");
            FluidOutputHatch biodieselOutputHatch = getMultiblockComponentOrThrow(FluidOutputHatch.class, "biodiesel_output");

            double biodieselToProduce = Math.min(
                    biodieselOutputHatch.getFluidSpaceRemaining(),
                    Math.min(
                            biodieselPerSecond * getTickInterval() / 20.0,
                            Math.min(
                                    ethanolInputHatch.getFluidAmount() / ethanolPerMbOfBiodiesel,
                                    plantOilInputHatch.getFluidAmount() / plantOilPerMbOfBiodiesel
                            )
                    )
            );

            if (biodieselToProduce > FluidManager.EPSILON) {
                ethanolInputHatch.removeFluid(biodieselToProduce * ethanolPerMbOfBiodiesel);
                plantOilInputHatch.removeFluid(biodieselToProduce * plantOilPerMbOfBiodiesel);
                biodieselOutputHatch.addFluid(biodieselToProduce);
            }

            new ParticleBuilder(Particle.CAMPFIRE_COSY_SMOKE)
                    .location(getMultiblockBlockOrThrow("tower_smokestack_cap").getLocation().toCenterLocation())
                    .offset(0, 1, 0)
                    .count(0)
                    .speed(0.05)
                    .spawn();

            new ParticleBuilder(Particle.CAMPFIRE_COSY_SMOKE)
                    .location(getMultiblockBlockOrThrow("burner_smokestack_cap").getLocation().toCenterLocation())
                    .offset(0, 1, 0)
                    .count(0)
                    .speed(0.05)
                    .spawn();
        }

        // Consume fuel
        if (!isProcessing()) {
            ItemInputHatch fuelInputHatch = getMultiblockComponentOrThrow(ItemInputHatch.class, "fuel_input");
            ItemStack input = fuelInputHatch.inventory.getUnsafeItem(0);
            if (input != null && !RebarItem.isRebarItemAndIsNot(input, VanillaFurnaceFuel.class)) {
                ItemType itemType = input.getType().asItemType();
                if (itemType != null && itemType.isFuel()) {
                    RebarUtils.unsafeSubtract(fuelInputHatch.inventory, 0, 1);
                    startProcess(itemType.getBurnDuration());
                }
            }
        }
    }

    @Override
    public @Nullable WailaDisplay getWaila(@NotNull Player player) {
        return WailaDisplay.of(this, player)
                .add(isProcessing()
                        ? ProgressBar.fuelRemaining(getProcessTimeSeconds(), getProcessSecondsRemaining())
                        : Component.translatable("pylon.message.no_fuel")
                );
    }

    public record Fuel(
            @NotNull NamespacedKey key,
            @NotNull ItemStack stack,
            int burnTimeSeconds
    ) implements Keyed {
        @Override
        public @NotNull NamespacedKey getKey() {
            return key;
        }
    }
}
