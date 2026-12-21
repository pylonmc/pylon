package io.github.pylonmc.pylon.content.redstone;

import io.github.pylonmc.pylon.Pylon;
import io.github.pylonmc.rebar.block.BlockStorage;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockBreakContext;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.BlockBreakRebarBlockHandler;
import io.github.pylonmc.rebar.block.interfaces.RedstoneRebarBlockHandler;
import io.github.pylonmc.rebar.block.interfaces.UnloadRebarBlockHandler;
import io.github.pylonmc.rebar.event.RebarBlockUnloadEvent;
import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.RedstoneWallTorch;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockRedstoneEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class RedstoneLinkReceiver extends RebarBlock implements RedstoneRebarBlockHandler, BlockBreakRebarBlockHandler, UnloadRebarBlockHandler {
    public RedstoneLinkReceiver(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
    }

    public RedstoneLinkReceiver(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    private RedstoneLink getLink() {
        if (!(getBlockData() instanceof RedstoneWallTorch data)) return null;
        RedstoneLink link = BlockStorage.getAs(RedstoneLink.class, getBlock().getRelative(data.getFacing().getOppositeFace()));
        return link != null && link.isReceiver() ? link : null;
    }

    @Override
    public void postInitialise() {
        Bukkit.getScheduler().runTask(Pylon.getInstance(), () -> {
            RedstoneLink link = getLink();
            if (link != null) {
                link.setLinkReceiver(this);
            }
        });
    }

    @Override
    public void onRedstoneCurrentChange(@NotNull BlockRedstoneEvent event, @NotNull EventPriority priority) {
        if (getLink() != null) {
            event.setNewCurrent(event.getOldCurrent());
        }
    }

    @Override
    public void onBlockBreak(@NotNull List<@NotNull ItemStack> drops, @NotNull BlockBreakContext context) {
        RedstoneLink link = getLink();
        if (link != null) {
            link.setLinkReceiver(null);
        }
    }

    @Override
    public void onUnload(@NotNull RebarBlockUnloadEvent event, @NotNull EventPriority priority) {
        RedstoneLink link = getLink();
        if (link != null) {
            link.setLinkReceiver(null);
        }
    }
}
