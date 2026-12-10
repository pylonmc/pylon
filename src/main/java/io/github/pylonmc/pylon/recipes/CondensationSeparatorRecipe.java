package io.github.pylonmc.pylon.recipes;

import io.github.pylonmc.pylon.PylonItems;
import io.github.pylonmc.rebar.config.ConfigSection;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.fluid.RebarFluid;
import io.github.pylonmc.rebar.guide.button.FluidButton;
import io.github.pylonmc.rebar.guide.button.ItemButton;
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder;
import io.github.pylonmc.rebar.recipe.ConfigurableRecipeType;
import io.github.pylonmc.rebar.recipe.RebarRecipe;
import io.github.pylonmc.rebar.recipe.RecipeType;
import io.github.pylonmc.rebar.recipe.ingredient.*;
import io.github.pylonmc.rebar.util.gui.GuiItems;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import xyz.xenondevs.invui.gui.Gui;
import xyz.xenondevs.invui.item.Item;
import xyz.xenondevs.invui.item.ItemBuilder;

import java.util.ArrayList;
import java.util.List;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;

public record CondensationSeparatorRecipe(
    @NotNull NamespacedKey key,
    @NotNull FluidChoice input,
    @Nullable FluidWithAmount output1,
    @Nullable FluidWithAmount output2,
    @Nullable FluidWithAmount output3
) implements RebarRecipe {

    public static final RecipeType<CondensationSeparatorRecipe> RECIPE_TYPE = new ConfigurableRecipeType<>(pylonKey("condensation_separator")) {
        @Override
        protected @NotNull CondensationSeparatorRecipe loadRecipe(@NotNull NamespacedKey key, @NotNull ConfigSection section) {
            FluidChoice input = section.getOrThrow("input", ConfigAdapter.FLUID_CHOICE);
            FluidWithAmount output1 = section.get("output1", ConfigAdapter.FLUID_WITH_AMOUNT);
            FluidWithAmount output2 = section.get("output2", ConfigAdapter.FLUID_WITH_AMOUNT);
            FluidWithAmount output3 = section.get("output3", ConfigAdapter.FLUID_WITH_AMOUNT);
            return new CondensationSeparatorRecipe(key, input, output1, output2, output3);
        }
    };

    @Override
    public @NotNull List<@NotNull FluidOrItemChoice> getInputs() {
        return List.of(input);
    }

    @Override
    public @NotNull List<@NotNull FluidOrItem> getResults() {
        List<FluidOrItem> results = new ArrayList<>();
        if (output1 != null) {
            results.add(output1);
        }
        if (output2 != null) {
            results.add(output2);
        }
        if (output3 != null) {
            results.add(output3);
        }
        return results;
    }

    @Override
    public @NotNull Gui display() {
        Item barrier = Item.simple(new ItemBuilder(Material.BARRIER)
                .setCustomName(Component.translatable("pylon.gui.not_applicable"))
        );
        return Gui.builder()
                .setStructure(
                        "# # # # # # # # #",
                        "# # # t # # # # #",
                        "# i # c # 1 2 3 #",
                        "# # # # # # # # #",
                        "# # # # # # # # #"
                )
                .addIngredient('#', GuiItems.backgroundBlack())
                .addIngredient('i', FluidButton.of(input))
                .addIngredient('c', ItemButton.of(PylonItems.CONDENSATION_SEPARATOR))
                .addIngredient('t', GuiItems.progressCyclingItem(20, ItemStackBuilder.of(Material.CLOCK)))
                .addIngredient('1', output1 == null ? barrier : FluidButton.of(output1))
                .addIngredient('2', output2 == null ? barrier : FluidButton.of(output2))
                .addIngredient('3', output3 == null ? barrier : FluidButton.of(output3))
                .build();
    }

    @Override
    public @NotNull NamespacedKey getKey() {
        return key;
    }

    public static List<RebarFluid> getAllInputs() {
        return RECIPE_TYPE.getRecipes()
                .stream()
                .flatMap(recipe -> recipe.input.getFluids().stream())
                .distinct()
                .toList();
    }
}
