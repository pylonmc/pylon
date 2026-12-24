package io.github.pylonmc.pylon.content.tools.electric;

import io.github.pylonmc.pylon.api.item.BatteryHoldingRebarItem;
import io.github.pylonmc.rebar.config.RebarConfig;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.datatypes.RebarSerializers;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.interfaces.InteractRebarItemHandler;
import io.github.pylonmc.rebar.item.interfaces.InventoryTickerRebarItem;
import io.github.pylonmc.rebar.util.RandomizedSound;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import io.papermc.paper.persistence.PersistentDataKey;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;

public class ElectricBooster extends BatteryHoldingRebarItem implements InventoryTickerRebarItem, InteractRebarItemHandler {

    @Getter(onMethod_ = @Override)
    private final long baseTickInterval = getSettingOrThrow("base-tick-interval", ConfigAdapter.LONG);

    @Getter
    private final double powerUsage = getSettingOrThrow("power-usage", ConfigAdapter.DOUBLE);

    @Getter
    private final RandomizedSound sound = getSettingOrThrow("sound", ConfigAdapter.RANDOMIZED_SOUND);

    private static final PersistentDataKey<Boolean> IS_ACTIVE_KEY = pylonKey(
            "active",
            RebarSerializers.BOOLEAN
    );

    public ElectricBooster(@NotNull ItemStack stack) {
        super(stack);
    }

    public boolean isActive() {
        return getStack().getPersistentDataContainer().getOrDefault(IS_ACTIVE_KEY, false);
    }

    public void setActive(boolean active) {
        getStack().editPersistentDataContainer(pdc -> pdc.set(IS_ACTIVE_KEY, active));
    }

    @Override
    public void onInteract(@NotNull PlayerInteractEvent event, @NotNull EventPriority priority) {
        if (!event.getAction().isRightClick() || event.useItemInHand() == Event.Result.DENY) return;
        setActive(!isActive());
    }

    @Override
    public void onTick(@NonNull Player player, int slot) {
        if (!player.isGliding() || !isActive()) return;

        double powerConsumed = powerUsage * getSecondsPerTick();
        if (powerConsumed > getCharge()) return;
        discharge(powerConsumed);

        player.launchProjectile(Firework.class, new Vector(), firework -> {
            FireworkMeta meta = firework.getFireworkMeta();
            meta.setPower(4);
            firework.setFireworkMeta(meta);
            firework.setAttachedTo(player);
            firework.setSilent(true);
        });

        sound.playFrom(player);
    }

    @Override
    public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
        List<RebarArgument> placeholders = new ArrayList<>(super.getPlaceholders());
        placeholders.add(RebarArgument.of("status", Component.translatable("pylon.gui.status." + (isActive() ? "on" : "off"))));
        placeholders.add(RebarArgument.of("usage", UnitFormat.WATTS.format(powerUsage).selectPrefixAndRescale().decimalPlaces(2)));
        placeholders.add(RebarArgument.of("interval", UnitFormat.formatDuration(Duration.ofMillis(RebarConfig.INVENTORY_TICKER_BASE_RATE * baseTickInterval * 50))));
        return placeholders;
    }
}
