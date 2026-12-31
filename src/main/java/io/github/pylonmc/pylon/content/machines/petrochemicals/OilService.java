package io.github.pylonmc.pylon.content.machines.petrochemicals;

import io.github.pylonmc.pylon.PylonConfig;
import io.github.pylonmc.rebar.datatypes.RebarSerializers;
import io.github.pylonmc.rebar.event.RebarBlockBreakEvent;
import io.github.pylonmc.rebar.event.RebarBlockPlaceEvent;
import io.github.pylonmc.rebar.event.RebarChunkBlocksLoadEvent;
import io.github.pylonmc.rebar.util.position.BlockPosition;
import io.github.pylonmc.rebar.util.position.ChunkPosition;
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
import java.util.stream.Collectors;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;


public class OilService implements Listener {

    private static final NamespacedKey FRACTURES_KEY = pylonKey("fractures");
    private static final PersistentDataType<PersistentDataContainer, Map<ChunkPosition, Set<BlockPosition>>> FRACTURES_TYPE
            = RebarSerializers.MAP.mapTypeFrom(RebarSerializers.CHUNK_POSITION, RebarSerializers.SET.setTypeFrom(RebarSerializers.BLOCK_POSITION));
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
        Map<ChunkPosition, Set<BlockPosition>> fractures = getFractures(block.getWorld());
        for (Set<BlockPosition> chunkFractures : fractures.values()) {
            for (BlockPosition fracture : chunkFractures) {
                if (fracture.equals(position)) {
                    continue;
                }
                double horizontalDistance = Math.sqrt(
                        Math.pow(fracture.getX() - position.getX(), 2) + Math.pow(fracture.getZ() - position.getZ(), 2)
                );
                if (horizontalDistance < PylonConfig.OIL_FRACTURE_USAGE_RANGE) {
                    amount *= (1 - PylonConfig.OIL_FRACTURE_USAGE_AMOUNT) * horizontalDistance / PylonConfig.OIL_FRACTURE_USAGE_RANGE;
                }
            }
        }

        return amount;
    }

    private static Map<ChunkPosition, Set<BlockPosition>> getFractures(World world) {
        Map<ChunkPosition, Set<BlockPosition>> fractures = WorldStorage.Companion.getStorage(world).get(FRACTURES_KEY, FRACTURES_TYPE);
        return fractures == null ? new HashMap<>() : fractures;
    }

    private static void setFractures(World world, Map<ChunkPosition, Set<BlockPosition>> fractures) {
        WorldStorage.Companion.getStorage(world).set(FRACTURES_KEY, FRACTURES_TYPE, fractures);
    }

    @EventHandler
    private static void onRebarBlockPlaced(RebarBlockPlaceEvent event) {
        if (event.getRebarBlock() instanceof HydraulicFracture) {
            Map<ChunkPosition, Set<BlockPosition>> fractures = getFractures(event.getBlock().getWorld());
            fractures.computeIfAbsent(new ChunkPosition(event.getBlock()), _ -> new HashSet<>())
                    .add(new BlockPosition(event.getBlock()));
            setFractures(event.getBlock().getWorld(), fractures);
        }
    }

    @EventHandler
    private static void onRebarBlockBroken(RebarBlockBreakEvent event) {
        if (event.getRebarBlock() instanceof HydraulicFracture) {
            Map<ChunkPosition, Set<BlockPosition>> fractures = getFractures(event.getBlock().getWorld());
            fractures.computeIfAbsent(new ChunkPosition(event.getBlock()), _ -> new HashSet<>())
                    .remove(new BlockPosition(event.getBlock()));
            setFractures(event.getBlock().getWorld(), fractures);
        }
    }

    // If a world is reset (e.g. by a resource world plugin) the fracture list will not be
    // reset with it. There isn't really any way to listen for this, so whenever a chunk
    // is loaded we refresh the fractures for that chunk
    @EventHandler
    private static void onChunkBlocksLoad(RebarChunkBlocksLoadEvent event) {
        Set<BlockPosition> fracturePositions = event.getRebarBlocks()
                .stream()
                .filter(block -> block instanceof HydraulicFracture)
                .map(block -> new BlockPosition(block.getBlock()))
                .collect(Collectors.toSet());

        Map<ChunkPosition, Set<BlockPosition>> fractures = getFractures(event.getChunk().getWorld());
        fractures.put(new ChunkPosition(event.getChunk()), fracturePositions);
        setFractures(event.getChunk().getWorld(), fractures);
    }
}
