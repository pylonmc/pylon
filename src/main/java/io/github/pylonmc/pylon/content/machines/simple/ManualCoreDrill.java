package io.github.pylonmc.pylon.content.machines.simple;

import io.github.pylonmc.pylon.PylonKeys;
import io.github.pylonmc.rebar.block.MultiblockStructure;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;

public class ManualCoreDrill extends CoreDrill {

    private static final MultiblockStructure STRUCTURE = new MultiblockStructure()
            .add(0, 0, -1, PylonKeys.MANUAL_CORE_DRILL_LEVER)

            .add(0, 0, 1, Material.COBBLESTONE_WALL)
            .add(0, -1, 1, Material.COBBLESTONE_WALL)
            .add(0, -2, 1, Material.COBBLESTONE_WALL)

            .enableSymmetryX()
            .add(1, 0, 0, Material.COBBLESTONE_WALL)
            .add(1, -1, 0, Material.COBBLESTONE_WALL)
            .add(1, -2, 0, Material.COBBLESTONE_WALL)
            .disableSymmetryX();

    public ManualCoreDrill(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
    }

    public ManualCoreDrill(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    public @NotNull MultiblockStructure getStructure() {
        return STRUCTURE;
    }
}
