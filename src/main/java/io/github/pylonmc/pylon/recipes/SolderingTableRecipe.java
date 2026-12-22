package io.github.pylonmc.pylon.recipes;

import com.google.common.base.Preconditions;
import com.google.common.collect.Lists;
import io.github.pylonmc.pylon.PylonItems;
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
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import xyz.xenondevs.invui.gui.Gui;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;

public record SolderingTableRecipe(
        @NotNull NamespacedKey key,
        @NotNull List<@Nullable ItemChoice> ingredients,
        @NotNull ItemStack result
) implements RebarRecipe {

    @Override
    public @NotNull NamespacedKey getKey() {
        return key;
    }

    public static final RecipeType<SolderingTableRecipe> RECIPE_TYPE = new ConfigurableRecipeType<>(pylonKey("soldering")) {

        @Override
        protected @NotNull SolderingTableRecipe loadRecipe(@NotNull NamespacedKey key, @NotNull ConfigSection section) {
            List<String> pattern = section.getOrThrow("pattern", ConfigAdapter.LIST.from(ConfigAdapter.STRING));
            Preconditions.checkArgument(pattern.size() == 5, "pattern must be exactly of length 5");
            Map<Character, ItemChoice> choiceKey = section.getOrThrow("key", ConfigAdapter.MAP.from(ConfigAdapter.CHAR, ConfigAdapter.ITEM_CHOICE));

            List<@Nullable ItemChoice> ingredients = new ArrayList<>(5 * 5);
            for (String row : pattern) {
                Preconditions.checkArgument(row.length() == 5, "Each row in pattern must be exactly of length 5");
                for (char c : row.toCharArray()) {
                    if (c == ' ') {
                        ingredients.add(null);
                        continue;
                    }

                    ItemChoice choice = choiceKey.get(c);
                    Preconditions.checkNotNull(choice, "Choice %s not found", c);
                    ingredients.add(choice);
                }
            }

            return new SolderingTableRecipe(
                    key,
                    Collections.unmodifiableList(ingredients),
                    section.getOrThrow("result", ConfigAdapter.ITEM_STACK)
            );
        }
    };

    @Override
    public @NotNull List<FluidOrItemChoice> getInputs() {
        List<FluidOrItemChoice> choices = new ArrayList<>();
        choices.add(ItemChoice.fuzzy(PylonItems.PRINTED_CIRCUIT_BOARD));
        for (ItemChoice choice : ingredients) {
            if (choice == null) continue;
            choices.add(choice);
        }
        choices.add(ItemChoice.fuzzy(PylonItems.SOLDER.asQuantity(solderAmount())));
        return choices;
    }

    @Override
    public @NotNull List<FluidOrItem> getResults() {
        return List.of(FluidOrItem.of(result));
    }

    @Override
    public @NotNull Gui display() {
        var gui = Gui.builder()
                .setStructure(
                        "# # A B C D E # #",
                        "p # F G H I J # t",
                        "# # K L M N O # #",
                        "s # P Q R S T # o",
                        "# # U V W X Y # #"
                )
                .addIngredient('#', GuiItems.backgroundBlack())
                .addIngredient('p', ItemButton.of(PylonItems.PRINTED_CIRCUIT_BOARD))
                .addIngredient('t', ItemButton.of(PylonItems.SOLDERING_TABLE))
                .addIngredient('s', ItemButton.of(PylonItems.SOLDER.asQuantity(solderAmount())))
                .addIngredient('o', ItemButton.of(result));
        GuiItems.fillItemsSequential(gui, 'A', Lists.transform(ingredients, ItemButton::of));
        return gui.build();
    }

    public int solderAmount() {
        int amount = 0;
        for (ItemChoice choice : ingredients) {
            if (choice != null) {
                amount++;
            }
        }
        return amount;
    }
}