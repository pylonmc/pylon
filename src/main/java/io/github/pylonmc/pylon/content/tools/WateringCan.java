package io.github.pylonmc.pylon.content.tools;

import com.destroystokyo.paper.ParticleBuilder;
import io.github.pylonmc.rebar.event.api.annotation.MultiHandler;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.item.interfaces.BlockInteractRebarItemHandler;
import io.github.pylonmc.rebar.item.interfaces.BucketRebarItemHandler;
import io.github.pylonmc.rebar.item.interfaces.DispenseRebarItemHandler;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Random;


public class WateringCan extends RebarItem implements
        BlockInteractRebarItemHandler,
        BucketRebarItemHandler,
        DispenseRebarItemHandler {

    public final WateringSettings settings = WateringSettings.fromConfig(getSettings());

    private static final Random random = new Random();

    public WateringCan(@NotNull ItemStack stack) {
        super(stack);
    }

    @Override
    public @NotNull List<RebarArgument> getPlaceholders() {
        return List.of(RebarArgument.of("range", UnitFormat.BLOCKS.format(settings.horizontalRange())));
    }

    @Override @MultiHandler(priorities = { EventPriority.NORMAL, EventPriority.MONITOR })
    public void onInteractWithBlock(@NotNull PlayerInteractEvent event, @NotNull EventPriority priority) {
        if (!event.getAction().isRightClick() || event.useItemInHand() == Event.Result.DENY) {
            return;
        }

        if (priority == EventPriority.NORMAL) {
            event.setUseInteractedBlock(Event.Result.DENY);
            return;
        }

        water(event.getClickedBlock().getRelative(BlockFace.UP), settings);
    }

    @Override @MultiHandler(priorities = EventPriority.LOWEST)
    public void onBucketFill(@NotNull PlayerBucketFillEvent event, @NotNull EventPriority priority) {
        event.setCancelled(true);
    }

    // TODO this will likely need to be profiled and optimised, will not perform well with a lot of sprinklers I think
    public static void water(@NotNull Block center, @NotNull WateringSettings settings) {
        boolean wasAnyTickAttempted = false;
        int horizontalRange = settings.horizontalRange();
        for (int x = -horizontalRange; x <= horizontalRange; x++) {
            for (int z = -horizontalRange; z <= horizontalRange; z++) {
                double rngValue = random.nextDouble();
                if (!settings.isValidTickForAny(rngValue)) continue;

                Block block = center.getRelative(x, 0, z);

                // Search down (for a maximum of RANGE blocks) to find the first solid block
                int remainingYSteps = settings.verticalRange();
                BlockData blockData = block.getBlockData();
                while (blockData.getMaterial().isAir() && remainingYSteps > 0) {
                    block = block.getRelative(BlockFace.DOWN);
                    remainingYSteps--;
                }

                wasAnyTickAttempted |= tryGrowBlock(block, blockData, settings, rngValue);
            }
        }

        if (wasAnyTickAttempted) {
            playSound(center, settings);
        }
    }

    private static boolean tryGrowBlock(Block block, BlockData blockData, WateringSettings settings, double rngValue) {
        Material material = blockData.getMaterial();

        if (material == Material.CACTUS) {
            return growTallBlockWithRandomTick(block, material, settings.cactusChance(), settings.cactusTicks(), settings.particleChance(), rngValue);
        } else if (material == Material.SUGAR_CANE) {
            return growTallBlockWithRandomTick(block, material, settings.sugarCaneChance(), settings.sugarCaneTicks(), settings.particleChance(), rngValue);
        } else if (Tag.BEE_GROWABLES.isTagged(material)) {
            return growWithBonemeal(block, settings.cropChance(), settings.cropTicks(), settings.particleChance(), rngValue);
        } else if (Tag.SAPLINGS.isTagged(material)) {
            return growWithBonemeal(block, settings.saplingChance(), settings.saplingTicks(), settings.particleChance(), rngValue);
        }
        return false;
    }

    private static boolean growTallBlockWithRandomTick(@NotNull Block block, Material material, double tickChance, int ticks, double particleChance, double rngValue) {
        Block topBlock = block.getRelative(BlockFace.UP);
        while (topBlock.getType() == material) {
            topBlock = topBlock.getRelative(BlockFace.UP);
        }

        if (!topBlock.isEmpty()) {
            return false;
        }

        topBlock = topBlock.getRelative(BlockFace.DOWN);
        if (random.nextDouble() < particleChance) {
            new ParticleBuilder(Particle.HAPPY_VILLAGER)
                    .count(1)
                    .location(topBlock.getLocation().add(0.5, 0.0, 0.5))
                    .offset(0.3, 0.3, 0.3)
                    .spawn();
        }

        if (rngValue < tickChance) {
            for (int i = 0; i < ticks; i++) {
                topBlock.randomTick();
            }
        }

        return true;
    }

    private static boolean growWithBonemeal(@NotNull Block block, double boneMealChance, int ticks, double particleChance, double rngValue) {
        if (random.nextDouble() < particleChance) {
            new ParticleBuilder(Particle.SPLASH)
                    .count(3)
                    .location(block.getLocation().add(0.5, 0.0, 0.5))
                    .offset(0.3, 0, 0.3)
                    .spawn();
        }

        if (rngValue < boneMealChance) {
            for (int i = 0; i < ticks; i++) {
                block.applyBoneMeal(BlockFace.UP);
            }
        }

        return true;
    }

    private static void playSound(Block block, WateringSettings settings) {
        block.getWorld().playSound(settings.sound().create(), block.getX() + 0.5, block.getY() + 0.5, block.getZ() + 0.5);
    }

    @Override @MultiHandler(priorities = EventPriority.LOWEST)
    public void onDispensed(@NotNull BlockDispenseEvent event, @NotNull EventPriority priority) {
        event.setCancelled(true);
    }
}
