package io.github.pylonmc.pylon;

import io.github.pylonmc.pylon.api.EffectProperty;
import io.github.pylonmc.pylon.api.FlammableProperty;
import io.github.pylonmc.pylon.api.GasProperty;
import io.github.pylonmc.pylon.api.MeltingPointProperty;
import io.github.pylonmc.pylon.content.machines.smelting.Slurry;
import io.github.pylonmc.rebar.content.guide.RebarGuide;
import io.github.pylonmc.rebar.fluid.RebarFluid;
import io.github.pylonmc.rebar.fluid.properties.FluidTemperature;
import io.github.pylonmc.rebar.recipe.ingredient.IngredientCalculator;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;

public final class PylonFluids {

    private PylonFluids() {
        throw new AssertionError("Utility class");
    }

    public static final RebarFluid WATER = new RebarFluid(
            pylonKey("water"),
            TextColor.fromHexString("#4040ff"),
            Material.BLUE_CONCRETE
    ).addProperty(FluidTemperature.NORMAL);
    static {
        WATER.register();
        IngredientCalculator.addBaseIngredient(WATER);
    }

    public static final RebarFluid LAVA = new RebarFluid(
            pylonKey("lava"),
            TextColor.fromHexString("#fc4e03"),
            Material.ORANGE_CONCRETE
    ).addProperty(FluidTemperature.HOT);
    static {
        LAVA.register();
        IngredientCalculator.addBaseIngredient(LAVA);
    }

    public static final RebarFluid POWDER_SNOW = new RebarFluid(
            pylonKey("powder_snow"),
            TextColor.fromHexString("#e8e8e8"),
            Material.SNOW_BLOCK
    ).addProperty(FluidTemperature.COLD);
    static {
        POWDER_SNOW.register();
        IngredientCalculator.addBaseIngredient(POWDER_SNOW);
    }

    public static final RebarFluid STEAM = new RebarFluid(
            pylonKey("steam"),
            TextColor.fromHexString("#ffffff"),
            Material.WHITE_STAINED_GLASS
    ).addProperty(FluidTemperature.HOT).addProperty(new GasProperty());
    static {
        STEAM.register();
    }

    public static final RebarFluid PLANT_OIL = new RebarFluid(
            pylonKey("plant_oil"),
            TextColor.fromHexString("#c4b352"),
            Material.YELLOW_CONCRETE_POWDER
    ).addProperty(FluidTemperature.NORMAL).addProperty(new FlammableProperty(110));
    static {
        PLANT_OIL.register();
        IngredientCalculator.addBaseIngredient(PLANT_OIL);
    }

    public static final RebarFluid HYDRAULIC_FLUID = new RebarFluid(
            pylonKey("hydraulic_fluid"),
            TextColor.fromHexString("#212d99"),
            Material.BLUE_CONCRETE_POWDER
    ).addProperty(FluidTemperature.NORMAL);
    static {
        HYDRAULIC_FLUID.register();
    }

    public static final RebarFluid DIRTY_HYDRAULIC_FLUID = new RebarFluid(
            pylonKey("dirty_hydraulic_fluid"),
            TextColor.fromHexString("#48459b"),
            Material.BROWN_CONCRETE_POWDER
    ).addProperty(FluidTemperature.NORMAL);
    static {
        DIRTY_HYDRAULIC_FLUID.register();
    }

    public static final RebarFluid REFLECTOR_FLUID = new RebarFluid(
            pylonKey("reflector_fluid"),
            TextColor.fromHexString("#d1c9ab"),
            Material.WHITE_CONCRETE_POWDER
    ).addProperty(FluidTemperature.NORMAL);
    static {
        REFLECTOR_FLUID.register();
    }

    public static final RebarFluid SUGARCANE = new RebarFluid(
            pylonKey("sugarcane"),
            TextColor.fromHexString("#a3ed2d"),
            Material.LIME_CONCRETE
    ).addProperty(FluidTemperature.NORMAL);
    static {
        SUGARCANE.register();
        RebarGuide.hideFluid(SUGARCANE.getKey());
    }

    public static final RebarFluid OIL = new RebarFluid(
            pylonKey("oil"),
            TextColor.fromHexString("#404040"),
            Material.BLACK_CONCRETE
    ).addProperty(FluidTemperature.NORMAL).addProperty(new FlammableProperty(160));
    static {
        OIL.register();
    }

    public static final RebarFluid ETHANOL = new RebarFluid(
            pylonKey("ethanol"),
            TextColor.fromHexString("#d8d8d8"),
            Material.LIGHT_GRAY_CONCRETE_POWDER
    ).addProperty(FluidTemperature.NORMAL).addProperty(new FlammableProperty(150));
    static {
        ETHANOL.register();
    }

    public static final RebarFluid BIODIESEL = new RebarFluid(
            pylonKey("biodiesel"),
            TextColor.fromHexString("#eaa627"),
            Material.YELLOW_CONCRETE
    ).addProperty(FluidTemperature.NORMAL).addProperty(new FlammableProperty(250));
    static {
        BIODIESEL.register();
    }

    public static final RebarFluid OBSCYRA = new RebarFluid(
            pylonKey("obscyra"),
            TextColor.fromHexString("#5c4a66"),
            Material.BLACK_CONCRETE
    ).addProperty(FluidTemperature.NORMAL);
    static {
        OBSCYRA.register();
    }

    public static final RebarFluid SULFUR = new RebarFluid(
            pylonKey("sulfur"),
            TextColor.fromHexString("#fff387"),
            Material.YELLOW_TERRACOTTA
    ).addProperty(FluidTemperature.HOT).addProperty(new MeltingPointProperty(112.8));
    static {
        SULFUR.register();
    }

    public static final RebarFluid MERCURY = new RebarFluid(
            pylonKey("mercury"),
            TextColor.fromHexString("#dedede"),
            Material.CYAN_TERRACOTTA
    ).addProperty(FluidTemperature.NORMAL).addProperty(new EffectProperty(new PotionEffect(PotionEffectType.WITHER, 20 * 20, 0)));
    static {
        MERCURY.register();
    }

    public static final RebarFluid TIN = new RebarFluid(
            pylonKey("tin"),
            TextColor.fromHexString("#62b98e"),
            Material.GREEN_TERRACOTTA
    ).addProperty(FluidTemperature.HOT).addProperty(new MeltingPointProperty(231.9));
    static {
        TIN.register();
    }

    public static final RebarFluid COPPER = new RebarFluid(
            pylonKey("copper"),
            TextColor.fromHexString("#e16f22"),
            Material.TERRACOTTA
    ).addProperty(FluidTemperature.HOT).addProperty(new MeltingPointProperty(1083));
    static {
        COPPER.register();
    }

    public static final RebarFluid IRON = new RebarFluid(
            pylonKey("iron"),
            TextColor.fromHexString("#e5d7b9"),
            Material.RED_TERRACOTTA
    ).addProperty(FluidTemperature.HOT).addProperty(new MeltingPointProperty(1538));
    static {
        IRON.register();
    }

    public static final RebarFluid BRONZE = new RebarFluid(
            pylonKey("bronze"),
            TextColor.fromHexString("#d4a796"),
            Material.BROWN_CONCRETE
    ).addProperty(FluidTemperature.HOT).addProperty(new MeltingPointProperty(950));
    static {
        BRONZE.register();
    }

    public static final RebarFluid GOLD = new RebarFluid(
            pylonKey("gold"),
            TextColor.fromHexString("#debc57"),
            Material.YELLOW_CONCRETE
    ).addProperty(FluidTemperature.HOT).addProperty(new MeltingPointProperty(1064));
    static {
        GOLD.register();
    }

    public static final RebarFluid STEEL = new RebarFluid(
            pylonKey("steel"),
            TextColor.fromHexString("#848484"),
            Material.GRAY_CONCRETE
    ).addProperty(FluidTemperature.HOT).addProperty(new MeltingPointProperty(1410));
    static {
        STEEL.register();
    }

    public static final RebarFluid NICKEL = new RebarFluid(
            pylonKey("nickel"),
            TextColor.fromHexString("#ededed"),
            Material.LIGHT_GRAY_CONCRETE
    ).addProperty(FluidTemperature.HOT).addProperty(new MeltingPointProperty(1455));
    static {
        NICKEL.register();
    }

    public static final RebarFluid SODIUM = new RebarFluid(
            pylonKey("sodium"),
            TextColor.fromHexString("#9ad4ed"),
            Material.LIGHT_GRAY_CONCRETE
    ).addProperty(FluidTemperature.HOT).addProperty(new MeltingPointProperty(97.8));
    static {
        SODIUM.register();
    }

    public static final RebarFluid SILICON = new RebarFluid(
            pylonKey("silicon"),
            TextColor.fromHexString("#edcbcc"),
            Material.LIGHT_GRAY_CONCRETE
    ).addProperty(FluidTemperature.HOT).addProperty(new MeltingPointProperty(1414));
    static {
        SILICON.register();
    }

    public static final RebarFluid SALT = new RebarFluid(
            pylonKey("salt"),
            TextColor.fromHexString("#edea87"),
            Material.YELLOW_CONCRETE
    ).addProperty(FluidTemperature.HOT).addProperty(new MeltingPointProperty(801));
    static {
        SALT.register();
    }

    public static final RebarFluid SILICA = new RebarFluid(
            pylonKey("silica"),
            TextColor.fromHexString("#ede6eb"),
            Material.WHITE_CONCRETE
    ).addProperty(FluidTemperature.HOT).addProperty(new MeltingPointProperty(1713));
    static {
        SILICA.register();
    }

    public static final RebarFluid SLURRY = new RebarFluid(
            pylonKey("slurry"),
            TextColor.fromHexString("#bcbcbc"),
            Material.LIGHT_GRAY_CONCRETE
    ).addProperty(FluidTemperature.NORMAL);
    static {
        SLURRY.register();
    }

    public static final RebarFluid COAL_SLURRY = new Slurry(
            pylonKey("slurry_coal"),
            TextColor.fromHexString("#343434"),
            PylonItems.COAL_DUST
    ).addProperty(FluidTemperature.NORMAL);
    static {
        COAL_SLURRY.register();
    }

    public static final RebarFluid CARBON_SLURRY = new Slurry(
            pylonKey("slurry_carbon"),
            TextColor.fromHexString("#464646"),
            PylonItems.CARBON
    ).addProperty(FluidTemperature.NORMAL);
    static {
        CARBON_SLURRY.register();
    }

    public static final RebarFluid RAW_TIN_SLURRY = new Slurry(
            pylonKey("slurry_raw_tin"),
            TextColor.fromHexString("#387154"),
            PylonItems.CRUSHED_RAW_TIN
    ).addProperty(FluidTemperature.NORMAL);
    static {
        RAW_TIN_SLURRY.register();
    }

    public static final RebarFluid RAW_COPPER_SLURRY = new Slurry(
            pylonKey("slurry_raw_copper"),
            TextColor.fromHexString("#8d4717"),
            PylonItems.CRUSHED_RAW_COPPER
    ).addProperty(FluidTemperature.NORMAL);
    static {
        RAW_COPPER_SLURRY.register();
    }

    public static final RebarFluid RAW_IRON_SLURRY = new Slurry(
            pylonKey("slurry_raw_iron"),
            TextColor.fromHexString("#887f6d"),
            PylonItems.CRUSHED_RAW_IRON
    ).addProperty(FluidTemperature.NORMAL);
    static {
        RAW_IRON_SLURRY.register();
    }

    public static final RebarFluid RAW_GOLD_SLURRY = new Slurry(
            pylonKey("slurry_raw_gold"),
            TextColor.fromHexString("#a0873f"),
            PylonItems.CRUSHED_RAW_GOLD
    ).addProperty(FluidTemperature.NORMAL);
    static {
        RAW_GOLD_SLURRY.register();
    }

    public static final RebarFluid REDSTONE_SLURRY = new Slurry(
            pylonKey("slurry_redstone"),
            TextColor.fromHexString("#841f1e"),
            ItemStack.of(Material.REDSTONE)
    ).addProperty(FluidTemperature.NORMAL);
    static {
        REDSTONE_SLURRY.register();
    }

    public static final RebarFluid SPONGE_IRON_SLURRY = new Slurry(
            pylonKey("slurry_sponge_iron"),
            TextColor.fromHexString("#847975"),
            PylonItems.SPONGE_IRON,
            500
    ).addProperty(FluidTemperature.NORMAL);
    static {
        SPONGE_IRON_SLURRY.register();
    }

    public static final RebarFluid LIQUID_XP = new RebarFluid(
            pylonKey("liquid_xp"),
            TextColor.fromHexString("#1dc420"),
            Material.LIME_CONCRETE
    ).addProperty(FluidTemperature.NORMAL);
    static {
        LIQUID_XP.register();
    }

    public static final RebarFluid VERY_HOT_EXHAUST = new RebarFluid(
            pylonKey("very_hot_exhaust"),
            TextColor.fromHexString("#ff0000"),
            Material.RED_STAINED_GLASS
    ).addProperty(FluidTemperature.HOT).addProperty(new GasProperty());
    static {
        VERY_HOT_EXHAUST.register();
    }

    public static final RebarFluid HOT_EXHAUST = new RebarFluid(
            pylonKey("hot_exhaust"),
            TextColor.fromHexString("#ff8000"),
            Material.ORANGE_STAINED_GLASS
    ).addProperty(FluidTemperature.HOT).addProperty(new GasProperty());
    static {
        HOT_EXHAUST.register();
    }

    public static final RebarFluid CHLORINE = new RebarFluid(
            pylonKey("chlorine"),
            TextColor.fromHexString("#d4ff14"),
            Material.LIME_STAINED_GLASS
    ).addProperty(FluidTemperature.NORMAL).addProperty(new GasProperty())
            .addProperty(new EffectProperty(new PotionEffect(PotionEffectType.POISON, 5 * 20, 2)));
    static {
        CHLORINE.register();
    }

    /**
     * Calling this function will run the static blocks
     */
    static void initialize() {
    }
}
