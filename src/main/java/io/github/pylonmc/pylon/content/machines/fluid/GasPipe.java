package io.github.pylonmc.pylon.content.machines.fluid;

import io.github.pylonmc.pylon.api.GasProperty;
import io.github.pylonmc.rebar.content.fluid.FluidPipe;
import io.github.pylonmc.rebar.fluid.RebarFluid;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

public class GasPipe extends FluidPipe {

    public GasPipe(@NotNull ItemStack stack) {
        super(stack);
    }

    @Override
    public boolean canPass(@NotNull RebarFluid fluid) {
        return fluid.hasProperty(GasProperty.class);
    }
}
