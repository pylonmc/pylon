package io.github.pylonmc.pylon.content.machines.fluid;

import io.github.pylonmc.pylon.PylonKeys;
import io.github.pylonmc.pylon.content.components.FluidInputHatch;
import io.github.pylonmc.pylon.content.components.FluidOutputHatch;
import io.github.pylonmc.rebar.block.BlockStorage;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.RebarBlockSchema;
import io.github.pylonmc.rebar.block.context.BlockBreakContext;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.*;
import io.github.pylonmc.rebar.config.RebarConfig;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.fluid.RebarFluid;
import io.github.pylonmc.rebar.fluid.properties.FluidTemperature;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.util.ProgressBar;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import io.github.pylonmc.rebar.util.position.ChunkPosition;
import io.github.pylonmc.rebar.waila.Waila;
import io.github.pylonmc.rebar.waila.WailaDisplay;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import lombok.Getter;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3d;

import java.util.*;
import java.util.function.Consumer;

public class MultisizedFluidTank extends RebarBlock
        implements RebarMultiblock, TickingRebarBlock, FluidTankWithDisplayEntity, DirectionalRebarBlock, GhostBlockHolderRebarBlock, BlockBreakRebarBlockHandler {


    public final int maxWidth = getSettingOrThrow("max-width", ConfigAdapter.INTEGER);
    public final int maxHeight = getSettingOrThrow("max-height", ConfigAdapter.INTEGER);

    private final Int2ObjectMap<List<FluidTankCasing>> casings = new Int2ObjectOpenHashMap<>();
    private final List<FluidTemperature> allowedTemperatures = new ArrayList<>();

    @Getter
    private int currentWidth = 0;

    @Getter
    private int currentHeight = 0;

    @Getter
    private FluidTankCasing reference = null;

    private final List<FluidInputHatch> fluidInputHatches = new ArrayList<>();
    private final List<FluidOutputHatch> fluidOutputHatches = new ArrayList<>();

    public static class Item extends RebarItem {
        public final int maxWidth = getSettingOrThrow("max-width", ConfigAdapter.INTEGER);
        private final int maxHeight = getSettingOrThrow("max-height", ConfigAdapter.INTEGER);

        public Item(@NotNull ItemStack stack) {
            super(stack);
        }

        @Override
        public @NotNull List<RebarArgument> getPlaceholders() {
            return List.of(
                    RebarArgument.of("max-height", UnitFormat.BLOCKS.format(maxHeight)),
                    RebarArgument.of("max-width", UnitFormat.BLOCKS.format(maxWidth))
            );
        }
    }

    @SuppressWarnings("unused")
    public MultisizedFluidTank(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        setFacing(context.getFacing());
        createFluidDisplay(new Vector3d(0.0, 0.5, 0.0));
        setTickInterval(RebarConfig.FLUID_TICK_INTERVAL);
    }

    @SuppressWarnings("unused")
    public MultisizedFluidTank(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    public @NotNull Set<ChunkPosition> getChunksOccupied() {
        return Set.of(new ChunkPosition(getBlock()));
    }

    @Override
    public boolean checkFormed() {
        fullReset();
        Block block = getBlock();

        // check if platform is valid
        currentWidth = 0;

        for (int radius = maxWidth; radius >= 1; radius--) {
            if (isPlatformValid(block, radius, fluidOutputHatches::add, fluidInputHatches::add)) {
                currentWidth = radius;
                break;
            }
        }

        if (currentWidth == 0) return false;

        currentHeight = 0;
        reference = BlockStorage.getAs(block.getRelative(BlockFace.UP), FluidTankCasing.class);
        if (reference == null) {
            return false;
        }

        for (int y = 1; y <= maxHeight; y++) {
            Block current = block.getRelative(0, y, 0);
            ArrayList<FluidTankCasing> currentCasings = new ArrayList<>();
            if (!isTankPlatformValid(current, currentWidth, reference.getSchema().getKey(), currentCasings::add)) {
                break;
            }

            casings.put(y, currentCasings);
            currentHeight++;
        }

        if (currentHeight == 0) {
            reference = null;
            return false;
        }

        setHatchesAllowedFluids(null);
        allowedTemperatures.addAll(reference.allowedTemperatures);
        setHatchesDisplayVisibility(false);
        return true;
    }

    private boolean isPlatformValid(Block block, int radius, Consumer<FluidOutputHatch> outputHatchConsumer, Consumer<FluidInputHatch> inputHatchConsumer) {
        List<FluidInputHatch> inHatches = new ArrayList<>();
        List<FluidOutputHatch> outHatches = new ArrayList<>();

        // 3x3 --> radius 1 --> 1 each
        // 5x5 --> radius 2 --> 2 each
        // ...
        final int maxHatch = radius;

        for (int i = -radius; i <= radius; i++) {
            for (int j = -radius; j <= radius; j++) {
                if (i == 0 && j == 0) continue;

                RebarBlock rebarBlock = BlockStorage.get(
                        block.getRelative(i, 0, j)
                );

                if (rebarBlock == null) return false;

                RebarBlockSchema schema = rebarBlock.getSchema();
                if (schema.getKey().equals(PylonKeys.BRONZE_FOUNDATION)) {
                    continue;
                }

                var clazz = schema.getBlockClass();
                if (clazz == FluidInputHatch.class) {
                    inHatches.add((FluidInputHatch) rebarBlock);
                    if (inHatches.size() > maxHatch) return false;

                    continue;
                } else if (clazz == FluidOutputHatch.class) {
                    outHatches.add((FluidOutputHatch) rebarBlock);
                    if (outHatches.size() > maxHatch) return false;

                    continue;
                }

                return false;
            }
        }

        outHatches.forEach(outputHatchConsumer);
        inHatches.forEach(inputHatchConsumer);

        return true;
    }

    private boolean isTankPlatformValid(Block block, int radius, NamespacedKey key, Consumer<FluidTankCasing> consumer) {
        List<FluidTankCasing> blocks = new ArrayList<>();
        for (int i = -radius; i <= radius; i++) {
            for (int j = -radius; j <= radius; j++) {
                FluidTankCasing rebarBlock = BlockStorage.getAs(
                        block.getRelative(i, 0, j),
                        FluidTankCasing.class
                );

                if (rebarBlock == null || rebarBlock.getSchema().getKey() != key) {
                    return false;
                } else if (consumer != null) {
                    blocks.add(rebarBlock);
                }
            }
        }

        if (consumer != null) {
            blocks.forEach(consumer);
        }

        return true;
    }

    @Override
    public void onMultiblockFormed() {
        onMultiblockRefreshed();
    }

    @Override
    public void onMultiblockRefreshed() {
        if (reference == null) return;

        allowedTemperatures.clear();
        allowedTemperatures.addAll(reference.allowedTemperatures);
        setHatchesDisplayVisibility(false);
        setCapacity(currentHeight * (currentWidth * 2 + 1) * reference.capacity);
        setFluid(Math.min(getFluidCapacity(), getFluidAmount()));

        // figure out whatever to do here

        casings.forEach((y, list) -> {
            if (y == 1) {
                list.forEach(it -> it.setShape(currentHeight == 1 ? FluidTankCasing.Shape.SINGLE : FluidTankCasing.Shape.BOTTOM));
            } else if (y == currentHeight) {
                list.forEach(it -> it.setShape(FluidTankCasing.Shape.TOP));
            } else {
                list.forEach(it -> it.setShape(FluidTankCasing.Shape.MIDDLE));
            }
            list.forEach(it -> Waila.addWailaOverride(it.getBlock(), this));
        });
    }

    @Override
    public void onMultiblockUnformed(boolean partUnloaded) {
        fullReset();
        if (!partUnloaded) {
            reference = null;
            setHatchesDisplayVisibility(true);
            setCapacity(0);
            setFluid(0);
            setFluidType(null);
        }
    }

    @Override
    public void onPostBlockBreak(@NotNull BlockBreakContext context) {
        resetCasings();
    }

    @Override
    public boolean isPartOfMultiblock(@NotNull Block otherBlock) {
        Vector offset = otherBlock.getLocation().toVector().subtract(getBlock().getLocation().toVector());
        BoundingBox box = new BoundingBox(
                -maxWidth, 0, -maxWidth,
                maxWidth + 1, maxHeight + 1, maxWidth + 1
        );
        return box.contains(offset);
    }

    @Override
    public void tick() {
        if (reference == null) return;

        if (currentWidth == 0 || currentHeight == 0) return;

        // fetch a valid fluid type
        RebarFluid fluidType = getFluidType();
        if (fluidType == null) {
            for (FluidInputHatch input : fluidInputHatches) {
                RebarFluid fluidTypeInput = input.getFluidType();

                if (fluidTypeInput != null && this.isAllowedFluid(fluidTypeInput)) {
                    setFluidType(fluidTypeInput);
                }
            }
        }

        // if updated & valid do the real logic
        fluidType = getFluidType();
        if (fluidType == null) {
            return;
        }

        // mark hatches
        setHatchesAllowedFluids(fluidType);

        // pull in
        for (FluidInputHatch input : fluidInputHatches) {
            RebarFluid fluidTypeInput = input.getFluidType();

            if (fluidTypeInput == fluidType) {
                double amount = input.getFluidAmount();
                double availableSpace = getFluidSpaceRemaining();
                double toAdd = Math.min(availableSpace, amount);

                if (this.addFluid(toAdd)) {
                    input.removeFluid(toAdd);
                }
            }
        }

        // push out
        for (FluidOutputHatch output : fluidOutputHatches) {
            RebarFluid fluidTypeOutput = output.getFluidType();

            if (fluidType == fluidTypeOutput) {
                double amount = output.getFluidSpaceRemaining();
                double availableFluid = getFluidAmount();
                double toRemove = Math.min(amount, availableFluid);

                if (this.removeFluid(toRemove)) {
                    output.addFluid(toRemove);
                }
            }
        }
    }

    @Override
    public boolean isAllowedFluid(@NotNull RebarFluid fluid) {
        return fluid.hasProperty(FluidTemperature.class) && allowedTemperatures.contains(fluid.getProperty(FluidTemperature.class));
    }

    @Override
    public Vector3d fluidDisplayScale() {
        double blockWidth = (currentWidth * 2 + 1) - 0.1;
        return new Vector3d(blockWidth, currentHeight - 0.1, blockWidth);
    }

    @Override
    public @NotNull WailaDisplay getWaila(@NotNull Player player) {
        WailaDisplay display = WailaDisplay.of(this, player);
        if (isFormedAndFullyLoaded()) {
            display.add(ProgressBar.fluidContentsWithName(
                    getFluidType(),
                    getFluidCapacity(),
                    getFluidAmount()
            ));
        }
        return display;
    }

    private void resetCasings() {
        casings.values().forEach(it -> it.forEach(FluidTankCasing::reset));
    }

    private void setHatchesAllowedFluids(RebarFluid fluid) {
        fluidInputHatches.forEach(it -> {
            if (fluid == null) {
                it.setAllowedFluids(null);
            } else {
                it.setAllowedFluid(fluid);
            }
        });
        fluidOutputHatches.forEach(it -> it.setFluidType(fluid));
    }

    private void setHatchesDisplayVisibility(boolean visible) {
        fluidOutputHatches.stream()
                .map(FluidTankWithDisplayEntity::getFluidDisplay)
                .forEach(it -> it.setInvisible(!visible));

        fluidInputHatches.stream()
                .map(FluidTankWithDisplayEntity::getFluidDisplay)
                .forEach(it -> it.setInvisible(!visible));
    }

    private void fullReset() {
        resetCasings();
        casings.clear();
        setHatchesDisplayVisibility(false);
        fluidInputHatches.clear();
        fluidOutputHatches.clear();
        allowedTemperatures.clear();
    }
}
