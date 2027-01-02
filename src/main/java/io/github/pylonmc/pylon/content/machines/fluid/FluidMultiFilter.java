package io.github.pylonmc.pylon.content.machines.fluid;

import io.github.pylonmc.pylon.content.machines.fluid.gui.FluidSelector;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.DirectionalRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.FluidTankRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.GuiRebarBlock;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.datatypes.RebarSerializers;
import io.github.pylonmc.rebar.entity.display.ItemDisplayBuilder;
import io.github.pylonmc.rebar.entity.display.transform.TransformBuilder;
import io.github.pylonmc.rebar.fluid.FluidPointType;
import io.github.pylonmc.rebar.fluid.RebarFluid;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder;
import io.github.pylonmc.rebar.util.ProgressBar;
import io.github.pylonmc.rebar.util.RebarUtils;
import io.github.pylonmc.rebar.util.gui.GuiItems;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import io.github.pylonmc.rebar.waila.WailaDisplay;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.ListPersistentDataType;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import xyz.xenondevs.invui.Click;
import xyz.xenondevs.invui.gui.Gui;
import xyz.xenondevs.invui.gui.Markers;
import xyz.xenondevs.invui.gui.PagedGui;
import xyz.xenondevs.invui.item.AbstractPagedGuiBoundItem;
import xyz.xenondevs.invui.item.ItemProvider;

import java.util.ArrayList;
import java.util.List;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;


public class FluidMultiFilter extends RebarBlock
        implements FluidTankRebarBlock, DirectionalRebarBlock, GuiRebarBlock {

    public final int availableFilters = getSettingOrThrow("available-filters", ConfigAdapter.INTEGER);
    public final double buffer = getSettingOrThrow("buffer", ConfigAdapter.DOUBLE);

    public static class Item extends RebarItem {

        public final double buffer = getSettingOrThrow("buffer", ConfigAdapter.DOUBLE);
        public final int availableFilters = getSettingOrThrow("available-filters", ConfigAdapter.INTEGER);

        public Item(@NotNull ItemStack stack) {
            super(stack);
        }

        @Override
        public @NotNull List<RebarArgument> getPlaceholders() {
            return List.of(
                    RebarArgument.of("available-filters", availableFilters),
                    RebarArgument.of("buffer", UnitFormat.MILLIBUCKETS.format(buffer))
            );
        }
    }

    public static final NamespacedKey FLUID_KEY = pylonKey("fluid");

    public final ItemStackBuilder mainStack = ItemStackBuilder.of(Material.WHITE_CONCRETE)
            .addCustomModelDataString(getKey() + ":main");
    public final ItemStack noFluidStack = ItemStackBuilder.of(Material.RED_TERRACOTTA)
            .addCustomModelDataString(getKey() + ":fluid:none")
            .build();

    protected final @NotNull List<RebarFluid> fluids;
    protected final @NotNull ListPersistentDataType<@NotNull String, @NotNull RebarFluid> serializer = RebarSerializers.LIST.listTypeFrom(RebarSerializers.REBAR_FLUID);

    @SuppressWarnings("unused")
    public FluidMultiFilter(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);

        fluids = new ArrayList<>(availableFilters);

        setCapacity(buffer);
        setFacing(context.getFacing());
        addEntity("main", new ItemDisplayBuilder()
                .itemStack(mainStack)
                .transformation(new TransformBuilder()
                        .lookAlong(getFacing())
                        .scale(0.25, 0.25, 0.5)
                )
                .build(block.getLocation().toCenterLocation())
        );

        double size = 0.45 / (double) availableFilters;
        for (int i = 0; i < availableFilters; i++) {
            fluids.add(null);
            double dz =  (i - (availableFilters - 1) / 2.0) * size;

            addEntity("fluid1_" + i, new ItemDisplayBuilder()
                    .itemStack(noFluidStack)
                    .transformation(new TransformBuilder()
                            .lookAlong(getFacing())
                            .translate(0.0, 0.0, dz)
                            .scale(0.2, 0.3, size)
                    )
                    .build(block.getLocation().toCenterLocation())
            );
            addEntity("fluid2_" + i, new ItemDisplayBuilder()
                    .itemStack(noFluidStack)
                    .transformation(new TransformBuilder()
                            .lookAlong(getFacing())
                            .translate(0.0, 0.0, dz)
                            .scale(0.3, 0.2, size)
                    )
                    .build(block.getLocation().toCenterLocation())
            );
        }
        createFluidPoint(FluidPointType.INPUT, BlockFace.NORTH, context, false, 0.25F);
        createFluidPoint(FluidPointType.OUTPUT, BlockFace.SOUTH, context, false, 0.25F);
    }

    @SuppressWarnings("unused")
    public FluidMultiFilter(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
        fluids = pdc.get(FLUID_KEY, serializer);
    }

    @Override
    public void postInitialise() {
        setDisableBlockTextureEntity(true);
    }

    @Override
    public void write(@NotNull PersistentDataContainer pdc) {
        pdc.set(FLUID_KEY, serializer, fluids);
    }

    @Override
    public @Nullable WailaDisplay getWaila(@NotNull Player player) {
        return WailaDisplay.of(this, player)
                .add(ProgressBar.fluidContents(
                        getFluidType(),
                        getFluidCapacity(),
                        getFluidAmount()
                ));
    }

    @Override
    public boolean isAllowedFluid(@NotNull RebarFluid fluid) {
        return this.fluids.contains(fluid);
    }

    public void updateFluids(List<RebarFluid> fluids) {
        if (fluids.size() != availableFilters) throw new AssertionError("Fluid list of invalid size");

        for (int i = 0; i < availableFilters; i++) {
            var fluid1 = getHeldEntityOrThrow(ItemDisplay.class, "fluid1_" + i);
            var fluid2 = getHeldEntityOrThrow(ItemDisplay.class, "fluid2_" + i);

            try {
                RebarFluid toUpdate = fluids.get(i);
                if (toUpdate == null) {
                    fluid1.setItemStack(noFluidStack);
                    fluid2.setItemStack(noFluidStack);
                } else {
                    var stack = toUpdate.getItem();
                    fluid1.setItemStack(stack);
                    fluid2.setItemStack(stack);
                }

            } catch (IndexOutOfBoundsException exp) {
                fluid1.setItemStack(noFluidStack);
                fluid2.setItemStack(noFluidStack);
            }
        }
    }

    public void updateFluid(int i, RebarFluid fluid) {
        var fluid1 = getHeldEntityOrThrow(ItemDisplay.class, "fluid1_" + i);
        var fluid2 = getHeldEntityOrThrow(ItemDisplay.class, "fluid2_" + i);

        if (fluid == null) {
            fluid1.setItemStack(noFluidStack);
            fluid2.setItemStack(noFluidStack);
        } else {
            var stack = fluid.getItem();
            fluid1.setItemStack(stack);
            fluid2.setItemStack(stack);
        }

        fluids.set(i, fluid);
    }

    @Override
    public @NotNull Gui createGui() {
        var builder = PagedGui.guisBuilder()
                .setStructure(
                        "< # # # # # # # >",
                        "x x x x x x x x x",
                        "x x x x x x x x x",
                        "x x x x x x x x x",
                        "x x x x x x x x x",
                        "x x x x x x x x x"
                )
                .addIngredient('#', GuiItems.background())
                .addIngredient('<', GuiItems.pagePrevious())
                .addIngredient('>', GuiItems.pageNext())
                .addIngredient('x', Markers.CONTENT_LIST_SLOT_HORIZONTAL);

        List<Gui> guis = new ArrayList<>(availableFilters);
        for (int i = 0; i < availableFilters; i++) {
            final int j = i;
            guis.add(
                    FluidSelector.make(() -> fluids.get(j), it -> updateFluid(j, it))
            );
        }

        builder.setContent(guis);

        return builder.build();
    }

    @Override
    public @NotNull Component getGuiTitle() {
        return Component.translatable("pylon.item.fluid_filter.gui");
    }
}
