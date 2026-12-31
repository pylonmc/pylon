package io.github.pylonmc.pylon.guide;

import io.github.pylonmc.pylon.PylonItems;
import io.github.pylonmc.pylon.content.machines.hydraulics.HydraulicFarmer;
import io.github.pylonmc.rebar.guide.button.ItemButton;
import io.github.pylonmc.rebar.guide.button.PageButton;
import io.github.pylonmc.rebar.guide.pages.base.SimpleDynamicGuidePage;
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder;
import io.github.pylonmc.rebar.util.RebarUtils;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ItemType;
import org.jspecify.annotations.NonNull;
import xyz.xenondevs.invui.item.Item;

import java.util.*;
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
        HashSet<ItemType> result = new HashSet<>();
        HydraulicFarmer.CROP_TO_PLANT.values().forEach(( plantList) -> {
            plantList.keySet()
                    .stream()
                    .map(RebarUtils::getBlockItemFallback)
                    .map(ItemStack::getType)
                    .map(Material::asItemType)
                    .forEach(result::add);
        });

        HydraulicFarmer.CROPS_TO_BREAK.stream()
                .map(RebarUtils::getBlockItemFallback)
                .map(ItemStack::getType)
                .map(Material::asItemType)
                .forEach(result::add);

        return result.stream()
                .map(ItemType::createItemStack)
                .map(ItemButton::of)
                .toList();
    }
}
