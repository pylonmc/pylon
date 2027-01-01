package io.github.pylonmc.pylon.content.components;

import io.github.pylonmc.rebar.block.interfaces.FluidTankRebarBlock;

public interface FluidDirectAccessHatch {
    FluidTankRebarBlock getTarget();
    void setTarget(FluidTankRebarBlock target);
}
