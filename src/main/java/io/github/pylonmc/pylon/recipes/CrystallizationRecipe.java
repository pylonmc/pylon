package io.github.pylonmc.pylon.recipes;

import io.github.pylonmc.pylon.PylonItems;
import io.github.pylonmc.pylon.PylonKeys;
import io.github.pylonmc.rebar.config.ConfigSection;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.fluid.RebarFluid;
import io.github.pylonmc.rebar.guide.button.FluidButton;
import io.github.pylonmc.rebar.guide.button.ItemButton;
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder;
import io.github.pylonmc.rebar.recipe.ConfigurableRecipeType;
import io.github.pylonmc.rebar.recipe.RebarRecipe;
import io.github.pylonmc.rebar.recipe.RecipeType;
import io.github.pylonmc.rebar.recipe.ingredient.FluidChoice;
import io.github.pylonmc.rebar.recipe.ingredient.FluidOrItem;
import io.github.pylonmc.rebar.recipe.ingredient.FluidOrItemChoice;
import io.github.pylonmc.rebar.recipe.ingredient.ItemChoice;
import io.github.pylonmc.rebar.util.gui.GuiItems;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import xyz.xenondevs.invui.gui.Gui;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;

public record CrystallizationRecipe(
        @NotNull NamespacedKey key,
        @NotNull RebarFluid input,
        @Nullable ItemChoice impurity,
        @NotNull ItemStack result,
        int timeTicks
) implements RebarRecipe {

    @Override
    public @NotNull NamespacedKey getKey() {
        return key;
    }

    public static final RecipeType<CrystallizationRecipe> RECIPE_TYPE = new ConfigurableRecipeType<>(pylonKey("crystallization")) {

        // Sort that recipes without impurities are checked first
        private final Comparator<CrystallizationRecipe> comparator = Comparator.comparingInt(recipe -> recipe.impurity() == null ? 0 : 1);

        @Override
        protected @NotNull Comparator<? super CrystallizationRecipe> getComparator() {
            return comparator;
        }

        @Override
        protected @NotNull CrystallizationRecipe loadRecipe(@NotNull NamespacedKey key, @NotNull ConfigSection section) {
            return new CrystallizationRecipe(
                    key,
                    section.getOrThrow("input", ConfigAdapter.REBAR_FLUID),
                    section.get("impurity", ConfigAdapter.ITEM_CHOICE),
                    section.getOrThrow("result", ConfigAdapter.ITEM_STACK),
                    section.getOrThrow("time-ticks", ConfigAdapter.INTEGER)
            );
        }
    };

    @Override
    public @NotNull List<FluidOrItemChoice> getInputs() {
        List<FluidOrItemChoice> inputs = new ArrayList<>();
        inputs.add(FluidChoice.of(input, ConfigSection.fromSettings(PylonKeys.CRYSTALLIZER).getOrThrow("required-fluid", ConfigAdapter.DOUBLE)));
        if (impurity != null) {
            inputs.add(impurity);
        }
        return inputs;
    }

    @Override
    public @NotNull List<FluidOrItem> getResults() {
        return List.of(FluidOrItem.of(result));
    }

    @Override
    public @NotNull Gui display() {
        if (impurity == null) {
            return Gui.builder()
                    .setStructure(
                            "# # # # # # # # #",
                            "# # # # # # # # #",
                            "# # # i c o # # #",
                            "# # # # # # # # #",
                            "# # # # # # # # #"
                    )
                    .addIngredient('#', GuiItems.backgroundBlack())
                    .addIngredient('i', FluidButton.of(input))
                    .addIngredient('c', GuiItems.progressCyclingItem(timeTicks, ItemStackBuilder.copyOf(PylonItems.CRYSTALLIZER)))
                    .addIngredient('o', ItemButton.of(result))
                    .build();
        } else {
            return Gui.builder()
                    .setStructure(
                            "# # # # # # # # #",
                            "# # # i # # # # #",
                            "# # # # c o # # #",
                            "# # # p # # # # #",
                            "# # # # # # # # #"
                    )
                    .addIngredient('#', GuiItems.backgroundBlack())
                    .addIngredient('i', FluidButton.of(input))
                    .addIngredient('p', ItemButton.of(impurity))
                    .addIngredient('c', GuiItems.progressCyclingItem(timeTicks, ItemStackBuilder.copyOf(PylonItems.CRYSTALLIZER)))
                    .addIngredient('o', ItemButton.of(result))
                    .build();
        }
    }
}