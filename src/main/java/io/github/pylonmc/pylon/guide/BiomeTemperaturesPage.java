package io.github.pylonmc.pylon.guide;

import io.github.pylonmc.pylon.PylonItems;
import io.github.pylonmc.pylon.content.machines.electricity.generation.ThermalDifferenceGenerator;
import io.github.pylonmc.rebar.guide.button.PageButton;
import io.github.pylonmc.rebar.guide.pages.base.SimpleStaticGuidePage;
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.util.*;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.Registry;
import org.bukkit.block.Biome;
import xyz.xenondevs.invui.item.Item;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;

public class BiomeTemperaturesPage extends SimpleStaticGuidePage {

    private static final BiomeTemperaturesPage INSTANCE = new BiomeTemperaturesPage();
    @Getter
    private static final Item button = new PageButton(
            ItemStackBuilder.copyOf(PylonItems.THERMAL_DIFFERENCE_GENERATOR)
                    .name(Component.translatable("pylon.guide.page.biome_temperatures"))
                    .lore(Collections.emptyList())
                    .build(),
            INSTANCE
    );

    private BiomeTemperaturesPage() {
        List<Item> items = new ArrayList<>();
        Registry<Biome> biomes = RegistryAccess.registryAccess().getRegistry(RegistryKey.BIOME);
        for (Biome biome : biomes.stream().sorted(Comparator.comparing(Keyed::getKey)).toList()) {
            var temp = ThermalDifferenceGenerator.getBiomeTemperature(biome);
            Material material = switch (temp) {
                case FROZEN -> Material.BLUE_ICE;
                case COLD -> Material.SNOW_BLOCK;
                case NORMAL -> Material.GRASS_BLOCK;
                case WARM -> Material.TERRACOTTA;
                case HOT -> Material.SAND;
            };

            items.add(Item.simple(ItemStackBuilder.of(material)
                    .name(Component.translatable(biome.translationKey()))
                    .lore(Component.translatable("pylon.guide.biome-temperature." + temp.name().toLowerCase(Locale.ROOT)))
                    .build()
            ));
        }
        super(pylonKey("biome_temperatures"), items);
    }
}
