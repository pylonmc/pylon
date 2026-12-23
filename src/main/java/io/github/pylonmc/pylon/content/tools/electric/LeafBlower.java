package io.github.pylonmc.pylon.content.tools.electric;

import com.destroystokyo.paper.ParticleBuilder;
import io.github.pylonmc.pylon.Pylon;
import io.github.pylonmc.pylon.PylonKeys;
import io.github.pylonmc.pylon.api.item.BatteryHoldingRebarItem;
import io.github.pylonmc.rebar.block.BlockChoice;
import io.github.pylonmc.rebar.config.ConfigSection;
import io.github.pylonmc.rebar.config.RebarConfig;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.datatypes.RebarSerializers;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.interfaces.InteractRebarItemHandler;
import io.github.pylonmc.rebar.item.interfaces.InventoryTickerRebarItem;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import io.papermc.paper.persistence.PersistentDataKey;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;

public final class LeafBlower extends BatteryHoldingRebarItem implements InventoryTickerRebarItem, InteractRebarItemHandler {

    private static List<Vector3d> generateFibonacciSphere(int n) {
        List<Vector3d> points = new ArrayList<>();

        double goldenAngle = Math.PI * (3.0 - Math.sqrt(5.0));

        for (int i = 0; i < n; i++) {
            double y = 1.0 - (2.0 * i) / (n - 1);
            double radius = Math.sqrt(1.0 - y * y);
            double theta = goldenAngle * i;

            double x = Math.cos(theta) * radius;
            double z = Math.sin(theta) * radius;

            points.add(new Vector3d(x, y, z));
        }

        return points;
    }

    private static List<Vector3d> generateFibonacciCone(double halfAngle, int sphereN) {
        List<Vector3d> results = new ArrayList<>();
        List<Vector3d> sphere = generateFibonacciSphere(sphereN);
        Vector3dc xAxis = new Vector3d(1, 0, 0);
        Quaterniond alongX = new Quaterniond().rotateTo(sphere.getFirst(), xAxis);
        for (Vector3d vec : sphere) {
            vec.rotate(alongX);
            if (vec.angle(xAxis) < halfAngle) {
                results.add(vec);
            }
        }
        return results;
    }

    // QUESTIONABLE CHATGPT MATH VERSUS HAND-CODED MONTE CARLO PYTHON SCRIPT: WHO WILL WIN????
    private static int fibonacciPointsToIntersectEveryBlockInSphere(double radius) {
        return (int) Math.ceil(16 * Math.PI * radius * radius / 3);
    }

    private static final List<Vector3d> LEAF_BLOWING_VECTORS;

    static {
        ConfigSection settings = ConfigSection.fromSettings(PylonKeys.LEAF_BLOWER);
        LEAF_BLOWING_VECTORS = generateFibonacciCone(
                Math.toRadians(settings.getOrThrow("half-angle", ConfigAdapter.DOUBLE)),
                fibonacciPointsToIntersectEveryBlockInSphere(settings.getOrThrow("range", ConfigAdapter.DOUBLE))
        );
    }

    private static final PersistentDataKey<Boolean> ACTIVE_KEY = pylonKey(
            "active",
            RebarSerializers.BOOLEAN
    );

    @Getter(onMethod_ = @Override)
    private final long baseTickInterval = getSettingOrThrow("base-tick-interval", ConfigAdapter.LONG);

    @Getter
    private final double powerUsage = getSettingOrThrow("power-usage", ConfigAdapter.DOUBLE);

    @Getter
    private final BlockChoice breakableBlocks = getSettingOrThrow("breakable-blocks", ConfigAdapter.BLOCK_CHOICE);

    @Getter
    private final double range = getSettingOrThrow("range", ConfigAdapter.DOUBLE);

    public LeafBlower(@NotNull ItemStack stack) {
        super(stack);
    }

    public boolean isActive() {
        return getStack().getPersistentDataContainer().getOrDefault(ACTIVE_KEY, false);
    }

    public void setActive(boolean active) {
        getStack().editPersistentDataContainer(pdc -> pdc.set(ACTIVE_KEY, active));
    }

    @Override
    public void onTick(@NotNull Player player, int slot) {
        if (!isActive() || !tryDischarge(powerUsage * getSecondsPerTick()) || slot != player.getInventory().getHeldItemSlot()) return;

        Location eyeLocation = player.getEyeLocation();
        Quaterniond rotation = new Quaterniond().rotationTo(LEAF_BLOWING_VECTORS.getFirst(), eyeLocation.getDirection().toVector3d());
        for (Vector3d vec : LEAF_BLOWING_VECTORS) {
            Vector toEndVec = Vector.fromJOML(vec.rotate(rotation, new Vector3d()));
            RayTraceResult result = player.getWorld().rayTraceBlocks(
                    eyeLocation,
                    toEndVec,
                    range,
                    FluidCollisionMode.ALWAYS,
                    false
            );
            Block hit = result == null ? null : result.getHitBlock();
            if (breakableBlocks.matches(hit)) {
                BlockData data = hit.getBlockData();
                if (player.breakBlock(hit)) {
                    new ParticleBuilder(Particle.BLOCK)
                            .location(hit.getLocation().toCenterLocation())
                            .count(20)
                            .speed(0)
                            .data(data)
                            .receivers(32, true)
                            .spawn();
                }
            }

            if (ThreadLocalRandom.current().nextFloat() < 0.01) {
                Vector particleVec = toEndVec.clone();
                particleVec.setY(particleVec.getY() + 0.8);
                particleVec.normalize();
                Location start = eyeLocation.clone().subtract(0, 0.8, 0).add(particleVec.clone());
                Bukkit.getScheduler().runTaskLater(Pylon.getInstance(), () -> {
                    new ParticleBuilder(Particle.CAMPFIRE_COSY_SMOKE)
                            .location(start)
                            .offset(particleVec.getX(), particleVec.getY(), particleVec.getZ())
                            .count(0)
                            .speed(0.5)
                            .receivers(32, true)
                            .spawn();
                }, ThreadLocalRandom.current().nextLong(getBaseTickInterval() * RebarConfig.INVENTORY_TICKER_BASE_RATE));
            }
        }
    }

    @Override
    public void onInteract(@NotNull PlayerInteractEvent event, @NotNull EventPriority priority) {
        if (!event.getAction().isRightClick() || event.useItemInHand() == Event.Result.DENY) return;
        setActive(!isActive());
        event.setCancelled(true);
        event.getPlayer().swingHand(event.getHand());
    }

    @Override
    public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
        List<RebarArgument> placeholders = new ArrayList<>(super.getPlaceholders());
        placeholders.add(RebarArgument.of("status", Component.translatable("pylon.gui.status." + (isActive() ? "on" : "off"))));
        placeholders.add(RebarArgument.of("usage", UnitFormat.WATTS.format(powerUsage).selectPrefixAndRescale().decimalPlaces(2)));
        return placeholders;
    }
}
