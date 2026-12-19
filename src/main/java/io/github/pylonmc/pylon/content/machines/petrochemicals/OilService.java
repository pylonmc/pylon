package io.github.pylonmc.pylon.content.machines.petrochemicals;

import io.github.pylonmc.pylon.PylonConfig;
import io.github.pylonmc.rebar.datatypes.RebarSerializers;
import io.github.pylonmc.rebar.event.RebarBlockBreakEvent;
import io.github.pylonmc.rebar.event.RebarBlockPlaceEvent;
import io.github.pylonmc.rebar.util.position.BlockPosition;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.event.world.WorldSaveEvent;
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
    private static final Set<BlockPosition> FRACTURES = new HashSet<>();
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
        for (BlockPosition fracture : FRACTURES) {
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

    @EventHandler
    private static void onRebarBlockPlaced(RebarBlockPlaceEvent event) {
        if (event.getRebarBlock() instanceof HydraulicFracture) {
            FRACTURES.add(new BlockPosition(event.getBlock()));
        }
    }

    @EventHandler
    private static void onRebarBlockBroken(RebarBlockBreakEvent event) {
        if (event.getRebarBlock() instanceof HydraulicFracture) {
            FRACTURES.remove(new BlockPosition(event.getBlock()));
        }
    }

    @EventHandler
    private static void onWorldLoad(WorldLoadEvent event) {
        Set<BlockPosition> fracturesInWorld = event.getWorld().getPersistentDataContainer().get(FRACTURES_KEY, FRACTURES_TYPE);
        if (fracturesInWorld != null) {
            FRACTURES.addAll(fracturesInWorld);
        }
    }

    @EventHandler
    private static void onWorldSave(WorldSaveEvent event) {
        Set<BlockPosition> fracturesInWorld = new HashSet<>();
        for (BlockPosition fracture : FRACTURES) {
            if (event.getWorld().getUID().equals(fracture.getWorldId())) {
                fracturesInWorld.add(fracture);
            }
        }
        FRACTURES.removeAll(fracturesInWorld);
        event.getWorld().getPersistentDataContainer().set(FRACTURES_KEY, FRACTURES_TYPE, fracturesInWorld);
    }
}
