package io.github.pylonmc.pylon.content.machines.electricity.generation;

import io.github.pylonmc.rebar.block.BlockTypeWrapper;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.DirectionalRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.RebarMultiblock;
import io.github.pylonmc.rebar.block.interfaces.SimpleElectricRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.TickingRebarBlock;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.electricity.nodes.ElectricNodeType;
import io.github.pylonmc.rebar.electricity.nodes.ElectricPortSpec;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.registry.RebarRegistry;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import io.github.pylonmc.rebar.util.position.ChunkPosition;
import io.github.pylonmc.rebar.waila.WailaDisplay;
import java.util.List;
import java.util.Set;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;

public class SolarPanel extends RebarBlock implements
        DirectionalRebarBlock,
        TickingRebarBlock,
        SimpleElectricRebarBlock,
        RebarMultiblock {

    @Getter
    private final double powerProduction = getSettingOrThrow("power-production", ConfigAdapter.DOUBLE);

    @Getter
    private final double powerMultiplierWhenRaining = getSettingOrThrow("power-multiplier-when-raining", ConfigAdapter.DOUBLE);

    @Getter
    private final boolean worksAtNight = getSettingOrThrow("works-at-night", ConfigAdapter.BOOLEAN);

    public static class Item extends RebarItem {

        @Getter
        private final double powerProduction = getSettingOrThrow("power-production", ConfigAdapter.DOUBLE);

        @SuppressWarnings("unused")
        public Item(@NotNull ItemStack stack) {
            super(stack);
        }

        @Override
        public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
            return List.of(RebarArgument.of("power", UnitFormat.WATTS.format(powerProduction).selectPrefixAndRescale().decimalPlaces(2)));
        }
    }

    @SuppressWarnings("unused")
    public SolarPanel(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        setFacing(context.getFacing());
        setTickInterval(getSettingOrThrow("tick-interval", ConfigAdapter.INTEGER));
        addElectricPort(new ElectricPortSpec(createSimpleElectricNode(ElectricNodeType.PRODUCER), getFacing()).offset(new Vector(0, -0.3125, 0)));
    }

    @SuppressWarnings("unused")
    public SolarPanel(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    public void tick() {
        World world = getBlock().getWorld();
        if (isFormedAndFullyLoaded() && (world.isDayTime() || worksAtNight)) {
            setPowerProduced(powerProduction * (world.isClearWeather() ? 1 : powerMultiplierWhenRaining));
        } else {
            setPowerProduced(0);
        }
    }

    private static final Tag<BlockTypeWrapper> SOLAR_PANEL_TRANSPARENT = RebarRegistry.BLOCK_TAGS.getOrThrow(pylonKey("solar_panel_transparent"));

    public static boolean canSeeSky(@NotNull Block block) {
        World world = block.getWorld();
        for (int y = block.getY() + 1; y < world.getMaxHeight(); y++) {
            if (!SOLAR_PANEL_TRANSPARENT.isTagged(BlockTypeWrapper.of(world.getBlockAt(block.getX(), y, block.getZ())))) return false;
        }
        return true;
    }

    @Override
    public boolean checkFormed() {
        return canSeeSky(getBlock());
    }

    @Override
    public boolean isPartOfMultiblock(@NotNull Block otherBlock) {
        Block block = getBlock();
        return otherBlock.getX() == block.getX() && otherBlock.getY() >= block.getY() && otherBlock.getZ() == block.getZ();
    }

    @Override
    public @NotNull Set<@NotNull ChunkPosition> getChunksOccupied() {
        return Set.of(new ChunkPosition(getBlock()));
    }

    @Override
    public @Nullable WailaDisplay getWaila(@NotNull Player player) {
        return WailaDisplay.of(this, player)
                .add(Component.translatable("pylon.message.producing-power", RebarArgument.of("power", UnitFormat.WATTS.format(getPowerProduced()).decimalPlaces(2))));
    }
}