package io.github.pylonmc.pylon.content.machines.fluid;

import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.content.fluid.FluidPipe;
import io.github.pylonmc.rebar.fluid.RebarFluid;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

public class RestrictedFluidsPipe extends FluidPipe {

    @Getter
    private final List<RebarFluid> allowedFluids = getSettingOrThrow("allowed-fluids", ConfigAdapter.LIST.from(ConfigAdapter.REBAR_FLUID));

    public RestrictedFluidsPipe(@NotNull ItemStack stack) {
        super(stack);
    }

    @Override
    public boolean canPass(@NotNull RebarFluid fluid) {
        return allowedFluids.contains(fluid);
    }

    @Override
    public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
        List<RebarArgument> placeholders = new ArrayList<>(super.getPlaceholders());
        placeholders.add(RebarArgument.of("fluids", Component.join(JoinConfiguration.commas(true), allowedFluids.stream().map(RebarFluid::getName).toList())));
        return placeholders;
    }
}
