package io.github.pylonmc.pylon.recipes;

import io.github.pylonmc.pylon.PylonItems;
import io.github.pylonmc.rebar.block.BlockChoice;
import io.github.pylonmc.rebar.block.BlockTypeWrapper;
import io.github.pylonmc.rebar.config.ConfigSection;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.guide.button.ItemButton;
import io.github.pylonmc.rebar.recipe.ConfigurableRecipeType;
import io.github.pylonmc.rebar.recipe.RebarRecipe;
import io.github.pylonmc.rebar.recipe.RecipeType;
import io.github.pylonmc.rebar.recipe.ingredient.FluidOrItem;
import io.github.pylonmc.rebar.recipe.ingredient.FluidOrItemChoice;
import io.github.pylonmc.rebar.recipe.ingredient.ItemChoice;
import io.github.pylonmc.rebar.util.gui.GuiItems;
import java.util.List;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;
import xyz.xenondevs.invui.gui.Gui;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;

public record PolishingRecipe(
        @NotNull NamespacedKey key,
        @NotNull BlockChoice input,
        @NotNull BlockTypeWrapper result
) implements RebarRecipe {

    @Override
    public @NotNull NamespacedKey getKey() {
        return key;
    }

    public static final RecipeType<PolishingRecipe> RECIPE_TYPE = new ConfigurableRecipeType<>(pylonKey("polishing")) {

        @Override
        protected @NotNull PolishingRecipe loadRecipe(@NotNull NamespacedKey key, @NotNull ConfigSection section) {
            return new PolishingRecipe(
                    key,
                    section.getOrThrow("input", ConfigAdapter.BLOCK_CHOICE),
                    section.getOrThrow("result", ConfigAdapter.BLOCK_TYPE_WRAPPER)
            );
        }
    };

    private ItemChoice inputAsItemChoice() {
        ItemChoice.Builder builder = ItemChoice.builder();
        for (BlockTypeWrapper wrapper : input.getBlocks()) {
            builder.addFuzzy(wrapper.createItemStack());
        }
        return builder.build();
    }

    @Override
    public @NotNull List<FluidOrItemChoice> getInputs() {
        return List.of(inputAsItemChoice());
    }

    @Override
    public @NotNull List<FluidOrItem> getResults() {
        return List.of(FluidOrItem.of(result.createItemStack()));
    }

    @Override
    public @NotNull Gui display() {
        return Gui.builder()
                .setStructure(
                        "# # # # # # # # #",
                        "# # # # # # # # #",
                        "# # i # b # o # #",
                        "# # # # # # # # #",
                        "# # # # # # # # #"
                )
                .addIngredient('#', GuiItems.backgroundBlack())
                .addIngredient('i', ItemButton.of(inputAsItemChoice()))
                .addIngredient('b', ItemButton.of(PylonItems.POLISHER))
                .addIngredient('o', ItemButton.of(result.createItemStack()))
                .build();
    }
}