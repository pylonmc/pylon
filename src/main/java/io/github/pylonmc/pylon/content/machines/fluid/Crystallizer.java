package io.github.pylonmc.pylon.content.machines.fluid;

import com.google.common.base.Preconditions;
import io.github.pylonmc.pylon.recipes.CrystallizationRecipe;
import io.github.pylonmc.pylon.util.PylonUtils;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockBreakContext;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.*;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.datatypes.RebarSerializers;
import io.github.pylonmc.rebar.entity.display.ItemDisplayBuilder;
import io.github.pylonmc.rebar.entity.display.transform.TransformBuilder;
import io.github.pylonmc.rebar.entity.display.transform.TransformUtil;
import io.github.pylonmc.rebar.event.api.annotation.MultiHandler;
import io.github.pylonmc.rebar.fluid.FluidPointType;
import io.github.pylonmc.rebar.fluid.RebarFluid;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.logistics.LogisticGroupType;
import io.github.pylonmc.rebar.logistics.slot.ItemDisplayLogisticSlot;
import io.github.pylonmc.rebar.util.ProgressBar;
import io.github.pylonmc.rebar.util.RebarUtils;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import io.github.pylonmc.rebar.waila.WailaDisplay;
import io.papermc.paper.persistence.PersistentDataKey;
import java.util.List;
import java.util.Map;
import kotlin.Pair;
import lombok.Getter;
import org.bukkit.block.Block;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.jspecify.annotations.NonNull;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;

public class Crystallizer extends RebarBlock implements
        EntityHolderRebarBlock,
        DirectionalRebarBlock,
        FluidRebarBlock,
        LogisticRebarBlock,
        TickingRebarBlock,
        BlockBreakRebarBlockHandler,
        InteractRebarBlockHandler,
        RecipeProcessorRebarBlock<CrystallizationRecipe> {

    @Getter
    private final double requiredFluid = getSettingOrThrow("required-fluid", ConfigAdapter.DOUBLE);

    public static class Item extends RebarItem {

        @Getter
        private final double requiredFluid = getSettingOrThrow("required-fluid", ConfigAdapter.DOUBLE);

        @SuppressWarnings("unused")
        public Item(@NotNull ItemStack stack) {
            super(stack);
        }

        @Override
        public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
            return List.of(RebarArgument.of("amount", UnitFormat.MILLIBUCKETS.format(requiredFluid).decimalPlaces(2)));
        }
    }

    private static final PersistentDataKey<Double> FLUID_LEFT_KEY = pylonKey(
            "fluid_left",
            RebarSerializers.DOUBLE
    );

    private double fluidLeft = 0;

    @SuppressWarnings("unused")
    public Crystallizer(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        setFacing(context.getFacing());
        setTickIntervalFromConfig();
        setRecipeType(CrystallizationRecipe.RECIPE_TYPE);
        createFluidPoint(FluidPointType.INPUT, getFacing());
        addEntity("item", new ItemDisplayBuilder()
                .transformation(new TransformBuilder()
                        .scale(0.7))
                .build(getBlock().getLocation().toCenterLocation()));
    }

    @SuppressWarnings({"unused", "DataFlowIssue"})
    public Crystallizer(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
        fluidLeft = pdc.get(FLUID_LEFT_KEY);
    }

    @Override
    public void write(@NotNull PersistentDataContainer pdc) {
        pdc.set(FLUID_LEFT_KEY, fluidLeft);
    }

    @Override
    public void postInitialise() {
        createLogisticGroup("inventory", LogisticGroupType.BOTH, new ItemDisplayLogisticSlot(getDisplay()) {
            @Override
            public long getAmount() {
                return isProcessingRecipe() ? 0 : super.getAmount();
            }
        });
    }

    @Override
    public void onBlockBreak(@NotNull List<@NotNull ItemStack> drops, @NotNull BlockBreakContext context) {
        FluidRebarBlock.super.onBlockBreak(drops, context);
        if (!isProcessingRecipe()) {
            ItemStack item = getDisplay().getItemStack();
            if (!item.isEmpty()) {
                drops.add(item);
            }
        }
    }

    @Override
    @MultiHandler(priorities = EventPriority.MONITOR)
    public void onInteractedWith(@NotNull PlayerInteractEvent event, @NotNull EventPriority priority) {
        if (!event.getAction().isRightClick() || event.getHand() != EquipmentSlot.HAND || event.getPlayer().isSneaking() || event.useInteractedBlock() == Event.Result.DENY || isProcessingRecipe()) {
            return;
        }

        event.setUseItemInHand(Event.Result.DENY);

        ItemDisplay display = getDisplay();
        ItemStack existing = display.getItemStack();
        if (existing.isEmpty()) {
            ItemStack handItem = event.getItem();
            if (handItem != null) {
                display.setItemStack(handItem.asOne());
                handItem.subtract();
            }
        } else {
            RebarUtils.addToInventoryOrDrop(event.getPlayer(), true, existing.clone());
            display.setItemStack(null);
        }
    }

    private void startRecipe(CrystallizationRecipe recipe) {
        fluidLeft = requiredFluid;
        getDisplay().setItemStack(recipe.result().clone());
        startRecipe(recipe, recipe.timeTicks());
        updateDisplay();
    }

    @SuppressWarnings("DataFlowIssue")
    @Override
    public void tick() {
        ItemDisplay display = getDisplay();
        if (!isProcessingRecipe()) {
            Matrix4f transform = TransformUtil.transformationToMatrix(display.getTransformation());
            transform.rotate((float) (Math.PI / 2), 0, 1, 0);
            PylonUtils.animate(display, getTickInterval(), transform);
            return;
        }
        if (getRecipeProgress() > (requiredFluid - fluidLeft) / requiredFluid) return;
        display.setInterpolationDuration(getTickInterval());
        display.setInterpolationDelay(0);
        updateDisplay();
        progressRecipe(getTickInterval());
    }

    @Override
    public void onRecipeFinished(@NonNull CrystallizationRecipe recipe) {
        getDisplay().setInterpolationDuration(0);
        updateDisplay();
        fluidLeft = 0;
    }

    private ItemDisplay getDisplay() {
        return getHeldEntityOrThrow(ItemDisplay.class, "item");
    }

    private void updateDisplay() {
        ItemDisplay display = getDisplay();
        Double progress = getRecipeProgress();
        display.setTransformationMatrix(new TransformBuilder()
                .scale((progress == null ? 1 : progress) * (0.7 - 0.1) + 0.1)
                .buildForItemDisplay());
    }

    @Override
    public double fluidAmountRequested(@NotNull RebarFluid fluid) {
        CrystallizationRecipe currentRecipe = getCurrentRecipe();
        if (currentRecipe != null) {
            return currentRecipe.isInput(fluid) ? fluidLeft : 0;
        } else {
            ItemStack displayItem = getDisplay().getItemStack();
            for (CrystallizationRecipe recipe : CrystallizationRecipe.RECIPE_TYPE) {
                if (recipe.isInput(fluid) && ((recipe.impurity() == null && displayItem.isEmpty()) || (recipe.impurity() != null && recipe.impurity().matches(displayItem)))) {
                    return requiredFluid;
                }
            }
            return 0;
        }
    }

    @Override
    public void onFluidAdded(@NotNull RebarFluid fluid, double amount) {
        CrystallizationRecipe currentRecipe = getCurrentRecipe();
        if (currentRecipe != null) {
            Preconditions.checkState(currentRecipe.isInput(fluid), "Unexpected fluid %s", fluid.getKey());
            fluidLeft -= amount;
        } else {
            ItemStack displayItem = getDisplay().getItemStack();
            for (CrystallizationRecipe recipe : CrystallizationRecipe.RECIPE_TYPE) {
                if (recipe.isInput(fluid) && ((recipe.impurity() == null && displayItem.isEmpty()) || (recipe.impurity() != null && recipe.impurity().matches(displayItem)))) {
                    startRecipe(recipe);
                    fluidLeft -= amount;
                    return;
                }
            }
            throw new IllegalStateException("Unexpected fluid " + fluid.getKey());
        }
    }

    @Override
    public @NotNull Map<@NotNull String, @NotNull Pair<@NotNull String, @NotNull Integer>> getBlockTextureProperties() {
        var props = super.getBlockTextureProperties();
        props.put("running", new Pair<>(String.valueOf(isProcessingRecipe()), 2));
        return props;
    }

    @Override
    public @Nullable WailaDisplay getWaila(@NotNull Player player) {
        WailaDisplay display = WailaDisplay.of(this, player);
        if (isProcessingRecipe()) {
            //noinspection DataFlowIssue
            display.add(ProgressBar.recipeProgress(getRecipeProgress()));
        }
        return display;
    }
}