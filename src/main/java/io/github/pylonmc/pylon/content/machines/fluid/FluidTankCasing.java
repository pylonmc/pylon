package io.github.pylonmc.pylon.content.machines.fluid;

import io.github.pylonmc.pylon.util.PylonUtils;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.interfaces.EntityHolderRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.InteractRebarBlockHandler;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.entity.display.ItemDisplayBuilder;
import io.github.pylonmc.rebar.entity.packet.BlockTextureEntity;
import io.github.pylonmc.rebar.event.api.annotation.MultiHandler;
import io.github.pylonmc.rebar.fluid.properties.FluidTemperature;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.block.Block;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.stream.Collectors;

public class FluidTankCasing extends RebarBlock implements InteractRebarBlockHandler, EntityHolderRebarBlock {

    public final double capacity = getSettingOrThrow("capacity", ConfigAdapter.DOUBLE);
    public final List<FluidTemperature> allowedTemperatures = getSettingOrThrow(
            "allowed-temperatures",
            ConfigAdapter.LIST.from(ConfigAdapter.FLUID_TEMPERATURE)
    );
    public Shape shape = Shape.SINGLE;
    public FluidTank tank;

    public static class Item extends RebarItem {

        public final double capacity = getSettingOrThrow("capacity", ConfigAdapter.DOUBLE);
        public final List<FluidTemperature> allowedTemperatures = getSettingOrThrow(
                "allowed-temperatures",
                ConfigAdapter.LIST.from(ConfigAdapter.FLUID_TEMPERATURE)
        );

        public Item(@NotNull ItemStack stack) {
            super(stack);
        }

        @Override
        public @NotNull List<RebarArgument> getPlaceholders() {
            return List.of(
                    RebarArgument.of("capacity", UnitFormat.MILLIBUCKETS.format(capacity)),
                    RebarArgument.of("temperatures", Component.join(
                            JoinConfiguration.separator(Component.text(", ")),
                            allowedTemperatures.stream()
                                    .map(FluidTemperature::getValueText)
                                    .collect(Collectors.toList())
                    ))
            );
        }
    }

    public FluidTankCasing(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        addEntity("casing", new ItemDisplayBuilder()
                .itemStack(getDisplayItemStack())
                .transformation(builder -> builder.scale(1 + BlockTextureEntity.BLOCK_OVERLAP_INCREASE))
                .build(block.getLocation().toCenterLocation()));
    }

    public FluidTankCasing(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    private ItemStack getDisplayItemStack() {
        return ItemStackBuilder.of(getDefaultItem().createNewItemStack())
                .addCustomModelDataString("shape=" + shape.name().toLowerCase())
                .getStack();
    }

    @Override
    public void postInitialise() {
        setDisableBlockTextureEntity(true);
    }

    @Override @MultiHandler(priorities = { EventPriority.NORMAL, EventPriority.MONITOR })
    public void onInteractedWith(@NotNull PlayerInteractEvent event, @NotNull EventPriority priority) {
        if (event.useInteractedBlock() != Event.Result.DENY && tank != null) {
            PylonUtils.handleFluidTankRightClick(tank, event, priority);
        }
    }

    public void setShape(@NotNull Shape shape) {
        if (this.shape != shape) {
            this.shape = shape;
            getHeldEntityOrThrow(ItemDisplay.class, "casing").setItemStack(getDisplayItemStack());
        }
    }

    public void reset() {
        // Reset is called when the tank is broken, so we don't want to reset the shape if the block is gone
        // because it relies on the casing entity to still exist.
        if (!getBlock().getType().isAir()) {
            setShape(Shape.SINGLE);
        }
    }

    public enum Shape {
        SINGLE,
        BOTTOM,
        MIDDLE,
        TOP
    }
}
