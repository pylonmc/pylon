package io.github.pylonmc.pylon.api;

import io.github.pylonmc.rebar.fluid.RebarFluidProperty;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.potion.PotionEffect;
import org.jetbrains.annotations.NotNull;

public record EffectProperty(PotionEffect effect) implements RebarFluidProperty {

    private static final double AREA_EFFECT_LIMIT = 20;

    public void spawnAreaEffectClouds(@NotNull Location center, double fluidAmount) {
        double radius = AREA_EFFECT_LIMIT * (1 - Math.exp(-0.06 * (fluidAmount / 1000)));
        spawnCloud(center, radius);
        for (int d = 1; d < radius; d++) {
            double newRadius = Math.sqrt(radius * radius - d * d);
            spawnCloud(center.clone().add(0, d, 0), newRadius);
            spawnCloud(center.clone().add(0, -d, 0), newRadius);
        }
    }

    private void spawnCloud(Location location, double radius) {
        location.getWorld().spawn(location, AreaEffectCloud.class, cloud -> {
            cloud.addCustomEffect(effect, true);
            cloud.setRadius((float) radius);
            cloud.setRadiusPerTick(-1f / (2 * 20));
            cloud.setWaitTime(5);
        });
    }

    @Override
    public @NotNull Component getDisplayText() {
        return Component.translatable(
                "pylon.fluid.property.effect",
                RebarArgument.of("effect", Component.translatable(effect.getType().translationKey())),
                RebarArgument.of("maybe-strength", effect.getAmplifier() == 0 ? Component.empty() : Component.text(" " + UnitFormat.romanNumerals(effect.getAmplifier() + 1)))
        );
    }
}
