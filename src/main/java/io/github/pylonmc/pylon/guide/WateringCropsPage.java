package io.github.pylonmc.pylon.guide;

import io.github.pylonmc.pylon.PylonFluids;
import io.github.pylonmc.pylon.PylonItems;
import io.github.pylonmc.rebar.guide.button.ItemButton;
import io.github.pylonmc.rebar.guide.button.PageButton;
import io.github.pylonmc.rebar.guide.pages.base.SimpleDynamicGuidePage;
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.inventory.ItemType;
import org.jspecify.annotations.NonNull;
import xyz.xenondevs.invui.item.Item;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;

public class WateringCropsPage extends SimpleDynamicGuidePage {
    public static final WateringCropsPage INSTANCE = new WateringCropsPage();

    @Getter
    private static final Item button = new PageButton(
            ItemStackBuilder.copyOf (PylonItems.WATERING_CAN)
                    .name(Component.translatable("pylon.guide.page.watering_crops"))
                    .build(),
            INSTANCE
    );

    private WateringCropsPage() {
        super(pylonKey("watering_crops"), WateringCropsPage::getButtons);
    }

    private static List<Item> buttons = null;
    private static @NonNull List<Item> getButtons() {
        if (buttons != null) {
            return buttons;
        }

        ArrayList<Item> crops = new ArrayList<>();

        Tag.BEE_GROWABLES.getValues()
                .stream()
                .map(Material::asItemType)
                .filter(Objects::nonNull)
                .map(ItemType::createItemStack)
                .map(ItemButton::of)
                .forEach(crops::add);

        Tag.SAPLINGS.getValues()
                .stream()
                .map(Material::asItemType)
                .filter(Objects::nonNull)
                .map(ItemType::createItemStack)
                .map(ItemButton::of)
                .forEach(crops::add);

        crops.add(ItemButton.of(ItemType.CACTUS.createItemStack()));
        crops.add(ItemButton.of(ItemType.SUGAR_CANE.createItemStack()));

        buttons = crops;
        return crops;
    }
}
