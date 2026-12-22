package io.github.pylonmc.pylon.content.machines.electricity.logic;

import io.github.pylonmc.pylon.Pylon;
import io.github.pylonmc.pylon.PylonConfig;
import io.github.pylonmc.pylon.PylonKeys;
import io.github.pylonmc.pylon.api.RadioChannel;
import io.github.pylonmc.rebar.block.MultiblockStructure;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.BlockCeaseExistenceRebarBlockHandler;
import io.github.pylonmc.rebar.block.interfaces.DirectionalRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.ElectricRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.SimpleRebarMultiblock;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.electricity.nodes.ElectricConsumerNode;
import io.github.pylonmc.rebar.electricity.nodes.ElectricPortSpec;
import io.github.pylonmc.rebar.electricity.nodes.ElectricProducerNode;
import io.github.pylonmc.rebar.event.RebarBlockCeaseExistenceEvent;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.ItemTypeWrapper;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.util.RebarUtils;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import io.github.pylonmc.rebar.util.position.BlockPosition;
import io.github.pylonmc.rebar.waila.WailaDisplay;
import java.util.List;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Shelf;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShelfInventory;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class RadioReceiver extends RebarBlock implements
        DirectionalRebarBlock,
        ElectricRebarBlock,
        BlockCeaseExistenceRebarBlockHandler,
        SimpleRebarMultiblock,
        Listener,
        RadioChannel.Receiver {

    public static class Item extends RebarItem {

        @Getter
        private final double powerUsage = getSettingOrThrow("power-usage", ConfigAdapter.DOUBLE);

        @SuppressWarnings("unused")
        public Item(@NotNull ItemStack stack) {
            super(stack);
        }

        @Override
        public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
            return List.of(
                    RebarArgument.of("power", UnitFormat.WATTS.format(PylonConfig.MIN_LOGIC_POWER).decimalPlaces(2).selectPrefixAndRescale()),
                    RebarArgument.of("usage", UnitFormat.WATTS.format(powerUsage).decimalPlaces(2).selectPrefixAndRescale())
            );
        }
    }

    private RadioChannel channel = RadioChannel.getChannel(getBlock().getWorld(), RadioChannel.DEFAULT_ID);

    @SuppressWarnings("unused")
    public RadioReceiver(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        setFacing(context.getFacing());
        addElectricPort(new ElectricPortSpec(
                new ElectricConsumerNode("power", new BlockPosition(getBlock()), getSettingOrThrow("power-usage", ConfigAdapter.DOUBLE)),
                RebarUtils.rotateFaceToReference(getFacing(), BlockFace.EAST)
        ));
        addElectricPort(new ElectricPortSpec(
                new ElectricProducerNode("output", new BlockPosition(getBlock()), 0),
                RebarUtils.rotateFaceToReference(getFacing(), BlockFace.WEST)
        ).material(Material.ORANGE_CONCRETE));
    }

    @SuppressWarnings("unused")
    public RadioReceiver(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    public void postInitialise() {
        Bukkit.getPluginManager().registerEvents(this, Pylon.getInstance());
        getElectricNodeOrThrow("power", ElectricConsumerNode.class).onPowerChange(_ -> notifyChannelUpdated());
        refreshChannel();
    }

    @Override
    public @NotNull Location getLocation() {
        return getBlock().getLocation();
    }

    @Override
    public void notifyChannelUpdated() {
        ElectricConsumerNode powerNode = getElectricNodeOrThrow("power", ElectricConsumerNode.class);
        ElectricProducerNode outputNode = getElectricNodeOrThrow("output", ElectricProducerNode.class);
        if (!isFormedAndFullyLoaded() || !powerNode.isPowered() || channel == null) {
            outputNode.setPower(0);
            return;
        }
        outputNode.setPower(channel.getEmitters().stream().anyMatch(this::isReceivingFromEmitter) ? PylonConfig.MIN_LOGIC_POWER : 0);
    }

    private boolean isReceivingFromEmitter(RadioChannel.Emitter emitter) {
        double strength = emitter.getStrength();
        return strength * strength >= emitter.getLocation().distanceSquared(getLocation());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    private void onShelfInteract(PlayerInteractEvent event) {
        if (!isFormedAndFullyLoaded()) return;
        Block clicked = event.getClickedBlock();
        if (clicked == null) return;
        Block shelf = getMultiblockBlock("shelf");
        if (!clicked.equals(shelf)) return;
        Bukkit.getScheduler().runTask(Pylon.getInstance(), this::refreshChannel);
    }

    private void refreshChannel() {
        channel.unregisterReceiver(this);
        RadioChannel.Id id;
        if (isFormedAndFullyLoaded()) {
            Shelf shelf = (Shelf) getMultiblockBlock("shelf").getState();
            ShelfInventory inv = shelf.getInventory();
            id = new RadioChannel.Id(
                    ItemTypeWrapper.of(RebarUtils.itemOrEmpty(inv.getItem(0))),
                    ItemTypeWrapper.of(RebarUtils.itemOrEmpty(inv.getItem(1))),
                    ItemTypeWrapper.of(RebarUtils.itemOrEmpty(inv.getItem(2)))
            );
        } else {
            id = RadioChannel.DEFAULT_ID;
        }
        channel = RadioChannel.getChannel(getBlock().getWorld(), id);
        channel.registerReceiver(this);
    }

    @Override
    public void onCeaseExistence(@NotNull RebarBlockCeaseExistenceEvent event, @NotNull EventPriority priority) {
        channel.unregisterReceiver(this);
        HandlerList.unregisterAll(this);
    }

    private static final MultiblockStructure STRUCTURE = new MultiblockStructure()
            .add("shelf", 0, 0, -1, MultiblockComponent.ofMaterialTag(Tag.ITEMS_WOODEN_SHELVES))
            .add(0, 1, 0, PylonKeys.ANTENNA);

    @Override
    public @NotNull MultiblockStructure getStructure() {
        return STRUCTURE;
    }

    @Override
    public void onMultiblockFormed() {
        SimpleRebarMultiblock.super.onMultiblockFormed();
        refreshChannel();
    }

    @Override
    public void onMultiblockUnformed(boolean partUnloaded) {
        SimpleRebarMultiblock.super.onMultiblockUnformed(partUnloaded);
        refreshChannel();
    }

    @Override
    public void onMultiblockRefreshed() {
        SimpleRebarMultiblock.super.onMultiblockRefreshed();
        refreshChannel();
    }

    @Override
    public @Nullable WailaDisplay getWaila(@NotNull Player player) {
        return WailaDisplay.of(this, player)
                .add(Component.translatable("pylon.gui.logic." + (getElectricNodeOrThrow("output", ElectricProducerNode.class).getPower() > 0)));
    }
}