package io.github.pylonmc.pylon.content.components;

import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.DirectionalRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.FluidRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.FluidTankRebarBlock;
import io.github.pylonmc.rebar.fluid.FluidPointType;
import io.github.pylonmc.rebar.fluid.RebarFluid;
import kotlin.Pair;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.Collections;
import java.util.List;


public class FluidDirectOutputHatch extends RebarBlock implements
        FluidRebarBlock,
        DirectionalRebarBlock, FluidDirectAccessHatch {

    @Getter
    @Setter
    private FluidTankRebarBlock target = null;

    public FluidDirectOutputHatch(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        setFacing(context.getFacing());
        createFluidPoint(FluidPointType.OUTPUT, BlockFace.NORTH, context, true);
    }

    public FluidDirectOutputHatch(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    public void onFluidRemoved(@NotNull RebarFluid fluid, double amount) {
        if (target == null) return;

        var currentType = target.getFluidType();
        if (currentType == null) return;

        if (!fluid.equals(currentType)) return;

        var toRemove = Math.min(target.getFluidSpaceRemaining(), amount);
        target.removeFluid(toRemove);
    }

    @Override
    public @NotNull List<@NotNull Pair<@NotNull RebarFluid, @NotNull Double>> getSuppliedFluids() {
        if (target == null) return Collections.emptyList();

        return target.getSuppliedFluids();
    }
}
