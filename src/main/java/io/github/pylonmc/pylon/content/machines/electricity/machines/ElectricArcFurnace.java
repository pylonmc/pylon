package io.github.pylonmc.pylon.content.machines.electricity.machines;

import com.google.common.collect.Iterables;
import io.github.pylonmc.pylon.recipes.ElectricArcFurnaceRecipe;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockBreakContext;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.*;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.electricity.nodes.ElectricNodeType;
import io.github.pylonmc.rebar.fluid.FluidManager;
import io.github.pylonmc.rebar.fluid.FluidPointType;
import io.github.pylonmc.rebar.fluid.RebarFluid;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder;
import io.github.pylonmc.rebar.logistics.LogisticGroupType;
import io.github.pylonmc.rebar.recipe.ingredient.FluidWithAmount;
import io.github.pylonmc.rebar.recipe.ingredient.ItemChoice;
import io.github.pylonmc.rebar.util.MachineUpdateReason;
import io.github.pylonmc.rebar.util.ProgressBar;
import io.github.pylonmc.rebar.util.RebarUtils;
import io.github.pylonmc.rebar.util.gui.GuiItems;
import io.github.pylonmc.rebar.util.gui.ProgressItem;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import io.github.pylonmc.rebar.waila.WailaDisplay;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Furnace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;
import xyz.xenondevs.invui.gui.Gui;
import xyz.xenondevs.invui.inventory.VirtualInventory;

public class ElectricArcFurnace extends RebarBlock implements
        DirectionalRebarBlock,
        GuiRebarBlock,
        FluidBufferRebarBlock,
        VirtualInventoryRebarBlock,
        SimpleElectricRebarBlock,
        TickingRebarBlock,
        LogisticRebarBlock,
        RecipeProcessorRebarBlock<ElectricArcFurnaceRecipe> {

    @Getter
    private final double fluidBuffer = getSettingOrThrow("fluid-buffer", ConfigAdapter.DOUBLE);

    public static class Item extends RebarItem {

        @Getter
        private final double powerUsage = getSettingOrThrow("power-usage", ConfigAdapter.DOUBLE);

        @Getter
        private final double fluidBuffer = getSettingOrThrow("fluid-buffer", ConfigAdapter.DOUBLE);

        @SuppressWarnings("unused")
        public Item(@NotNull ItemStack stack) {
            super(stack);
        }

        @Override
        public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
            return List.of(
                    RebarArgument.of("power", UnitFormat.WATTS.format(powerUsage).decimalPlaces(2).selectPrefixAndRescale()),
                    RebarArgument.of("buffer", UnitFormat.MILLIBUCKETS.format(fluidBuffer).decimalPlaces(2))
            );
        }
    }

    @SuppressWarnings("unused")
    public ElectricArcFurnace(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        setFacing(context.getFacing());
        setTickIntervalFromConfig();
        createFluidPoint(FluidPointType.OUTPUT, getFacing().getOppositeFace());
        createSimpleElectricPort(ElectricNodeType.CONSUMER, getFacing());
        setRequiredPower(getSettingOrThrow("power-usage", ConfigAdapter.DOUBLE));
        setRecipeType(ElectricArcFurnaceRecipe.RECIPE_TYPE);
        setRecipeProgressItem(new ProgressItem(GuiItems.background()));
    }

    @SuppressWarnings("unused")
    public ElectricArcFurnace(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    public void postInitialise() {
        createLogisticGroup("inventory", LogisticGroupType.INPUT, inventory);
        inventory.addPostUpdateHandler(event -> {
            if (event.getUpdateReason() instanceof MachineUpdateReason) return;
            tryStartRecipe();
        });
    }

    private final VirtualInventory inventory = new VirtualInventory(3);

    @Override
    public @NotNull Map<@NotNull String, @NotNull VirtualInventory> getVirtualInventories() {
        return Map.of("inventory", inventory);
    }

    @Override
    public void onBlockBreak(@NotNull List<@NotNull ItemStack> drops, @NotNull BlockBreakContext context) {
        FluidBufferRebarBlock.super.onBlockBreak(drops, context);
        VirtualInventoryRebarBlock.super.onBlockBreak(drops, context);
    }

    private void tryStartRecipe() {
        if (isProcessingRecipe()) return;
        RebarFluid fluid = getFluidInBuffer();
        if (fluid != null && fluidAmount(fluid) < FluidManager.EPSILON) {
            deleteFluidBuffer(fluid);
        }
        for (ElectricArcFurnaceRecipe recipe : ElectricArcFurnaceRecipe.RECIPE_TYPE) {
            if (tryStartRecipe(recipe)) break;
        }
    }

    private boolean tryStartRecipe(@NotNull ElectricArcFurnaceRecipe recipe) {
        RebarFluid existingFluid = getFluidInBuffer();
        FluidWithAmount result = recipe.result();
        if (existingFluid != null && (!result.fluid().equals(existingFluid) || fluidSpaceRemaining(existingFluid) < result.amount()))
            return false;

        Map<ItemChoice, Integer> slots = new HashMap<>();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack item = inventory.getUnsafeItem(slot);
            if (item == null) continue;
            for (ItemChoice choice : recipe.inputs()) {
                if (choice.matches(item)) {
                    slots.put(choice, slot);
                    break;
                }
            }
        }
        if (slots.size() != recipe.inputs().size()) return false; // not all inputs were satisfied
        IntSet used = new IntOpenHashSet();
        for (int slot : slots.values()) {
            if (!used.add(slot)) return false; // two ingredients mapped to the same slot
        }

        for (var entry : slots.entrySet()) {
            RebarUtils.consumeItemMachine(inventory, entry.getValue(), entry.getKey().getAmount());
        }
        if (existingFluid == null) {
            createFluidBuffer(result.fluid(), fluidBuffer, false, true);
        }
        startRecipe(recipe, recipe.timeTicks());
        editBlockDataAs(Furnace.class, data -> data.setLit(true));
        getRecipeProgressItem().setItem(ItemStackBuilder.copyOf(result.fluid().getItem()));

        return true;
    }

    @Override
    public void tick() {
        if (!isPowered() || !isProcessingRecipe()) return;
        progressRecipe(getTickInterval());
    }

    @Override
    public void onRecipeFinished(@NonNull ElectricArcFurnaceRecipe recipe) {
        addFluid(recipe.result());
        editBlockDataAs(Furnace.class, data -> data.setLit(false));
        getRecipeProgressItem().setItem(GuiItems.background());
        tryStartRecipe();
    }

    @Override
    public void onFluidRemoved(@NotNull RebarFluid fluid, double amount) {
        FluidBufferRebarBlock.super.onFluidRemoved(fluid, amount);
        tryStartRecipe();
    }

    private @Nullable RebarFluid getFluidInBuffer() {
        return Iterables.getFirst(getBuffers(), null);
    }

    @Override
    public @NotNull Gui createGui() {
        return Gui.builder()
                .setStructure(
                        "# # i i i i i # #",
                        "# # i x x x i # #",
                        "# # i i i i i # #",
                        "# # # # p # # # #"
                )
                .addIngredient('#', GuiItems.background())
                .addIngredient('i', GuiItems.input())
                .addIngredient('p', getRecipeProgressItem())
                .addIngredient('x', inventory)
                .build();
    }

    @Override
    public @Nullable WailaDisplay getWaila(@NotNull Player player) {
        RebarFluid fluid = getFluidInBuffer();
        WailaDisplay display = WailaDisplay.of(this, player)
                .add(ProgressBar.fluidContents(
                        fluid,
                        fluidBuffer,
                        fluid == null ? 0 : fluidAmount(fluid)
                ))
                .add(isProcessingRecipe()
                        ? ProgressBar.recipeProgress(getRecipeProgress())
                        : Component.translatable("pylon.message.idle")
                );
        if (!isPowered()) {
            display.add(Component.translatable(
                    "pylon.message.no_power",
                    RebarArgument.of("power", UnitFormat.WATTS.format(getRequiredPower()).decimalPlaces(2).selectPrefixAndRescale())
            ));
        }
        return display;
    }
}