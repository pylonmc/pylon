package io.github.pylonmc.pylon.content.tools.electric;

import io.github.pylonmc.pylon.api.item.BatteryHoldingRebarItem;
import io.github.pylonmc.pylon.recipes.PolishingRecipe;
import io.github.pylonmc.rebar.block.BlockStorage;
import io.github.pylonmc.rebar.block.BlockTypeWrapper;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.event.api.annotation.MultiHandler;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.interfaces.BlockInteractRebarItemHandler;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

public class Polisher extends BatteryHoldingRebarItem implements BlockInteractRebarItemHandler {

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
        for (PolishingRecipe recipe : PolishingRecipe.RECIPE_TYPE) {
            if (recipe.input().matches(block)) {
                discharge(joulesPerBlock);
                doRecipe(block, recipe, event.getPlayer());
                break;
            }
        }
    }

    private void doRecipe(Block block, PolishingRecipe recipe, Player player) {
        switch (recipe.result()) {
            case BlockTypeWrapper.Vanilla vanilla -> {
                String dataString = block.getBlockData().getAsString();
                int dataIndex = dataString.indexOf('[');
                if (dataIndex == -1) {
                    dataString = "";
                } else {
                    dataString = dataString.substring(dataIndex);
                }
                BlockData newData;
                try {
                    newData = Bukkit.createBlockData(vanilla.blockData().getMaterial(), dataString);
                } catch (IllegalArgumentException _) {
                    // new block does not use those datas
                    newData = vanilla.blockData();
                }
                block.setBlockData(newData, false);
            }
            case BlockTypeWrapper.Rebar rebar -> {
                if (BlockStorage.isRebarBlock(block)) {
                    if (BlockStorage.breakBlock(block) == null) return;
                } else {
                    block.setType(Material.AIR);
                }
                rebar.placeBlock(block, player);
            }
            default -> throw new AssertionError();
        }
    }

    @Override
    public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
        List<RebarArgument> placeholders = new ArrayList<>(super.getPlaceholders());
        placeholders.add(RebarArgument.of("usage", UnitFormat.JOULES_PER_BLOCK.format(joulesPerBlock).selectPrefixAndRescale().decimalPlaces(2)));
        return placeholders;
    }
}
