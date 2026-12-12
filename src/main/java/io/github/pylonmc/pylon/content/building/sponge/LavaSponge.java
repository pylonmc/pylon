package io.github.pylonmc.pylon.content.building.sponge;

import com.destroystokyo.paper.ParticleBuilder;
import io.github.pylonmc.pylon.PylonKeys;
import io.github.pylonmc.rebar.block.BlockStorage;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * @author balugaq
 */
public class LavaSponge extends PowerfulSponge {
    private final int CHECK_RANGE = getSettings().getOrThrow("check-range", ConfigAdapter.INTEGER);
    private static final AbsorbHandler HANDLER = new AbsorbHandler()
            .handle(block -> block.setType(Material.AIR))
            .when(Material.LAVA)

            .handle(block -> block.setType(Material.CAULDRON))
            .when(Material.LAVA_CAULDRON);

    public LavaSponge(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
    }

    public LavaSponge(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    public int checkRange() {
        return CHECK_RANGE;
    }

    @Override
    public @NotNull AbsorbHandler handler() {
        return HANDLER;
    }

    @Override
    public void updateSponge() {
        super.updateSponge();
        BlockStorage.placeBlock(getBlock(), PylonKeys.HOT_LAVA_SPONGE);
        new ParticleBuilder(Particle.FLAME)
                .location(getBlock().getLocation().toCenterLocation())
                .count(5)
                .spawn();
        getBlock().getLocation().getWorld().playSound(getBlock().getLocation().toCenterLocation(), Sound.BLOCK_LAVA_EXTINGUISH, 1.0f, 1.0f);
    }

    /**
     * @author balugaq
     */
    public static class Item extends RebarItem {
        private final int CHECK_RANGE = getSettings().getOrThrow("check-range", ConfigAdapter.INTEGER);
        
        public Item(@NotNull ItemStack stack) {
            super(stack);
        }

        @Override
        public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
            return List.of(
                    RebarArgument.of("check-range", UnitFormat.BLOCKS.format(CHECK_RANGE).decimalPlaces(1))
            );
        }
    }
}
