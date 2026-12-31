package io.github.pylonmc.pylon.guide;

import io.github.pylonmc.pylon.PylonFluids;
import io.github.pylonmc.rebar.guide.button.ItemButton;
import io.github.pylonmc.rebar.guide.button.PageButton;
import io.github.pylonmc.rebar.guide.pages.base.SimpleDynamicGuidePage;
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder;
import io.github.pylonmc.rebar.item.interfaces.VanillaFurnaceFuel;
import io.github.pylonmc.rebar.registry.RebarRegistry;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.ItemType;
import org.jspecify.annotations.NonNull;
import xyz.xenondevs.invui.item.Item;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;

public class VanillaFuelsPage extends SimpleDynamicGuidePage {
    public static final VanillaFuelsPage INSTANCE = new VanillaFuelsPage();

    @Getter
    private static final Item button = new PageButton(
            ItemStackBuilder.of(PylonFluids.BIODIESEL.getItem())
                    .name(Component.translatable("pylon.guide.page.vanilla_fuels"))
                    .build(),
            INSTANCE
    );

    private VanillaFuelsPage() {
        super(pylonKey("vanilla_fuels"), VanillaFuelsPage::getButtons);
    }

    private static List<Item> buttons = null;
    private static @NonNull List<Item> getButtons() {
        if (buttons != null) {
            return buttons;
        }

        var vanillaFuels = new ArrayList<>(Arrays.stream(Material.values())
                .map(Material::asItemType)
                .filter(Objects::nonNull)
                .filter(ItemType::isFuel)
                .map(ItemType::createItemStack)
                .map(ItemButton::of)
                .toList());

        RebarRegistry.ITEMS.forEach(it -> {
            if (VanillaFurnaceFuel.class.isAssignableFrom(it.getItemClass())) {
                vanillaFuels.add(
                        ItemButton.of(
                                it.createNewItemStack()
                        )
                );
            }
        });

        buttons = vanillaFuels;
        return vanillaFuels;
    }
}
