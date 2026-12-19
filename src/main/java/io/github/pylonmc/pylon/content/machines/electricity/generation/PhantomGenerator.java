package io.github.pylonmc.pylon.content.machines.electricity.generation;

import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.EntityHolderRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.SimpleElectricRebarBlock;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.electricity.nodes.ElectricNodeType;
import io.github.pylonmc.rebar.entity.display.ItemDisplayBuilder;
import io.github.pylonmc.rebar.entity.display.transform.TransformBuilder;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.util.RebarUtils;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import io.github.pylonmc.rebar.waila.WailaDisplay;
import java.util.List;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class PhantomGenerator extends RebarBlock implements
        EntityHolderRebarBlock,
        SimpleElectricRebarBlock {

    public static class Item extends RebarItem {

        @Getter
        private final double powerProduction = getSettingOrThrow("power-production", ConfigAdapter.DOUBLE);

        @SuppressWarnings("unused")
        public Item(@NotNull ItemStack stack) {
            super(stack);
        }

        @Override
        public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
            return List.of(RebarArgument.of("power", UnitFormat.WATTS.format(powerProduction).selectPrefixAndRescale().decimalPlaces(2)));
        }
    }

    @SuppressWarnings("unused")
    public PhantomGenerator(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);

        addEntity("bulb", new ItemDisplayBuilder()
                .material(Material.COPPER_BULB)
                .transformation(new TransformBuilder().scale(0.5))
                .build(getBlock().getLocation().toCenterLocation()));

        for (BlockFace face : RebarUtils.IMMEDIATE_FACES) {
            createSimpleElectricPort(ElectricNodeType.PRODUCER, face, 0.25);
        }

        setPowerProduced(getSettingOrThrow("power-production", ConfigAdapter.DOUBLE));
    }

    @SuppressWarnings("unused")
    public PhantomGenerator(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    public @Nullable WailaDisplay getWaila(@NotNull Player player) {
        return WailaDisplay.of(this, player)
                .add(Component.translatable("pylon.message.producing-power", RebarArgument.of("power", UnitFormat.WATTS.format(getPowerProduced()).decimalPlaces(2))));
    }
}