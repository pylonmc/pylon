package io.github.pylonmc.pylon;

import io.github.pylonmc.pylon.api.item.BatteryHoldingRebarItem;
import io.github.pylonmc.pylon.command.PylonCommand;
import io.github.pylonmc.pylon.content.building.Immobilizer;
import io.github.pylonmc.pylon.content.machines.fluid.Sprinkler;
import io.github.pylonmc.pylon.content.machines.simple.Grindstone;
import io.github.pylonmc.pylon.content.machines.smelting.Bloomery;
import io.github.pylonmc.pylon.content.resources.SodiumEntity;
import io.github.pylonmc.pylon.content.talismans.*;
import io.github.pylonmc.pylon.content.tools.SoulboundRune;
import io.github.pylonmc.pylon.content.tools.TapeMeasure;
import io.github.pylonmc.pylon.recipes.SaltRecipeListener;
import io.github.pylonmc.rebar.addon.RebarAddon;
import io.github.pylonmc.rebar.registry.RebarRegistry;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.util.Locale;
import lombok.Getter;
import org.bstats.bukkit.Metrics;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;

public class Pylon extends JavaPlugin implements RebarAddon {

    private static final int BSTATS_ID = 31410;
    private static Metrics metrics;

    @Getter
    private static Pylon instance;

    @Override
    public void onEnable() {
        instance = this;

        metrics = new Metrics(this, BSTATS_ID);

        registerWithRebar();

        saveDefaultConfig();

        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, commands -> {
            commands.registrar().register(PylonCommand.ROOT);
        });

        PylonItems.initialize();
        PylonEntities.initialize();
        PylonFluids.initialize();
        PylonRecipes.initialize();

        PluginManager pm = Bukkit.getPluginManager();
        pm.registerEvents(new Sprinkler.SprinklerPlaceListener(), this);
        pm.registerEvents(new Immobilizer.FreezeListener(), this);
        pm.registerEvents(new SoulboundRune.SoulboundRuneListener(), this);
        pm.registerEvents(new Bloomery.CreationListener(), this);
        pm.registerEvents(new Grindstone.PlaceListener(), this);
        pm.registerEvents(new FarmingTalisman.FarmingTalismanListener(), this);
        pm.registerEvents(new BarteringTalisman.BarteringTalismanListener(), this);
        pm.registerEvents(new BreedingTalisman.BreedingTalismanListener(), this);
        pm.registerEvents(new EnchantingTalisman.EnchantingListener(), this);
        pm.registerEvents(new HuntingTalisman.HuntingTalismanListener(), this);
        pm.registerEvents(new ExperienceTalisman.XPTalismanListener(), this);
        pm.registerEvents(new TapeMeasure.TapeMeasureListener(), this);
        pm.registerEvents(new BatteryHoldingRebarItem.CraftListener(), this);
        pm.registerEvents(new SaltRecipeListener(), this);
        pm.registerEvents(new SodiumEntity.CreationListener(), this);

        RebarRegistry.RESEARCHES.mapKey(pylonKey("simple_components"), pylonKey("components_1"));
        RebarRegistry.RESEARCHES.mapKey(pylonKey("scientific_revolution_4"), pylonKey("scientific_revolution_3"));
        RebarRegistry.ITEMS.mapKey(pylonKey("wire_1_gauge"), pylonKey("wire_1"));
        RebarRegistry.ITEMS.mapKey(pylonKey("wire_50_w"), pylonKey("wire_1"));
        RebarRegistry.ITEMS.mapKey(pylonKey("wire_200_w"), pylonKey("wire_2"));
        RebarRegistry.ITEMS.mapKey(pylonKey("wire_500_w"), pylonKey("wire_3"));
        RebarRegistry.ITEMS.mapKey(pylonKey("wire_2_kw"), pylonKey("wire_4"));
        RebarRegistry.ITEMS.mapKey(pylonKey("wire_10_kw"), pylonKey("wire_5"));
        RebarRegistry.ITEMS.mapKey(pylonKey("diesel_booster"), pylonKey("diesel_flight_booster"));
    }

    @Override
    public @NotNull JavaPlugin getJavaPlugin() {
        return instance;
    }

    @Override
    public @NotNull Material getMaterial() {
        return Material.COPPER_INGOT;
    }

    @Override
    public @NotNull Locale getDefaultLanguage() {
        return PylonConfig.DEFAULT_LANGUAGE;
    }
}
