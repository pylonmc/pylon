package io.github.pylonmc.pylon.guide;

import io.github.pylonmc.pylon.PylonItems;
import io.github.pylonmc.pylon.content.machines.hydraulics.HydraulicFarmer;
import io.github.pylonmc.rebar.guide.button.ItemButton;
import io.github.pylonmc.rebar.guide.button.PageButton;
import io.github.pylonmc.rebar.guide.pages.base.SimpleDynamicGuidePage;
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ItemType;
import org.jspecify.annotations.NonNull;
import xyz.xenondevs.invui.item.Item;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Stream;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;

public class FarmerCropsPage extends SimpleDynamicGuidePage {
    public static final FarmerCropsPage INSTANCE = new FarmerCropsPage();

    @Getter
    private static final Item button = new PageButton(
            ItemStackBuilder.copyOf(PylonItems.HYDRAULIC_FARMER)
                    .name(Component.translatable("pylon.guide.page.farmer_crops"))
                    .build(),
            INSTANCE
    );

    private FarmerCropsPage() {
        super(pylonKey("farmer_crops"), FarmerCropsPage::getButtons);
    }

    private static @NonNull List<Item> getButtons() {
        ArrayList<Item> result = new ArrayList<>();
        HydraulicFarmer.CROP_TO_PLANT.forEach((soil, plantList) -> {
            String key = "soil_" + soil.name().toLowerCase(Locale.ROOT);
            var page = new SimpleDynamicGuidePage(
                    pylonKey(key),
                    () -> plantList.keySet()
                            .stream()
                            .map(Material::asItemType)
                            .filter(Objects::nonNull)
                            .map(ItemType::createItemStack)
                            .map(ItemButton::of)
                            .toList()
            );

            // I am forced to use a rebar translation where I repeat the item names... whatever
            Item button = new PageButton(
                    ItemStackBuilder.of(soil)
                            .name(Component.translatable("pylon.guide.page." + key)),
                    page
            );

            result.add(button);
        });

        // harvests any that are not in the list before
        var page = new SimpleDynamicGuidePage(
                pylonKey("harvests"),
                () -> Stream.of(ItemType.PUMPKIN, ItemType.SUGAR_CANE)
                        .map(ItemType::createItemStack)
                        .map(ItemButton::of)
                        .toList()
        );
        Item anyButton = new PageButton(
                ItemStackBuilder.of(Material.COBBLESTONE)
                        .name(Component.translatable("pylon.guide.page.harvests")),
                page
        );
        result.add(anyButton);

        return result;
    }
}
