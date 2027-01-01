package io.github.pylonmc.pylon.content.tools;

import io.github.pylonmc.pylon.PylonFluids;
import io.github.pylonmc.pylon.PylonKeys;
import io.github.pylonmc.pylon.content.machines.diesel.DieselRefuelable;
import io.github.pylonmc.pylon.util.DisplayProjectile;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.datatypes.RebarSerializers;
import io.github.pylonmc.rebar.entity.EntityStorage;
import io.github.pylonmc.rebar.event.api.annotation.MultiHandler;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.item.interfaces.InteractRebarItemHandler;
import io.github.pylonmc.rebar.util.ProgressBar;
import io.github.pylonmc.rebar.util.RandomizedSound;
import io.github.pylonmc.rebar.util.RebarUtils;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Damageable;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.util.List;


public class DieselFlamecaster extends RebarItem implements InteractRebarItemHandler, DieselRefuelable {

    public final double capacity = getSettingOrThrow("capacity", ConfigAdapter.DOUBLE);

    public final double recoilVelocity = getSettingOrThrow("recoil-velocity", ConfigAdapter.DOUBLE);
    public final double dieselPerShot = getSettingOrThrow("diesel-per-shot", ConfigAdapter.DOUBLE);

    public final int cooldownTicks = getSettingOrThrow("cooldown-ticks", ConfigAdapter.INTEGER);

    public final float projectileSpeedBlocksPerSecond = getSettingOrThrow("projectile.speed-blocks-per-second", ConfigAdapter.FLOAT);
    public final double projectileDamage = getSettingOrThrow("projectile.damage", ConfigAdapter.DOUBLE);
    public final int projectileAmount = getSettingOrThrow("projectile.amount", ConfigAdapter.INTEGER);
    public final double projectileSpray = getSettingOrThrow("projectile.spray", ConfigAdapter.DOUBLE);
    public final float projectileSize = getSettingOrThrow("projectile.size", ConfigAdapter.FLOAT);
    public final int projectileFireTicks = getSettingOrThrow("projectile.fire-ticks", ConfigAdapter.INTEGER);

    public final int projectileTickInterval = getSettingOrThrow("projectile.tick-interval", ConfigAdapter.INTEGER);
    public final int projectileLifetimeTicks = getSettingOrThrow("projectile.lifetime-ticks", ConfigAdapter.INTEGER);

    public final RandomizedSound sound = getSettingOrThrow("sound", ConfigAdapter.RANDOMIZED_SOUND);
    public final RandomizedSound emptySound = getSettingOrThrow("empty-sound", ConfigAdapter.RANDOMIZED_SOUND);
    public final RandomizedSound hitSound = getSettingOrThrow("hit-sound", ConfigAdapter.RANDOMIZED_SOUND);
    public final RandomizedSound playerHitSound = getSettingOrThrow("player-hit-sound", ConfigAdapter.RANDOMIZED_SOUND);

    @SuppressWarnings("unused")
    public DieselFlamecaster(@NotNull ItemStack stack) {
        super(stack);
    }

    @Override
    public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
        return List.of(
                RebarArgument.of("damage", UnitFormat.HEARTS.format(projectileDamage)),
                RebarArgument.of("cooldown", UnitFormat.SECONDS.format(cooldownTicks / 20.0)),
                RebarArgument.of("range", UnitFormat.BLOCKS.format(Math.round(projectileSpeedBlocksPerSecond * projectileLifetimeTicks / 20.0))),
                RebarArgument.of("speed", UnitFormat.BLOCKS_PER_SECOND.format(projectileSpeedBlocksPerSecond)),
                RebarArgument.of("diesel-per-shot", UnitFormat.MILLIBUCKETS.format(dieselPerShot)),
                RebarArgument.of("diesel", ProgressBar.fluidContents(
                        PylonFluids.DIESEL,
                        capacity,
                        getDiesel()
                ))
        );
    }

    @Override @MultiHandler(priorities = { EventPriority.NORMAL, EventPriority.MONITOR })
    public void onInteract(@NotNull PlayerInteractEvent event, @NotNull EventPriority priority) {
        Player player = event.getPlayer();
        Location source = player.getEyeLocation();
        if (!event.getAction().isRightClick() || event.useItemInHand() == Event.Result.DENY) {
            return;
        }

        if (priority == EventPriority.NORMAL) {
            event.setUseInteractedBlock(Event.Result.DENY);
            return;
        }

        if (getDiesel() < dieselPerShot) {
            player.sendMessage(Component.translatable("pylon.message.diesel-flamecaster.empty"));
            emptySound.play(source);
            return;
        }

        player.setCooldown(getStack(), cooldownTicks);
        setDiesel(getDiesel() - dieselPerShot);


        Vector direction = player.getEyeLocation().getDirection();
        for (int i = 0; i < projectileAmount; i++) {
            Vector shotDirection = direction.clone();
            double yaw = (Math.random() - 0.5) * projectileSpray;
            double pitch = (Math.random() - 0.5) * projectileSpray;

            shotDirection.rotateAroundY(yaw);
            shotDirection.rotateAroundX(pitch);

            var diff = (Math.random() / 2.0) * projectileSpeedBlocksPerSecond;
            shotDirection.multiply(diff);

            var proj = new DisplayProjectile(
                    player,
                    PylonKeys.DIESEL_FLAME_PROJECTILE,
                    Material.ORANGE_CONCRETE,
                    source,
                    shotDirection,
                    projectileSize,
                    projectileSize,
                    projectileSpeedBlocksPerSecond,
                    projectileDamage,
                    projectileTickInterval,
                    projectileLifetimeTicks,
                    Particle.CRIT,
                    hitSound.create(),
                    playerHitSound.create()
            ) {
                @Override
                public void onDamage(Damageable hitEntity) {
                    // maybe also slowness? to simulate napalm? not like this makes any sense as diesel doesn't even burn like this
                    hitEntity.setFireTicks(projectileFireTicks);
                }
            };

            proj.getEntity().setFireTicks(Integer.MAX_VALUE);
            EntityStorage.add(proj);
        }

        sound.play(source);
        player.setVelocity(player.getVelocity().subtract(direction.clone().multiply(recoilVelocity)));
    }

    public double getDiesel() {
        return getStack().getPersistentDataContainer().getOrDefault(PylonFluids.DIESEL.getKey(), RebarSerializers.DOUBLE, 0.0);
    }
    @Override
    public void setDiesel(double amount) {
        getStack().editPersistentDataContainer(pdc -> {
            pdc.set(PylonFluids.DIESEL.getKey(), RebarSerializers.DOUBLE, amount);
        });
    }

    @Override
    public double getDieselCapacity() {
        return capacity;
    }
}
