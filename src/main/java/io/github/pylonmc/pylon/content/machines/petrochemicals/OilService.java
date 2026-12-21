package io.github.pylonmc.pylon.content.machines.petrochemicals;

import io.github.pylonmc.pylon.PylonConfig;
import io.github.pylonmc.rebar.datatypes.RebarSerializers;
import io.github.pylonmc.rebar.event.RebarBlockBreakEvent;
import io.github.pylonmc.rebar.event.RebarBlockPlaceEvent;
import io.github.pylonmc.rebar.util.position.BlockPosition;
import io.github.pylonmc.rebar.world.WorldStorage;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.noise.SimplexNoiseGenerator;
import org.jspecify.annotations.NonNull;

import java.util.*;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;


public class OilService implements Listener {

    private static final NamespacedKey FRACTURES_KEY = pylonKey("fractures");
    private static final PersistentDataType<PersistentDataContainer, Set<BlockPosition>> FRACTURES_TYPE
            = RebarSerializers.SET.setTypeFrom(RebarSerializers.BLOCK_POSITION);
    private static final Map<UUID, SimplexNoiseGenerator> GENERATORS = new HashMap<>();

    public static double getOilYield(@NonNull Block block) {
        if (!PylonConfig.WORLDS_WITH_OIL.contains(block.getWorld().getName())) {
            return 0.0;
        }

        SimplexNoiseGenerator generator = GENERATORS.computeIfAbsent(block.getWorld().getUID(), _ -> new SimplexNoiseGenerator(block.getWorld()));
        // noise value at this block normalized between 0 and 1
        double normalized = (1.0 + generator.noise(PylonConfig.OIL_SCALE * block.getX(), PylonConfig.OIL_SCALE * block.getZ())) / 2.0;
        double amount = Math.max(0, normalized - PylonConfig.OIL_CUTOFF) / (1.0 - PylonConfig.OIL_CUTOFF);
        if (amount <= 0) {
            return 0.0;
        }

        BlockPosition position = new BlockPosition(block.getLocation());
        for (BlockPosition fracture : getFractures(block.getWorld())) {
            if (fracture == position) {
                continue;
            }
            double horizontalDistance = Math.abs(
                    Math.pow(fracture.getX() - position.getX(), 2) + Math.pow(fracture.getZ() - position.getZ(), 2)
            );
            if (horizontalDistance < PylonConfig.OIL_FRACTURE_USAGE_RANGE) {
                amount *= (1 - PylonConfig.OIL_FRACTURE_USAGE_AMOUNT) * horizontalDistance / PylonConfig.OIL_FRACTURE_USAGE_RANGE;
            }
        }

        return amount;
    }

    private static Set<BlockPosition> getFractures(World world) {
        Set<BlockPosition> fractures = WorldStorage.Companion.getStorage(world).get(FRACTURES_KEY, FRACTURES_TYPE);
        return fractures == null ? new HashSet<>() : fractures;
    }

    private static void setFractures(World world, Set<BlockPosition> fractures) {
        WorldStorage.Companion.getStorage(world).set(FRACTURES_KEY, FRACTURES_TYPE, fractures);
    }

    @EventHandler
    private static void onRebarBlockPlaced(RebarBlockPlaceEvent event) {
        if (event.getRebarBlock() instanceof HydraulicFracture) {
            Set<BlockPosition> fractures = getFractures(event.getBlock().getWorld());
            fractures.add(new BlockPosition(event.getBlock()));
            setFractures(event.getBlock().getWorld(), fractures);
        }
    }

    @EventHandler
    private static void onRebarBlockBroken(RebarBlockBreakEvent event) {
        if (event.getRebarBlock() instanceof HydraulicFracture) {
            Set<BlockPosition> fractures = getFractures(event.getBlock().getWorld());
            fractures.remove(new BlockPosition(event.getBlock()));
            setFractures(event.getBlock().getWorld(), fractures);
        }
    }
}
