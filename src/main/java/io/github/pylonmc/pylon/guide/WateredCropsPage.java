package io.github.pylonmc.pylon.guide;

import io.github.pylonmc.pylon.PylonItems;
import io.github.pylonmc.rebar.guide.button.ItemButton;
import io.github.pylonmc.rebar.guide.button.PageButton;
import io.github.pylonmc.rebar.guide.pages.base.SimpleDynamicGuidePage;
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder;
import io.github.pylonmc.rebar.util.RebarUtils;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ItemType;
import org.jspecify.annotations.NonNull;
import xyz.xenondevs.invui.item.Item;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;

public class WateredCropsPage extends SimpleDynamicGuidePage {
    public static final WateredCropsPage INSTANCE = new WateredCropsPage();

    @Getter
    private static final Item button = new PageButton(
            ItemStackBuilder.copyOf (PylonItems.WATERING_CAN)
                    .name(Component.translatable("pylon.guide.page.watered_crops"))
                    .build(),
            INSTANCE
    );

    private WateredCropsPage() {
        super(pylonKey("watered_crops"), WateredCropsPage::getButtons);
    }

    private static List<Item> buttons = null;
    private static @NonNull List<Item> getButtons() {
        if (buttons != null) {
            return buttons;
        }

        Set<ItemStack> crops = new HashSet<>();

        Tag.BEE_GROWABLES.getValues()
                .stream()
                .map(RebarUtils::getBlockItemFallback)
                .forEach(crops::add);

        Tag.SAPLINGS.getValues()
                .stream()
                .map(RebarUtils::getBlockItemFallback)
                .forEach(crops::add);

        crops.add(ItemType.CACTUS.createItemStack());
        crops.add(ItemType.SUGAR_CANE.createItemStack());

        buttons = crops.stream().map(ItemButton::of).collect(Collectors.toList());
        return buttons;
    }
}
