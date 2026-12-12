package io.github.pylonmc.pylon.api;

import io.github.pylonmc.rebar.fluid.RebarFluidProperty;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;


public record CoolantProperty(double multiplier) implements RebarFluidProperty {

    @Override
    public @NotNull Component getDisplayText() {
        return Component.translatable("pylon.fluid.property.coolant").arguments(
                RebarArgument.of("multiplier", Math.round(multiplier * 100) / 100.0)
        );
    }
}
