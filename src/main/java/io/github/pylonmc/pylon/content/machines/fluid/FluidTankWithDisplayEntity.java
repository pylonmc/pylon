package io.github.pylonmc.pylon.content.machines.fluid;

import io.github.pylonmc.rebar.block.interfaces.FluidTankRebarBlock;
import io.github.pylonmc.rebar.config.RebarConfig;
import io.github.pylonmc.rebar.entity.display.ItemDisplayBuilder;
import io.github.pylonmc.rebar.entity.display.transform.TransformBuilder;
import io.github.pylonmc.rebar.fluid.RebarFluid;
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder;
import io.github.pylonmc.rebar.util.RebarUtils;
import java.util.Collections;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;
import org.jspecify.annotations.NonNull;


/**
 * Represents a fluid tank block which displays its contents as an item display.
 *
 * Examples: fluid tanks, crucible, mixing pot.
 *
 * `createFluidDisplay` must be called in your constructor.
 */
public interface FluidTankWithDisplayEntity extends FluidTankRebarBlock {

    default void createFluidDisplay(@NonNull Vector3d offset) {
        addEntity("fluid", new ItemDisplayBuilder()
                .transformation(new TransformBuilder().scale(0, 0, 0))
                .build(getBlock().getLocation().toCenterLocation().add(offset.x, offset.y, offset.z))
        );
    }

    default void createFluidDisplay() {
        createFluidDisplay(new Vector3d(0.0, -0.5, 0.0));
    }

    default @NotNull ItemDisplay getFluidDisplay() {
        return getHeldEntityOrThrow(ItemDisplay.class, "fluid");
    }

    @Override
    default void setFluidType(@Nullable RebarFluid fluid) {
        FluidTankRebarBlock.super.setFluidType(fluid);
        updateFluidItemStack();
    }

    @Override
    default boolean setFluid(double amount) {
        double oldAmount = getFluidAmount();
        boolean wasFluidSet = FluidTankRebarBlock.super.setFluid(amount);
        if (!wasFluidSet || Math.abs(oldAmount - amount) < RebarUtils.FLUID_EPSILON) {
            return false;
        }

        updateFluidDisplay(true);

        return true;
    }

    @Override
    default void setCapacity(double capacity) {
        FluidTankRebarBlock.super.setCapacity(capacity);
        if (getFluidCapacity() != 0 && getFluidAmount() > getFluidCapacity()) {
            setFluid(getFluidCapacity());
            updateFluidDisplay(false);
        } else {
            updateFluidDisplay(true);
        }
    }

    default void updateFluidItemStack() {
        if (getFluidType() == null) {
            getFluidDisplay().setItemStack(null);
        } else {
            float proportion = (float) (getFluidAmount() / getFluidCapacity());
            long height = Math.round(fluidDisplayScale().y * proportion);
            getFluidDisplay().setItemStack(ItemStackBuilder.of(getFluidType().getItem())
                    .addCustomModelDataString("fluid_height=" + height)
                    .clearLore()
                    .getStack());
        }
    }

    default void updateFluidDisplay(boolean interpolate) {
        updateFluidItemStack();
        if (getFluidCapacity() < 1.0e-6 || getFluidAmount() < 1.0e-6) {
            Vector3d scale = fluidDisplayScale();
            getFluidDisplay().setTransformationMatrix(new TransformBuilder()
                    .scale(scale.x, 0, scale.z)
                    .buildForItemDisplay()
            );
            return;
        }

        ItemDisplay fluidDisplay = getFluidDisplay();
        Vector3d translation = fluidDisplayTranslation();
        Vector3d scale = fluidDisplayScale();

        float proportion = (float) (getFluidAmount() / getFluidCapacity());

        fluidDisplay.setInterpolationDelay(0);
        fluidDisplay.setInterpolationDuration(interpolate ? RebarConfig.FLUID_TICK_INTERVAL : 0);
        fluidDisplay.setTransformationMatrix(new TransformBuilder()
                .translate(translation.x, translation.y + scale.y * proportion / 2, translation.z)
                .scale(scale.x, scale.y * proportion, scale.z)
                .buildForItemDisplay()
        );
    }

    default Vector3d fluidDisplayTranslation() {
        return new Vector3d(0, 0.05, 0);
    }

    default Vector3d fluidDisplayScale() {
        return new Vector3d(0.9, 0.9, 0.9);
    }
}
