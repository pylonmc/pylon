package io.github.pylonmc.pylon.content.machines.boiler;

import com.destroystokyo.paper.ParticleBuilder;
import io.github.pylonmc.pylon.PylonKeys;
import io.github.pylonmc.rebar.block.MultiblockStructure;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.entity.display.ItemDisplayBuilder;
import io.github.pylonmc.rebar.entity.display.TextDisplayBuilder;
import io.github.pylonmc.rebar.entity.display.transform.TransformBuilder;
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder;
import io.github.pylonmc.rebar.util.RebarUtils;
import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.TextDisplay;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;


public class LargeFluidBoiler extends AbstractFluidFuelBoiler {

    private static final Map<BlockFace, MultiblockStructure> STRUCTURE_CACHE = new HashMap<>();

    public ItemStackBuilder panelStack = ItemStackBuilder.of(Material.YELLOW_TERRACOTTA)
            .addCustomModelDataString(getKey() + ":panel");
    public ItemStackBuilder gratingStack = ItemStackBuilder.of(Material.COPPER_BARS)
            .addCustomModelDataString(getKey() + ":grating");

    public final double minFuelConsumption = getSettingOrThrow("min-fuel-consumption", ConfigAdapter.DOUBLE);
    public final double maxFuelConsumption = getSettingOrThrow("max-fuel-consumption", ConfigAdapter.DOUBLE);

    @SuppressWarnings("unused")
    public LargeFluidBoiler(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);

        BlockFace perpendicular = RebarUtils.rotateFaceToReference(getFacing(), BlockFace.WEST);

        addEntity("panel", new ItemDisplayBuilder()
                .itemStack(panelStack)
                .transformation(new TransformBuilder()
                        .lookAlong(perpendicular.getOppositeFace())
                        .translate(-0.5, -0.5, 4)
                        .scale(1.4, 1.4, 6.999)
                )
                .build(getBlock().getLocation().toCenterLocation().add(perpendicular.getDirection()))
        );

        addEntity("grating-1", new ItemDisplayBuilder()
                .itemStack(gratingStack)
                .transformation(new TransformBuilder()
                        .lookAlong(perpendicular)
                        .translate(0.5, -0.5, -0.5)
                        .scale(1.3, 1.3, 0.199)
                )
                .build(getBlock().getLocation().toCenterLocation().add(perpendicular.getDirection()))
        );

        // im a genius omg
        addEntity("grating-2", new ItemDisplayBuilder()
                .itemStack(gratingStack)
                .transformation(new TransformBuilder()
                        .lookAlong(perpendicular.getOppositeFace())
                        .translate(-0.5, -0.5, 0.5)
                        .scale(1.3, 1.3, 0.2)
                )
                .build(getBlock().getLocation().toCenterLocation().add(perpendicular.getDirection()))
        );

        addEntity("fire", new TextDisplayBuilder()
                .text(Component.text(" "))
                .transformation(new TransformBuilder()
                        .lookAlong(perpendicular)
                        .translate(0.42, -0.9, -0.499)
                        .scale(6.0, 3.5, 0.001)
                )
                .backgroundColor(Color.BLACK)
                .brightness(15)
                .build(getBlock().getLocation().toCenterLocation().add(perpendicular.getDirection()))
        );
    }

    @SuppressWarnings("unused")
    public LargeFluidBoiler(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    public @NotNull MultiblockStructure getStructure() {
        return STRUCTURE_CACHE.computeIfAbsent(getFacing(), LargeFluidBoiler::createStructure);
    }

    private static MultiblockStructure createStructure(BlockFace face) {
        BlockData stairs1 = Material.BRICK_STAIRS.createBlockData("[half=top,facing=" + face.name().toLowerCase() + "]");
        BlockData stairs2 = Material.BRICK_STAIRS.createBlockData("[half=top,facing=" + face.getOppositeFace().name().toLowerCase() + "]");
        BlockData stairs3 = Material.BRICK_STAIRS.createBlockData("[facing=" + face.name().toLowerCase() + "]");
        BlockData stairs4 = Material.BRICK_STAIRS.createBlockData("[facing=" + face.getOppositeFace().name().toLowerCase() + "]");

        return new MultiblockStructure()
                .add(0, -1, 1, stairs1)
                .add(0, -1, 0, stairs2)
                .add(0, 0, 1, stairs3)

                .add(1, -1, 1, stairs1)
                .add(1, -1, 0, stairs2)
                .add(1, 0, 1, stairs3)
                .add(1, 0, 0, stairs4)

                .add(2, -1, 1, Material.BRICKS)
                .add(2, -1, 0, Material.BRICKS)
                .add(2, 0, 1, stairs3)
                .add(2, 0, 0, stairs4)

                .add(3, -1, 1, Material.BRICKS)
                .add(3, -1, 0, Material.BRICKS)
                .add(3, 0, 1, stairs3)
                .add(3, 0, 0, stairs4)

                .add(4, -1, 1, Material.BRICKS)
                .add(4, -1, 0, Material.BRICKS)
                .add(4, 0, 1, stairs3)
                .add(4, 0, 0, stairs4)

                .add(5, -1, 1, stairs1)
                .add(5, -1, 0, stairs2)
                .add(5, 0, 1, stairs3)
                .add(5, 0, 0, stairs4)

                .add(6, -1, 1, stairs1)
                .add(6, -1, 0, stairs2)
                .add(6, 0, 1, stairs3)
                .add(6, 0, 0, stairs4)

                .add(2, -1, 2, PylonKeys.SMOKESTACK_RING)
                .add(2, 0, 2, PylonKeys.SMOKESTACK_RING)
                .add(2, 1, 2, PylonKeys.SMOKESTACK_RING)
                .add(2, 2, 2, PylonKeys.SMOKESTACK_RING)
                .add("smokestack_cap_1", 2, 3, 2, PylonKeys.SMOKESTACK_CAP)

                .add(4, -1, 2, PylonKeys.SMOKESTACK_RING)
                .add(4, 0, 2, PylonKeys.SMOKESTACK_RING)
                .add(4, 1, 2, PylonKeys.SMOKESTACK_RING)
                .add(4, 2, 2, PylonKeys.SMOKESTACK_RING)
                .add(4, 3, 2, PylonKeys.SMOKESTACK_RING)
                .add("smokestack_cap_2", 4, 4, 2, PylonKeys.SMOKESTACK_CAP)

                .add("water_input", 3, -1, -1, PylonKeys.FLUID_INPUT_HATCH)
                .add("steam_output", 4, -1, -1, PylonKeys.FLUID_OUTPUT_HATCH)
                .add("fuel_input", 2, -1, -1, PylonKeys.FLUID_INPUT_HATCH);
    }

    @Override
    public void tick() {
        if (!isFormedAndFullyLoaded()) {
            return;
        }

        super.update(minFuelConsumption, maxFuelConsumption);

        if (fuelBurntLastUpdate > 0.01) {
            int count = RANDOM.nextInt(2 + (int) (10 * fuelBurntLastUpdate / maxFuelConsumption));
            for (int i = 0; i < count; i++) {
                double offset = 0.3 * RANDOM.nextDouble();
                new ParticleBuilder(Particle.CAMPFIRE_COSY_SMOKE)
                        .offset(0, 1, 0)
                        .count(0)
                        .speed(0.04)
                        .location(getMultiblockBlock("smokestack_cap_1").getLocation().toCenterLocation().add(0, offset, 0))
                        .spawn();
            }

            count = RANDOM.nextInt(2 + (int) (10 * fuelBurntLastUpdate / maxFuelConsumption));
            for (int i = 0; i < count; i++) {
                double offset = 0.3 * RANDOM.nextDouble();
                new ParticleBuilder(Particle.CAMPFIRE_COSY_SMOKE)
                        .offset(0, 1, 0)
                        .count(0)
                        .speed(0.04)
                        .location(getMultiblockBlock("smokestack_cap_2").getLocation().toCenterLocation().add(0, offset, 0))
                        .spawn();
            }
        }

        TextDisplay fire = getHeldEntityOrThrow(TextDisplay.class, "fire");
        fire.setInterpolationDelay(0);
        fire.setInterpolationDuration(getTickInterval());
        fire.setBackgroundColor(fireColor());
    }
}
