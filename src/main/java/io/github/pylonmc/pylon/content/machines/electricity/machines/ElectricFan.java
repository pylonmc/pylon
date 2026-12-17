package io.github.pylonmc.pylon.content.machines.electricity.machines;

import com.destroystokyo.paper.ParticleBuilder;
import com.google.common.base.Preconditions;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.*;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.datatypes.RebarSerializers;
import io.github.pylonmc.rebar.electricity.nodes.ElectricNodeType;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.util.RebarUtils;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import io.github.pylonmc.rebar.waila.WailaDisplay;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.event.block.BlockPreDispenseEvent;
import io.papermc.paper.persistence.PersistentDataKey;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import lombok.Getter;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventPriority;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;

public class ElectricFan extends RebarBlock implements
        DirectionalRebarBlock,
        DispenserRebarBlockHandler,
        TickingRebarBlock,
        ConfirmationDialogGuiRebarBlock,
        SimpleElectricRebarBlock {

    @Getter
    private final double powerPerRange = getSettingOrThrow("power-per-range", ConfigAdapter.DOUBLE);

    @Getter
    private final int maxRange = getSettingOrThrow("max-range", ConfigAdapter.INTEGER);

    @Getter
    private final double strength = getSettingOrThrow("strength", ConfigAdapter.DOUBLE);

    private static final PersistentDataKey<Integer> RANGE_KEY = PersistentDataKey.of(
            pylonKey("range"),
            RebarSerializers.INTEGER
    );

    @Getter
    private int range;

    public static class Item extends RebarItem {

        @Getter
        private final double powerPerRange = getSettingOrThrow("power-per-range", ConfigAdapter.DOUBLE);

        @Getter
        private final int maxRange = getSettingOrThrow("max-range", ConfigAdapter.INTEGER);

        @SuppressWarnings("unused")
        public Item(@NotNull ItemStack stack) {
            super(stack);
        }

        @Override
        public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
            return List.of(
                    RebarArgument.of("power", UnitFormat.WATTS.format(powerPerRange).selectPrefixAndRescale().decimalPlaces(2)),
                    RebarArgument.of("max", UnitFormat.BLOCKS.format(maxRange))
            );
        }
    }

    @SuppressWarnings("unused")
    public ElectricFan(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        setFacing(context.getFacingVertical());
        setTickIntervalFromConfig();
        createSimpleElectricPort(ElectricNodeType.CONSUMER, getFacing().getOppositeFace());
        setRange(0);
    }

    @SuppressWarnings({"unused", "DataFlowIssue"})
    public ElectricFan(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
        range = pdc.get(RANGE_KEY);
    }

    @Override
    public void write(@NotNull PersistentDataContainer pdc) {
        pdc.set(RANGE_KEY, range);
    }

    @Override
    public void tick() {
        if (!isPowered() || range == 0) return;

        Block block = getBlock();
        BoundingBox box = block.getBoundingBox().expand(getFacing(), range);
        Collection<Entity> entities = block.getWorld().getNearbyEntities(box);

        Location centerLocation = block.getLocation().toCenterLocation();
        Vector3d center = centerLocation.toVector().toVector3d();
        Vector3d centerline = getFacing().getDirection().toVector3d();
        Vector3d maxVel = centerline.mul(range, new Vector3d()).mul(strength);
        for (Entity entity : entities) {
            if (entity instanceof Player player && player.isFlying()) continue;
            Vector3d entityLoc = entity.getLocation().toVector().toVector3d();
            double locationOnLine = RebarUtils.findClosestPointToOtherPointOnLine(entityLoc, center, centerline);
            if (locationOnLine < 0 || locationOnLine > range) continue;
            entity.setVelocity(entity.getVelocity().add(Vector.fromJOML(maxVel).multiply(1 - (locationOnLine / range))));
        }

        if (ThreadLocalRandom.current().nextBoolean()) {
            Vector direction = getFacing().getDirection();
            Location start = centerLocation.clone().add(direction.clone().multiply(0.6));
            new ParticleBuilder(Particle.POOF)
                    .location(start)
                    .offset(direction.getX(), direction.getY(), direction.getZ())
                    .speed(0.2 * range)
                    .count(0)
                    .receivers(32, true)
                    .spawn();
        }
    }

    @Override
    public @NotNull DialogBase createDialogBase() {
        return DialogBase.builder(getNameTranslationKey())
                .inputs(List.of(
                        DialogInput.numberRange("range", Component.translatable("pylon.gui.electric-fan.hint"), 0, maxRange)
                                .initial((float) range)
                                .step(1f)
                                .build()
                ))
                .build();
    }

    @Override
    public void onYesAction(@NotNull DialogResponseView response, @NotNull Audience audience) {
        //noinspection DataFlowIssue
        setRange(response.getFloat("range").intValue());
    }

    public void setRange(int range) {
        Preconditions.checkArgument(range >= 0, "range must be >= 0");
        this.range = range;
        setRequiredPower(range * powerPerRange);
    }

    @Override
    public void onPreDispense(@NotNull BlockPreDispenseEvent event, @NotNull EventPriority priority) {
        event.setCancelled(true);
    }

    @Override
    public @Nullable WailaDisplay getWaila(@NotNull Player player) {
        WailaDisplay display = WailaDisplay.of(this, player);
        if (!isPowered()) {
            display.add(Component.translatable(
                    "pylon.message.no_power",
                    RebarArgument.of("power", UnitFormat.WATTS.format(getRequiredPower()).decimalPlaces(2).selectPrefixAndRescale())
            ));
        }
        return display;
    }
}