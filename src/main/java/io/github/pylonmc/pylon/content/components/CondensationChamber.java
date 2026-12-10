package io.github.pylonmc.pylon.content.components;

import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.EntityHolderRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.TickingRebarBlock;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.entity.display.ItemDisplayBuilder;
import io.github.pylonmc.rebar.entity.display.transform.TransformBuilder;
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;

import java.util.Random;

public class CondensationChamber extends RebarBlock implements EntityHolderRebarBlock, TickingRebarBlock {

    private static final Random RANDOM = new Random();

    private final double minUpAnimationSpeed = getSettingOrThrow("min-up-animation-speed", ConfigAdapter.DOUBLE);
    private final double maxUpAnimationSpeed = getSettingOrThrow("max-up-animation-speed", ConfigAdapter.DOUBLE);
    private final double minDownAnimationSpeed = getSettingOrThrow("min-down-animation-speed", ConfigAdapter.DOUBLE);
    private final double maxDownAnimationSpeed = getSettingOrThrow("max-down-animation-speed", ConfigAdapter.DOUBLE);
    private final double minUpAnimationHeight = getSettingOrThrow("min-up-animation-height", ConfigAdapter.DOUBLE);
    private final double maxUpAnimationHeight = getSettingOrThrow("max-up-animation-height", ConfigAdapter.DOUBLE);
    private final double minDownAnimationHeight = getSettingOrThrow("min-down-animation-height", ConfigAdapter.DOUBLE);
    private final double maxDownAnimationHeight = getSettingOrThrow("max-down-animation-height", ConfigAdapter.DOUBLE);

    @Getter
    private double height = RANDOM.nextDouble(minDownAnimationHeight, maxDownAnimationHeight);

    @Getter @Setter
    private boolean playAnimation;
    @Getter
    private boolean isGoingDown = false;
    private double currentSpeed = RANDOM.nextDouble(minUpAnimationSpeed, maxUpAnimationSpeed);
    private double nextAnimationEndHeight = RANDOM.nextDouble(minUpAnimationHeight, maxUpAnimationHeight);

    public CondensationChamber(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        addEntity("display", new ItemDisplayBuilder()
                .itemStack(ItemStackBuilder.gui(Material.LIGHT_BLUE_TERRACOTTA, getKey() + ":display"))
                .transformation(getTransform())
                .build(block.getLocation().toCenterLocation())
        );
    }

    public CondensationChamber(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    private void setHeight(double height) {
        this.height = height;
        ItemDisplay display = getHeldEntityOrThrow(ItemDisplay.class, "display");
        display.setInterpolationDelay(0);
        display.setInterpolationDuration(getTickInterval());
        display.setTransformationMatrix(getTransform().buildForItemDisplay());
    }

    private TransformBuilder getTransform() {
        return new TransformBuilder()
                .translate(0, 0.3 * height, 0)
                .scale(0.75, 0.6 * height, 0.75);
    }

    @Override
    public void tick() {
        if (!playAnimation) {
            return;
        }

        if (isGoingDown) {
            setHeight(Math.max(nextAnimationEndHeight, height - currentSpeed / getTicksPerSecond()));
            if (height <= nextAnimationEndHeight) {
                isGoingDown = false;
                currentSpeed = RANDOM.nextDouble(minUpAnimationSpeed, maxUpAnimationSpeed);
                nextAnimationEndHeight = RANDOM.nextDouble(minUpAnimationHeight, maxUpAnimationHeight);
            }
        } else {
            setHeight(Math.min(nextAnimationEndHeight, height + currentSpeed / getTicksPerSecond()));
            if (height >= nextAnimationEndHeight) {
                isGoingDown = true;
                currentSpeed = RANDOM.nextDouble(minDownAnimationSpeed, maxDownAnimationSpeed);
                nextAnimationEndHeight = RANDOM.nextDouble(minDownAnimationHeight, maxDownAnimationHeight);
            }
        }
    }
}
