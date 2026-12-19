package io.github.pylonmc.pylon.recipes;

import com.google.common.base.Preconditions;
import com.google.common.collect.Lists;
import io.github.pylonmc.pylon.PylonItems;
import io.github.pylonmc.rebar.config.ConfigSection;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.guide.button.FluidButton;
import io.github.pylonmc.rebar.guide.button.ItemButton;
import io.github.pylonmc.rebar.recipe.ConfigurableRecipeType;
import io.github.pylonmc.rebar.recipe.RebarRecipe;
import io.github.pylonmc.rebar.recipe.RecipeType;
import io.github.pylonmc.rebar.recipe.ingredient.FluidOrItem;
import io.github.pylonmc.rebar.recipe.ingredient.FluidOrItemChoice;
import io.github.pylonmc.rebar.recipe.ingredient.FluidWithAmount;
import io.github.pylonmc.rebar.recipe.ingredient.ItemChoice;
import io.github.pylonmc.rebar.util.gui.GuiItems;
import java.util.Comparator;
import java.util.List;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;
import xyz.xenondevs.invui.gui.Gui;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;

public record ElectricArcFurnaceRecipe(
        @NotNull NamespacedKey key,
        @NotNull List<ItemChoice> inputs,
        @NotNull FluidWithAmount result,
        int timeTicks
) implements RebarRecipe {

    public ElectricArcFurnaceRecipe {
        Preconditions.checkArgument(inputs.size() <= 3, "Can have at most 3 inputs");
    }

    public static final RecipeType<ElectricArcFurnaceRecipe> RECIPE_TYPE = new ConfigurableRecipeType<>(pylonKey("electric_arc_furnace")) {

        // Sort recipes with more inputs first
        private final Comparator<ElectricArcFurnaceRecipe> comparator = Comparator.comparingInt(recipe -> -recipe.inputs().size());

        @Override
        protected @NotNull Comparator<? super ElectricArcFurnaceRecipe> getComparator() {
            return comparator;
        }

        @Override
        protected @NotNull ElectricArcFurnaceRecipe loadRecipe(@NotNull NamespacedKey key, @NotNull ConfigSection section) {
            return new ElectricArcFurnaceRecipe(
                    key,
                    section.getOrThrow("inputs", ConfigAdapter.LIST.from(ConfigAdapter.ITEM_CHOICE)),
                    section.getOrThrow("result", ConfigAdapter.FLUID_WITH_AMOUNT),
                    section.getOrThrow("time-ticks", ConfigAdapter.INTEGER)
            );
        }
    };

    @Override
    public @NotNull List<@NotNull FluidOrItemChoice> getInputs() {
        return Lists.transform(inputs, input -> input);
    }

    @Override
    public @NotNull List<@NotNull FluidOrItem> getResults() {
        return List.of(result);
    }



    @Override
    public @NotNull Gui display() {
        var builder = Gui.builder()
                .setStructure(
                        "# # # # # # # # #",
                        "# # 2 # # # # # #",
                        "# # 1 # f # o # #",
                        "# # 3 # # # # # #",
                        "# # # # # # # # #"
                )
                .addIngredient('#', GuiItems.backgroundBlack())
                .addIngredient('o', FluidButton.of(result))
                .addIngredient('f', ItemButton.of(PylonItems.ELECTRIC_ARC_FURNACE));
        GuiItems.fillItemsSequential(builder, '1', Lists.transform(inputs, ItemButton::of));
        return builder.build();
    }

    @Override
    public @NotNull NamespacedKey getKey() {
        return key;
    }
}
