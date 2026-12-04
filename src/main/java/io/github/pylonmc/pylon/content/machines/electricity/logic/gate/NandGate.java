package io.github.pylonmc.pylon.content.machines.electricity.logic.gate;

import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import org.bukkit.block.Block;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;

public class NandGate extends BinaryLogicGate {

    @SuppressWarnings("unused")
    public NandGate(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
    }

    @SuppressWarnings("unused")
    public NandGate(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    protected char getSymbol() {
        return '⊼';
    }

    @Override
    protected boolean doTheLogickyBit(boolean input1, boolean input2) {
        return !(input1 && input2);
    }
}