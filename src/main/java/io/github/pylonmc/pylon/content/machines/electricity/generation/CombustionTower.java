package io.github.pylonmc.pylon.content.machines.electricity.generation;

import io.github.pylonmc.pylon.PylonFluids;
import io.github.pylonmc.pylon.PylonKeys;
import io.github.pylonmc.pylon.api.FlammableProperty;
import io.github.pylonmc.pylon.content.components.FluidInputHatch;
import io.github.pylonmc.pylon.content.components.FluidOutputHatch;
import io.github.pylonmc.rebar.block.MultiblockStructure;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.SimpleRebarMultiblock;
import io.github.pylonmc.rebar.block.interfaces.TickingRebarBlock;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.fluid.RebarFluid;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.util.RebarUtils;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import io.github.pylonmc.rebar.waila.WailaDisplay;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.Getter;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class CombustionTower extends RebarBlock implements
        TickingRebarBlock,
        SimpleRebarMultiblock {

    @Getter
    private final double exhaustProduction = getSettingOrThrow("exhaust-production", ConfigAdapter.DOUBLE);

    public static class Item extends RebarItem {

        @Getter
        private final double exhaustProduction = getSettingOrThrow("exhaust-production", ConfigAdapter.DOUBLE);

        @SuppressWarnings("unused")
        public Item(@NotNull ItemStack stack) {
            super(stack);
        }

        @Override
        public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
            return List.of(
                    RebarArgument.of("exhaust-production", UnitFormat.MILLIBUCKETS_PER_SECOND.format(exhaustProduction))
            );
        }
    }

    @SuppressWarnings("unused")
    public CombustionTower(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        setFacing(context.getFacing());
        setTickInterval(getSettingOrThrow("tick-interval", ConfigAdapter.INTEGER));
    }

    @SuppressWarnings("unused")
    public CombustionTower(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    public void tick() {
        if (!isFormedAndFullyLoaded()) return;

        FluidInputHatch inputHatch = getMultiblockComponentOrThrow(FluidInputHatch.class, "input");
        if (inputHatch.getFluidType() == null) return;

        FluidOutputHatch outputHatch = getMultiblockComponentOrThrow(FluidOutputHatch.class, "output");

        double secondsPassed = getTickInterval() / 20.0;
        double outputRatio = Math.min(outputHatch.getFluidSpaceRemaining() / (exhaustProduction * secondsPassed), 1);
        double theoreticalMaxFuel = secondsPassed / inputHatch.getFluidType().getProperty(FlammableProperty.class).secondsPerBucket() * 1000;
        double inputRatio = Math.min(inputHatch.getFluidAmount() / theoreticalMaxFuel, 1);
        double finalRatio = Math.min(outputRatio, inputRatio);

        inputHatch.removeFluid(theoreticalMaxFuel * finalRatio);
        outputHatch.addFluid(PylonFluids.VERY_HOT_EXHAUST, exhaustProduction * secondsPassed * finalRatio);

        Particle.CAMPFIRE_SIGNAL_SMOKE.builder()
                .location(getMultiblockComponentOrThrow("cap").getBlock().getLocation().toCenterLocation())
                .offset(0, 1, 0)
                .count(0)
                .speed(0.03)
                .spawn();
    }

    private static final Map<BlockFace, MultiblockStructure> STRUCTURES = new EnumMap<>(BlockFace.class);

    private static String faceNameRotated(BlockFace face, BlockFace reference) {
        return RebarUtils.rotateFaceToReference(reference, face).name().toLowerCase(Locale.ROOT);
    }

    private static MultiblockStructure createStructure(BlockFace face) {
        MultiblockStructure structure = new MultiblockStructure()
                .add("input", 0, 0, -2, PylonKeys.FLUID_INPUT_HATCH)
                .add("output", 0, 0, 2, PylonKeys.FLUID_OUTPUT_HATCH)

                .add(0, 2, 1, Material.BRICK_STAIRS.createBlockData("[facing=%s]".formatted(faceNameRotated(BlockFace.NORTH, face))))
                .add(0, 2, -1, Material.BRICK_STAIRS.createBlockData("[facing=%s]".formatted(faceNameRotated(BlockFace.SOUTH, face))))
                .add(1, 2, 0, Material.BRICK_STAIRS.createBlockData("[facing=%s]".formatted(faceNameRotated(BlockFace.WEST, face))))
                .add(-1, 2, 0, Material.BRICK_STAIRS.createBlockData("[facing=%s]".formatted(faceNameRotated(BlockFace.EAST, face))))

                .add(1, 2, 1,
                        Material.BRICK_STAIRS.createBlockData("[facing=%s,shape=outer_left]".formatted(faceNameRotated(BlockFace.NORTH, face))),
                        Material.BRICK_STAIRS.createBlockData("[facing=%s,shape=outer_right]".formatted(faceNameRotated(BlockFace.WEST, face)))
                )
                .add(-1, 2, 1,
                        Material.BRICK_STAIRS.createBlockData("[facing=%s,shape=outer_right]".formatted(faceNameRotated(BlockFace.NORTH, face))),
                        Material.BRICK_STAIRS.createBlockData("[facing=%s,shape=outer_left]".formatted(faceNameRotated(BlockFace.EAST, face)))
                )
                .add(-1, 2, -1,
                        Material.BRICK_STAIRS.createBlockData("[facing=%s,shape=outer_left]".formatted(faceNameRotated(BlockFace.SOUTH, face))),
                        Material.BRICK_STAIRS.createBlockData("[facing=%s,shape=outer_right]".formatted(faceNameRotated(BlockFace.EAST, face)))
                )
                .add(1, 2, -1,
                        Material.BRICK_STAIRS.createBlockData("[facing=%s,shape=outer_right]".formatted(faceNameRotated(BlockFace.SOUTH, face))),
                        Material.BRICK_STAIRS.createBlockData("[facing=%s,shape=outer_left]".formatted(faceNameRotated(BlockFace.WEST, face)))
                )

                .add(0, 2, 0, Material.BRICKS)
                .add(0, 3, 0, PylonKeys.SMOKESTACK_RING)
                .add(0, 4, 0, PylonKeys.SMOKESTACK_RING)
                .add("cap", 0, 5, 0, PylonKeys.SMOKESTACK_CAP);

        for (int y = 0; y <= 1; y++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    if (x == 0 && y == 0 && z == 0) continue;
                    structure.add(x, y, z, Material.BRICKS);
                }
            }
        }

        return structure;
    }

    @Override
    public @NotNull MultiblockStructure getStructure() {
        return STRUCTURES.computeIfAbsent(getFacing(), CombustionTower::createStructure);
    }

    @Override
    public void onMultiblockFormed() {
        SimpleRebarMultiblock.super.onMultiblockFormed();
        getMultiblockComponentOrThrow(FluidInputHatch.class, "input").setAllowedFluids(RebarFluid.fluidsWithProperty(FlammableProperty.class));
    }

    @Override
    public @Nullable WailaDisplay getWaila(@NotNull Player player) {
        return WailaDisplay.of(this, player);
    }
}