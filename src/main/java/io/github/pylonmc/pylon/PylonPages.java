package io.github.pylonmc.pylon;

import io.github.pylonmc.rebar.content.guide.RebarGuide;
import io.github.pylonmc.rebar.guide.pages.base.SimpleStaticGuidePage;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;

public class PylonPages {

    public static final SimpleStaticGuidePage SCIENCE = new SimpleStaticGuidePage(pylonKey("science"));
    public static final SimpleStaticGuidePage RESOURCES_METALS = new SimpleStaticGuidePage(pylonKey("resources_metals"));
    public static final SimpleStaticGuidePage RESOURCES_CORE_CHUNKS = new SimpleStaticGuidePage(pylonKey("resources_core_chunks"));
    public static final SimpleStaticGuidePage RESOURCES_MAGIC = new SimpleStaticGuidePage(pylonKey("resources_magic"));
    public static final SimpleStaticGuidePage RESOURCES_MISCELLANEOUS = new SimpleStaticGuidePage(pylonKey("resources_miscellaneous"));
    public static final SimpleStaticGuidePage RESOURCES = new SimpleStaticGuidePage(pylonKey("resources"));
    public static final SimpleStaticGuidePage SIMPLE_COMPONENTS = new SimpleStaticGuidePage(pylonKey("simple_components"));
    public static final SimpleStaticGuidePage MECHANICAL_COMPONENTS = new SimpleStaticGuidePage(pylonKey("mechanical_components"));
    public static final SimpleStaticGuidePage ELECTRICAL_COMPONENTS = new SimpleStaticGuidePage(pylonKey("electrical_components"));
    public static final SimpleStaticGuidePage MAGIC_COMPONENTS = new SimpleStaticGuidePage(pylonKey("magic_components"));
    public static final SimpleStaticGuidePage CONSTRUCTION_COMPONENTS = new SimpleStaticGuidePage(pylonKey("construction_components"));
    public static final SimpleStaticGuidePage HATCHES = new SimpleStaticGuidePage(pylonKey("hatches"));
    public static final SimpleStaticGuidePage COMPONENTS = new SimpleStaticGuidePage(pylonKey("components"));
    public static final SimpleStaticGuidePage TOOLS = new SimpleStaticGuidePage(pylonKey("tools"));
    public static final SimpleStaticGuidePage COMBAT = new SimpleStaticGuidePage(pylonKey("combat"));
    public static final SimpleStaticGuidePage TALISMANS = new SimpleStaticGuidePage(pylonKey("talismans"));
    public static final SimpleStaticGuidePage ARMOUR = new SimpleStaticGuidePage(pylonKey("armour"));
    public static final SimpleStaticGuidePage FOOD = new SimpleStaticGuidePage(pylonKey("food"));
    public static final SimpleStaticGuidePage BUILDING = new SimpleStaticGuidePage(pylonKey("building"));
    public static final SimpleStaticGuidePage ASSEMBLING = new SimpleStaticGuidePage(pylonKey("assembling"));
    public static final SimpleStaticGuidePage SIMPLE_MACHINES = new SimpleStaticGuidePage(pylonKey("simple_machines"));
    public static final SimpleStaticGuidePage SMELTING = new SimpleStaticGuidePage(pylonKey("smelting"));
    public static final SimpleStaticGuidePage LOGISTICS_SILOS = new SimpleStaticGuidePage(pylonKey("logistics_silos"));
    public static final SimpleStaticGuidePage LOGISTICS_CARGO = new SimpleStaticGuidePage(pylonKey("logistics_cargo"));
    public static final SimpleStaticGuidePage LOGISTICS = new SimpleStaticGuidePage(pylonKey("logistics"));
    public static final SimpleStaticGuidePage FLUID_HANDLING_PIPES_AND_TANKS = new SimpleStaticGuidePage(pylonKey("fluid_handling_pipes_and_tanks"));
    public static final SimpleStaticGuidePage FLUID_HANDLING_FLUID_MACHINES = new SimpleStaticGuidePage(pylonKey("fluid_handling_fluid_machines"));
    public static final SimpleStaticGuidePage FLUID_HANDLING = new SimpleStaticGuidePage(pylonKey("fluid_handling"));
    public static final SimpleStaticGuidePage BOILERS = new SimpleStaticGuidePage(pylonKey("boilers"));
    public static final SimpleStaticGuidePage HYDRAULIC_MACHINES = new SimpleStaticGuidePage(pylonKey("hydraulics_hydraulic_machines"));
    public static final SimpleStaticGuidePage HYDRAULIC_PURIFICATION = new SimpleStaticGuidePage(pylonKey("hydraulics_hydraulic_purification"));
    public static final SimpleStaticGuidePage HYDRAULICS = new SimpleStaticGuidePage(pylonKey("hydraulics"));
    public static final SimpleStaticGuidePage OIL_EXTRACTION = new SimpleStaticGuidePage(pylonKey("petrochemicals_oil_extraction"));
    public static final SimpleStaticGuidePage OIL_REFINING = new SimpleStaticGuidePage(pylonKey("petrochemicals_oil_refining"));
    public static final SimpleStaticGuidePage PETROCHEMICALS = new SimpleStaticGuidePage(pylonKey("petrochemicals"));
    public static final SimpleStaticGuidePage DIESEL_MACHINES = new SimpleStaticGuidePage(pylonKey("diesel_machines"));
    public static final SimpleStaticGuidePage ELECTRICITY = new SimpleStaticGuidePage(pylonKey("electricity"));
    public static final SimpleStaticGuidePage ELECTRICITY_ELECTRIC_UTILITIES = new SimpleStaticGuidePage(pylonKey("electricity_electric_utilities"));
    public static final SimpleStaticGuidePage ELECTRICITY_ELECTRIC_GENERATORS = new SimpleStaticGuidePage(pylonKey("electricity_electric_generators"));
    public static final SimpleStaticGuidePage ELECTRICITY_ELECTRIC_MACHINES = new SimpleStaticGuidePage(pylonKey("electricity_electric_machines"));
    public static final SimpleStaticGuidePage LOGIC = new SimpleStaticGuidePage(pylonKey("logic"));
    public static final SimpleStaticGuidePage CREATIVE_ITEMS = new SimpleStaticGuidePage(pylonKey("creative_items")) {
        @Override
        public boolean shouldDisplay(@NotNull Player player) {
            return player.hasPermission("rebar.guide.view_admin_pages");
        }
    };

    public static void initialise() {
        RebarGuide.getRootPage().addPage(PylonItems.LOUPE, SCIENCE);

        RESOURCES.addPage(PylonItems.BRONZE_INGOT, RESOURCES_METALS);
        RESOURCES.addPage(PylonItems.SHALLOW_CORE_CHUNK, RESOURCES_CORE_CHUNKS);
        RESOURCES.addPage(PylonItems.COVALENT_BINDER, RESOURCES_MAGIC);
        RESOURCES.addPage(PylonItems.UNFIRED_REFRACTORY_BRICK, RESOURCES_MISCELLANEOUS);
        RebarGuide.getRootPage().addPage(PylonItems.COPPER_DUST, RESOURCES);

        COMPONENTS.addPage(PylonItems.IRON_SHEET, SIMPLE_COMPONENTS);
        COMPONENTS.addPage(PylonItems.ELECTRIC_GRINDSTONE, MECHANICAL_COMPONENTS);
        COMPONENTS.addPage(PylonItems.PRINTED_CIRCUIT_BOARD, ELECTRICAL_COMPONENTS);
        COMPONENTS.addPage(PylonItems.PORTABILITY_CATALYST, MAGIC_COMPONENTS);
        COMPONENTS.addPage(PylonItems.BRONZE_FOUNDATION, CONSTRUCTION_COMPONENTS);
        COMPONENTS.addPage(PylonItems.FLUID_INPUT_HATCH, HATCHES);
        RebarGuide.getRootPage().addPage(PylonItems.BRONZE_DRILL_BIT, COMPONENTS);

        RebarGuide.getRootPage().addPage(PylonItems.BRONZE_PICKAXE, TOOLS);

        RebarGuide.getRootPage().addPage(PylonItems.BEHEADING_SWORD, COMBAT);

        RebarGuide.getRootPage().addPage(PylonItems.HEALTH_TALISMAN_SIMPLE, TALISMANS);

        RebarGuide.getRootPage().addPage(PylonItems.BRONZE_CHESTPLATE, ARMOUR);

        RebarGuide.getRootPage().addPage(Material.APPLE, FOOD);

        RebarGuide.getRootPage().addPage(PylonItems.ELEVATOR_1, BUILDING);

        RebarGuide.getRootPage().addPage(PylonItems.ASSEMBLY_TABLE, ASSEMBLING);

        RebarGuide.getRootPage().addPage(PylonItems.PRESS, SIMPLE_MACHINES);

        RebarGuide.getRootPage().addPage(PylonItems.SMELTERY_CONTROLLER, SMELTING);

        LOGISTICS.addPage(PylonItems.TIN_SILO, LOGISTICS_SILOS);
        LOGISTICS.addPage(PylonItems.CARGO_EXTRACTOR, LOGISTICS_CARGO);
        RebarGuide.getRootPage().addPage(PylonItems.CARGO_SPLITTER, LOGISTICS);

        FLUID_HANDLING.addPage(PylonItems.PORTABLE_FLUID_TANK_COPPER, FLUID_HANDLING_PIPES_AND_TANKS);
        FLUID_HANDLING.addPage(PylonItems.FLUID_METER, FLUID_HANDLING_FLUID_MACHINES);
        FLUID_HANDLING.addPage(PylonItems.SMALL_BOILER, BOILERS);
        RebarGuide.getRootPage().addPage(PylonItems.FLUID_PIPE_BRONZE, FLUID_HANDLING);

        HYDRAULICS.addPage(PylonItems.HYDRAULIC_PIPE_BENDER, HYDRAULIC_MACHINES);
        HYDRAULICS.addPage(PylonItems.SOLAR_HYDRAULIC_PURIFIER_2, HYDRAULIC_PURIFICATION);
        RebarGuide.getRootPage().addPage(PylonItems.HYDRAULIC_TABLE_SAW, HYDRAULICS);

        PETROCHEMICALS.addPage(PylonItems.HYDRAULIC_PUMPJACK, OIL_EXTRACTION);
        PETROCHEMICALS.addPage(PylonItems.BIOREFINERY, OIL_REFINING);
        RebarGuide.getRootPage().addPage(PylonItems.OIL_SAMPLE_DRILL, PETROCHEMICALS);

        RebarGuide.getRootPage().addPage(PylonItems.DIESEL_PIPE_BENDER, DIESEL_MACHINES);

        ELECTRICITY.addPage(PylonItems.GAS_TURBINE, ELECTRICITY_ELECTRIC_GENERATORS);
        ELECTRICITY.addPage(PylonItems.ELECTRIC_GRINDSTONE, ELECTRICITY_ELECTRIC_MACHINES);
        ELECTRICITY.addPage(PylonItems.WIRE_HUB, ELECTRICITY_ELECTRIC_UTILITIES);
        RebarGuide.getRootPage().addPage(PylonItems.WIRE_1_GAUGE, ELECTRICITY); // TODO change to battery when added?

        RebarGuide.getRootPage().addPage(PylonItems.RELAY, LOGIC);

        RebarGuide.getRootPage().addPage(PylonItems.FLUID_PIPE_CREATIVE, CREATIVE_ITEMS);
    }
}
