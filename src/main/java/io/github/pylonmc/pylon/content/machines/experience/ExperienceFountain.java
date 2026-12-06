package io.github.pylonmc.pylon.content.machines.experience;

import io.github.pylonmc.pylon.PylonFluids;
import io.github.pylonmc.pylon.PylonKeys;
import io.github.pylonmc.rebar.block.MultiblockStructure;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.interfaces.FluidBufferRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.SimpleRebarMultiblock;
import io.github.pylonmc.rebar.block.interfaces.TickingRebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.fluid.FluidPointType;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.util.ProgressBar;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import io.github.pylonmc.rebar.waila.WailaDisplay;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ExperienceFountain extends RebarBlock implements TickingRebarBlock, FluidBufferRebarBlock, SimpleRebarMultiblock {

    public static final MultiblockStructure STRUCTURE = new MultiblockStructure()
            .add(0, 1, 0, PylonKeys.EXPERIENCE_FOUNTAIN_SPOUT);

    public final int amountToConvert = getSettingOrThrow("amount-to-convert", ConfigAdapter.INTEGER);
    public final int tickInterval = getSettingOrThrow("tick-interval", ConfigAdapter.INTEGER);
    public final int liquidXpCapacity = getSettingOrThrow("liquid-xp-capacity", ConfigAdapter.INTEGER);

    public static class Item extends RebarItem {
        public final int amountToConvert = getSettingOrThrow("amount-to-convert", ConfigAdapter.INTEGER);
        public final int tickInterval = getSettingOrThrow("tick-interval", ConfigAdapter.INTEGER);

        public Item(@NotNull ItemStack stack) {
            super(stack);
        }

        @Override
        public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
            return List.of(RebarArgument.of("conversion-rate", UnitFormat.EXPERIENCE_PER_SECOND.format((double) amountToConvert / ((double) tickInterval / 20)).decimalPlaces(0)));
        }
    }

    public ExperienceFountain(@NotNull Block block, BlockCreateContext ctx) {
        super(block, ctx);
        createFluidBuffer(PylonFluids.LIQUID_XP, liquidXpCapacity, true, false);
        createFluidPoint(FluidPointType.INPUT, BlockFace.NORTH, ctx, false, 0.5f);
        setTickInterval(tickInterval);
    }

    public ExperienceFountain(@NotNull Block block, PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    public @NotNull MultiblockStructure getStructure() {
        return STRUCTURE;
    }

    @Override
    public void tick() {
        if (!isFormedAndFullyLoaded()) {
            return;
        }
        int amountConverted = (int) Math.min(amountToConvert, fluidAmount(PylonFluids.LIQUID_XP));
        if (amountConverted <= 0) {
            return;
        }
        removeFluid(PylonFluids.LIQUID_XP, amountConverted);
        getBlock().getWorld().spawn(getBlock().getLocation().toCenterLocation().add(0, 1.35, 0), ExperienceOrb.class, orb -> orb.setExperience(amountConverted));
    }

    @Override
    public @Nullable WailaDisplay getWaila(@NotNull Player player) {
        return WailaDisplay.of(this, player)
                .add(ProgressBar.fluidContents(
                        PylonFluids.LIQUID_XP,
                        fluidCapacity(PylonFluids.LIQUID_XP),
                        fluidAmount(PylonFluids.LIQUID_XP)
                ));
    }
}
