package io.github.pylonmc.pylon.content.machines.petrochemicals;

import io.github.pylonmc.pylon.PylonFluids;
import io.github.pylonmc.pylon.PylonKeys;
import io.github.pylonmc.pylon.content.components.FluidOutputHatch;
import io.github.pylonmc.pylon.content.components.ItemInputHatch;
import io.github.pylonmc.pylon.content.components.ReinforcedGlassCasing;
import io.github.pylonmc.pylon.content.machines.electricity.ElectricityInputHatch;
import io.github.pylonmc.rebar.block.MultiblockStructure;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.DirectionalRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.FluidBufferRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.SimpleRebarMultiblock;
import io.github.pylonmc.rebar.block.interfaces.TickingRebarBlock;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.entity.display.ItemDisplayBuilder;
import io.github.pylonmc.rebar.entity.display.transform.TransformBuilder;
import io.github.pylonmc.rebar.fluid.RebarFluid;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.util.ProgressBar;
import io.github.pylonmc.rebar.util.RebarUtils;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import io.github.pylonmc.rebar.waila.WailaDisplay;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3i;

public class Fermenter extends RebarBlock implements
        SimpleRebarMultiblock,
        DirectionalRebarBlock,
        TickingRebarBlock,
        FluidBufferRebarBlock {

    private static final MultiblockStructure STRUCTURE = new MultiblockStructure()
            .add(-1, 0, 0, PylonKeys.BRONZE_FOUNDATION)
            .add("electricity_input", 1, 0, 0, PylonKeys.ELECTRICITY_INPUT_HATCH)
            .add("item_input", 0, 0, -1, PylonKeys.ITEM_INPUT_HATCH)
            .add("fluid_output", 0, 0, 1, PylonKeys.FLUID_OUTPUT_HATCH)
            .add(-1, 0, -1, PylonKeys.STEEL_SUPPORT_BEAM)
            .add(-1, 0, 1, PylonKeys.STEEL_SUPPORT_BEAM)
            .add(1, 0, -1, PylonKeys.STEEL_SUPPORT_BEAM)
            .add(1, 0, 1, PylonKeys.STEEL_SUPPORT_BEAM);

    static {
        for (int x = -1; x <= 1; x++) {
            for (int y = 1; y <= 4; y++) {
                for (int z = -1; z <= 1; z++) {
                    if (x == 0 && z == 0) {
                        STRUCTURE.add(x, y, z, PylonKeys.REINFORCED_GLASS);
                    } else {
                        STRUCTURE.add(x, y, z, PylonKeys.REINFORCED_GLASS_CASING);
                    }
                }
            }
        }

        STRUCTURE.remove(0, 1, 1);
    }

    public final int tickInterval = getSettingOrThrow("tick-interval", ConfigAdapter.INTEGER);
    public final double electricityUsage = getSettingOrThrow("electricity-usage", ConfigAdapter.DOUBLE);
    public final double ethanolPerSugar = getSettingOrThrow("ethanol-per-sugar", ConfigAdapter.DOUBLE);
    public final int sugarCapacity = getSettingOrThrow("sugar-capacity", ConfigAdapter.INTEGER);
    public final double maxEthanolOutputRate = getSettingOrThrow("max-ethanol-output-rate", ConfigAdapter.DOUBLE);

    public static class Item extends RebarItem {

        public final double electricityUsage = getSettingOrThrow("electricity-usage", ConfigAdapter.DOUBLE);
        public final double ethanolPerSugar = getSettingOrThrow("ethanol-per-sugar", ConfigAdapter.DOUBLE);
        public final int sugarCapacity = getSettingOrThrow("sugar-capacity", ConfigAdapter.INTEGER);
        public final double maxEthanolOutputRate = getSettingOrThrow("max-ethanol-output-rate", ConfigAdapter.DOUBLE);

        public Item(@NotNull ItemStack stack) {
            super(stack);
        }

        @Override
        public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
            return List.of(
                    RebarArgument.of("ethanol-per-sugar", UnitFormat.MILLIBUCKETS.format(ethanolPerSugar)),
                    RebarArgument.of("electricity-usage", UnitFormat.WATTS.format(electricityUsage)),
                    RebarArgument.of("sugar-capacity", UnitFormat.ITEMS.format(sugarCapacity)),
                    RebarArgument.of("max-ethanol-output-rate", UnitFormat.MILLIBUCKETS_PER_SECOND.format(maxEthanolOutputRate))
            );
        }
    }

    @SuppressWarnings("unused")
    public Fermenter(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        setFacing(context.getFacing());
        setTickInterval(tickInterval);
        createFluidBuffer(PylonFluids.SUGAR, ethanolPerSugar * sugarCapacity, false, false);
        addEntity("sugar", new ItemDisplayBuilder()
                .itemStack(PylonFluids.SUGAR.getItem())
                .transformation(new TransformBuilder()
                        .scale(0, 0, 0))
                .build(getBlock().getLocation().toCenterLocation().add(0, 0.5, 0))
        );
    }

    @SuppressWarnings("unused")
    public Fermenter(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    public @NotNull MultiblockStructure getStructure() {
        return STRUCTURE;
    }

    @Override
    public void onMultiblockFormed() {
        SimpleRebarMultiblock.super.onMultiblockFormed();
        onMultiblockRefreshed();
        getHeldEntityOrThrow(ItemDisplay.class, "sugar")
                .setItemStack(PylonFluids.SUGAR.getItem());
        getMultiblockComponentOrThrow(FluidOutputHatch.class, "fluid_output")
                .setFluidType(PylonFluids.ETHANOL);
        getMultiblockComponentOrThrow(ElectricityInputHatch.class, "electricity_input")
                .setRequiredPower(electricityUsage);
    }

    @Override
    public void onMultiblockRefreshed() {
        for (Vector3i position : getComponents().keySet()) {
            ReinforcedGlassCasing casing = getMultiblockComponent(ReinforcedGlassCasing.class, position);
            if (casing == null) {
                continue;
            }

            if (position.y == 1) {
                casing.setPosition(ReinforcedGlassCasing.Position.BOTTOM);
            } else if (position.y <= 3) {
                casing.setPosition(ReinforcedGlassCasing.Position.MIDDLE);
            } else {
                casing.setPosition(ReinforcedGlassCasing.Position.TOP);
            }
        }
    }

    @Override
    public void onMultiblockUnformed(boolean partUnloaded) {
        SimpleRebarMultiblock.super.onMultiblockUnformed(partUnloaded);

        for (Vector3i position : getComponents().keySet()) {
            ReinforcedGlassCasing casing = getMultiblockComponent(ReinforcedGlassCasing.class, position);
            if (casing != null) {
                casing.reset();
            }
        }

        getHeldEntityOrThrow(ItemDisplay.class, "sugar")
                .setItemStack(null);
        getMultiblockComponentOrThrow(ElectricityInputHatch.class, "electricity_input")
                .setRequiredPower(0);
    }

    @Override
    public void tick() {
        if (!isFormedAndFullyLoaded()) {
            return;
        }

        if (!getMultiblockComponentOrThrow(ElectricityInputHatch.class, "electricity_input").isPowered()) {
            return;
        }

        ItemInputHatch inputHatch = getMultiblockComponentOrThrow(ItemInputHatch.class, "item_input");
        FluidOutputHatch outputHatch = getMultiblockComponentOrThrow(FluidOutputHatch.class, "fluid_output");

        ItemStack sugar = inputHatch.inventory.getUnsafeItem(0);
        if (sugar != null
                && sugar.getType() == Material.SUGAR
                && !RebarItem.isRebarItem(sugar)
                && fluidSpaceRemaining(PylonFluids.SUGAR) > ethanolPerSugar
        ) {
            int max = (int) (fluidSpaceRemaining(PylonFluids.SUGAR) / ethanolPerSugar);
            int sugarToConsume = Math.min(max, sugar.getAmount());
            addFluid(PylonFluids.SUGAR, sugarToConsume * ethanolPerSugar);
            RebarUtils.unsafeSubtract(inputHatch.inventory, 0, sugarToConsume);
        }

        double sugarProportion = fluidAmount(PylonFluids.SUGAR) / fluidCapacity(PylonFluids.SUGAR);
        double outputSpaceRemaining = outputHatch.getFluidSpaceRemaining();
        double ethanolToOutput = Math.min(outputSpaceRemaining, sugarProportion * maxEthanolOutputRate * getTickInterval() / 20);
        if (ethanolToOutput > RebarUtils.FLUID_EPSILON) {
            removeFluid(PylonFluids.SUGAR, ethanolToOutput);
            outputHatch.addFluid(ethanolToOutput);
        }
    }

    @Override
    public boolean setFluid(@NotNull RebarFluid fluid, double amount) {
        boolean wasSet = FluidBufferRebarBlock.super.setFluid(fluid, amount);
        if (wasSet) {
            double sugarProportion = fluidAmount(PylonFluids.SUGAR) / fluidCapacity(PylonFluids.SUGAR);
            getHeldEntityOrThrow(ItemDisplay.class, "sugar").setTransformationMatrix(
                    new TransformBuilder()
                            .scale(0.7, 4 * sugarProportion, 0.7)
                            .translate(0, 0.5, 0)
                            .buildForItemDisplay()
            );
        }
        return wasSet;
    }

    @Override
    public @Nullable WailaDisplay getWaila(@NotNull Player player) {
        if (!isFormedAndFullyLoaded()) {
            return WailaDisplay.of(this, player);
        }

        double sugarProportion = fluidAmount(PylonFluids.SUGAR) / fluidCapacity(PylonFluids.SUGAR);
        int sugarAmount = sugarProportion < RebarUtils.FLUID_EPSILON
                ? 0
                : Math.min(sugarCapacity, (int) (sugarProportion * sugarCapacity) + 1);
        return WailaDisplay.of(this, player)
                .add(new ProgressBar()
                        .proportion(sugarProportion)
                        .barColor(PylonFluids.SUGAR)
                        .suffix(Component.text(" ")
                                .append(Component.text(sugarAmount))
                                .append(Component.text("/"))
                                .append(Component.text(sugarCapacity))
                        )
                );
    }
}