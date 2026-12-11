package io.github.pylonmc.pylon.recipes;

import io.github.pylonmc.pylon.PylonItems;
import io.github.pylonmc.rebar.config.ConfigSection;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.guide.button.FluidButton;
import io.github.pylonmc.rebar.guide.button.ItemButton;
import io.github.pylonmc.rebar.recipe.ConfigurableRecipeType;
import io.github.pylonmc.rebar.recipe.RebarRecipe;
import io.github.pylonmc.rebar.recipe.RecipeType;
import io.github.pylonmc.rebar.recipe.ingredient.FluidChoice;
import io.github.pylonmc.rebar.recipe.ingredient.FluidOrItem;
import io.github.pylonmc.rebar.recipe.ingredient.FluidOrItemChoice;
import io.github.pylonmc.rebar.recipe.ingredient.FluidWithAmount;
import io.github.pylonmc.rebar.util.gui.GuiItems;
import java.util.List;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;
import xyz.xenondevs.invui.gui.Gui;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;

public record ElectrolysisRecipe(
        @NotNull NamespacedKey key,
        @NotNull FluidChoice input,
        @NotNull FluidWithAmount result1,
        @NotNull FluidWithAmount result2
) implements RebarRecipe {

    @Override
    public @NotNull NamespacedKey getKey() {
        return key;
    }

    public static final RecipeType<ElectrolysisRecipe> RECIPE_TYPE = new ConfigurableRecipeType<>(pylonKey("electrolysis")) {
        @Override
        protected @NotNull ElectrolysisRecipe loadRecipe(@NotNull NamespacedKey key, @NotNull ConfigSection section) {
            return new ElectrolysisRecipe(
                    key,
                    section.getOrThrow("input", ConfigAdapter.FLUID_CHOICE),
                    section.getOrThrow("result1", ConfigAdapter.FLUID_WITH_AMOUNT),
                    section.getOrThrow("result2", ConfigAdapter.FLUID_WITH_AMOUNT)
            );
        }
    };

    @Override
    public @NotNull List<FluidOrItemChoice> getInputs() {
        return List.of(input);
    }

    @Override
    public @NotNull List<FluidOrItem> getResults() {
        return List.of(result1, result2);
    }

    @Override
    public @NotNull Gui display() {
        return Gui.builder()
                .setStructure(
                        "# # # # # # # # #",
                        "# # # # # # r # #",
                        "# # i # e # # # #",
                        "# # # # # # R # #",
                        "# # # # # # # # #"
                )
                .addIngredient('#', GuiItems.backgroundBlack())
                .addIngredient('i', FluidButton.of(input))
                .addIngredient('e', ItemButton.of(PylonItems.ELECTROLYZER))
                .addIngredient('r', FluidButton.of(result1))
                .addIngredient('R', FluidButton.of(result2))
                .build();
    }
}