package io.github.pylonmc.pylon.content.tools.electric;

import io.github.pylonmc.pylon.api.item.BatteryHoldingRebarItem;
import io.github.pylonmc.rebar.block.BlockStorage;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.event.api.annotation.MultiHandler;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.interfaces.BlockInteractRebarItemHandler;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

public class Polisher extends BatteryHoldingRebarItem implements BlockInteractRebarItemHandler {

    private static final Map<Material, Material> POLISHED = new HashMap<>();

    static {
        POLISHED.put(Material.ANDESITE, Material.POLISHED_ANDESITE);
        POLISHED.put(Material.ANDESITE_SLAB, Material.POLISHED_ANDESITE_SLAB);
        POLISHED.put(Material.ANDESITE_STAIRS, Material.POLISHED_ANDESITE_STAIRS);

        POLISHED.put(Material.DIORITE, Material.POLISHED_DIORITE);
        POLISHED.put(Material.DIORITE_SLAB, Material.POLISHED_DIORITE_SLAB);
        POLISHED.put(Material.DIORITE_STAIRS, Material.POLISHED_DIORITE_STAIRS);

        POLISHED.put(Material.GRANITE, Material.POLISHED_GRANITE);
        POLISHED.put(Material.GRANITE_SLAB, Material.POLISHED_GRANITE_SLAB);
        POLISHED.put(Material.GRANITE_STAIRS, Material.POLISHED_GRANITE_STAIRS);

        POLISHED.put(Material.BLACKSTONE, Material.POLISHED_BLACKSTONE);
        POLISHED.put(Material.BLACKSTONE_SLAB, Material.POLISHED_BLACKSTONE_SLAB);
        POLISHED.put(Material.BLACKSTONE_STAIRS, Material.POLISHED_BLACKSTONE_STAIRS);
        POLISHED.put(Material.BLACKSTONE_WALL, Material.POLISHED_BLACKSTONE_WALL);

        POLISHED.put(Material.DEEPSLATE, Material.POLISHED_DEEPSLATE);

        POLISHED.put(Material.TUFF, Material.POLISHED_TUFF);
        POLISHED.put(Material.TUFF_SLAB, Material.POLISHED_TUFF_SLAB);
        POLISHED.put(Material.TUFF_STAIRS, Material.POLISHED_TUFF_STAIRS);
        POLISHED.put(Material.TUFF_WALL, Material.POLISHED_TUFF_WALL);

        POLISHED.put(Material.SULFUR, Material.POLISHED_SULFUR);
        POLISHED.put(Material.SULFUR_SLAB, Material.POLISHED_SULFUR_SLAB);
        POLISHED.put(Material.SULFUR_STAIRS, Material.POLISHED_SULFUR_STAIRS);
        POLISHED.put(Material.SULFUR_WALL, Material.POLISHED_SULFUR_WALL);

        POLISHED.put(Material.CINNABAR, Material.POLISHED_CINNABAR);
        POLISHED.put(Material.CINNABAR_SLAB, Material.POLISHED_CINNABAR_SLAB);
        POLISHED.put(Material.CINNABAR_STAIRS, Material.POLISHED_CINNABAR_STAIRS);
        POLISHED.put(Material.CINNABAR_WALL, Material.POLISHED_CINNABAR_WALL);

        POLISHED.put(Material.QUARTZ_BLOCK, Material.SMOOTH_QUARTZ);
        POLISHED.put(Material.QUARTZ_SLAB, Material.SMOOTH_QUARTZ_SLAB);
        POLISHED.put(Material.QUARTZ_STAIRS, Material.SMOOTH_QUARTZ_STAIRS);

        POLISHED.put(Material.SANDSTONE, Material.SMOOTH_SANDSTONE);
        POLISHED.put(Material.SANDSTONE_SLAB, Material.SMOOTH_SANDSTONE_SLAB);
        POLISHED.put(Material.SANDSTONE_STAIRS, Material.SMOOTH_SANDSTONE_STAIRS);

        POLISHED.put(Material.RED_SANDSTONE, Material.SMOOTH_RED_SANDSTONE);
        POLISHED.put(Material.RED_SANDSTONE_SLAB, Material.SMOOTH_RED_SANDSTONE_SLAB);
        POLISHED.put(Material.RED_SANDSTONE_STAIRS, Material.SMOOTH_RED_SANDSTONE_STAIRS);

        POLISHED.put(Material.STONE, Material.SMOOTH_STONE);
        POLISHED.put(Material.STONE_SLAB, Material.SMOOTH_STONE_SLAB);

        // add inverses
        for (var entry : new ArrayList<>(POLISHED.entrySet())) {
            POLISHED.put(entry.getValue(), entry.getKey());
        }

        // basalt has both smooth and polished versions
        POLISHED.put(Material.BASALT, Material.SMOOTH_BASALT);
        POLISHED.put(Material.SMOOTH_BASALT, Material.POLISHED_BASALT);
        POLISHED.put(Material.POLISHED_BASALT, Material.BASALT);
    }

    @Getter
    private final double joulesPerBlock = getSettingOrThrow("joules-per-block", ConfigAdapter.DOUBLE);

    public Polisher(@NotNull ItemStack stack) {
        super(stack);
    }

    @Override
    @MultiHandler(priorities = {EventPriority.NORMAL, EventPriority.MONITOR}, ignoreCancelled = true)
    public void onInteractWithBlock(@NotNull PlayerInteractEvent event, @NotNull EventPriority priority) {
        if (!event.getAction().isRightClick() || event.useItemInHand() == Event.Result.DENY) return;

        if (priority == EventPriority.NORMAL) {
            if (getCharge() < joulesPerBlock) {
                event.setUseItemInHand(Event.Result.DENY);
            }
            return;
        }

        Block block = event.getClickedBlock();
        assert block != null;
        if (BlockStorage.isRebarBlock(block)) return;
        Material polishedType = POLISHED.get(block.getType());
        if (polishedType == null) return;

        discharge(joulesPerBlock);

        String dataString = block.getBlockData().getAsString();
        int dataIndex = dataString.indexOf('[');
        if (dataIndex == -1) {
            dataString = "";
        } else {
            dataString = dataString.substring(dataIndex);
        }
        BlockData newData;
        try {
            newData = Bukkit.createBlockData(polishedType, dataString);
        } catch (IllegalArgumentException _) {
            // new block does not use those datas
            newData = polishedType.createBlockData();
        }
        block.setBlockData(newData, false);

    }

    @Override
    public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
        List<RebarArgument> placeholders = new ArrayList<>(super.getPlaceholders());
        placeholders.add(RebarArgument.of("usage", UnitFormat.JOULES_PER_BLOCK.format(joulesPerBlock).selectPrefixAndRescale().decimalPlaces(2)));
        return placeholders;
    }
}
