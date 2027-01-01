package io.github.pylonmc.pylon.content.components;

import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.DirectionalRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.FluidRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.FluidTankRebarBlock;
import io.github.pylonmc.rebar.fluid.FluidPointType;
import io.github.pylonmc.rebar.fluid.RebarFluid;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;


public class FluidDirectInputHatch extends RebarBlock implements
        FluidRebarBlock,
        DirectionalRebarBlock, FluidDirectAccessHatch {

    @Getter
    @Setter
    private FluidTankRebarBlock target = null;

    public FluidDirectInputHatch(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        setFacing(context.getFacing());
        createFluidPoint(FluidPointType.INPUT, BlockFace.NORTH, context, true);
    }

    public FluidDirectInputHatch(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    public void onFluidAdded(@NotNull RebarFluid fluid, double amount) {
        if (target == null) return;

        if (!target.isAllowedFluid(fluid)) return;

        var currentType = target.getFluidType();
        if (currentType == null) {
            target.setFluidType(fluid);
        }


        currentType = target.getFluidType();
        if (fluid.equals(currentType)) {
            double toAdd = Math.min(amount, target.getFluidSpaceRemaining());
            target.addFluid(toAdd);
        }
    }

    @Override
    public double fluidAmountRequested(@NotNull RebarFluid fluid) {
        if (target == null) return 0.0;

        return target.fluidAmountRequested(fluid);
    }
}
