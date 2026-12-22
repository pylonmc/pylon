package io.github.pylonmc.pylon.content.machines.electricity.logic;

import io.github.pylonmc.pylon.Pylon;
import io.github.pylonmc.pylon.PylonKeys;
import io.github.pylonmc.pylon.api.RadioChannel;
import io.github.pylonmc.rebar.block.MultiblockStructure;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.*;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.datatypes.RebarSerializers;
import io.github.pylonmc.rebar.electricity.nodes.ElectricConsumerNode;
import io.github.pylonmc.rebar.electricity.nodes.ElectricNodeType;
import io.github.pylonmc.rebar.event.RebarBlockCeaseExistenceEvent;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.ItemTypeWrapper;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.util.RebarUtils;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import io.github.pylonmc.rebar.waila.WailaDisplay;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.persistence.PersistentDataKey;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import java.util.List;
import lombok.Getter;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Tag;
import org.bukkit.block.Block;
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
import org.joml.Vector3i;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;

public class RadioTransmitter extends RebarBlock implements
        DirectionalRebarBlock,
        SimpleElectricRebarBlock,
        BlockCeaseExistenceRebarBlockHandler,
        SimpleRebarMultiblock,
        ConfirmationDialogGuiRebarBlock,
        Listener,
        RadioChannel.Emitter {

    @Getter
    private final double powerUsagePerRange = getSettingOrThrow("power-usage-per-range", ConfigAdapter.DOUBLE);

    @Getter
    private final double antennaHeightModifier = getSettingOrThrow("antenna-height-modifier", ConfigAdapter.DOUBLE);

    private static final PersistentDataKey<Long> RANGE_KEY = PersistentDataKey.of(
            pylonKey("range"),
            RebarSerializers.LONG
    );

    @Getter
    private long range;

    public static class Item extends RebarItem {

        @Getter
        private final double powerUsagePerRange = getSettingOrThrow("power-usage-per-range", ConfigAdapter.DOUBLE);

        @SuppressWarnings("unused")
        public Item(@NotNull ItemStack stack) {
            super(stack);
        }

        @Override
        public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
            return List.of(
                    RebarArgument.of("usage", UnitFormat.WATTS.format(powerUsagePerRange).decimalPlaces(2).selectPrefixAndRescale())
            );
        }
    }

    private RadioChannel channel = RadioChannel.getChannel(getBlock().getWorld(), RadioChannel.DEFAULT_ID);

    @SuppressWarnings("unused")
    public RadioTransmitter(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        setFacing(context.getFacing());
        createSimpleElectricPort(ElectricNodeType.CONSUMER, getFacing().getOppositeFace());
        setRequiredPower(0);
    }

    @SuppressWarnings({"unused", "DataFlowIssue"})
    public RadioTransmitter(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
        range = pdc.get(RANGE_KEY);
    }

    @Override
    public void postInitialise() {
        Bukkit.getPluginManager().registerEvents(this, Pylon.getInstance());
        getElectricNodeOrThrow("consumer_0", ElectricConsumerNode.class).onPowerChange(_ -> refreshEmitState());
        refreshChannel();
    }

    @Override
    public void write(@NotNull PersistentDataContainer pdc) {
        pdc.set(RANGE_KEY, range);
    }

    @Override
    public @NotNull Location getLocation() {
        return getBlock().getLocation();
    }

    @Override
    public double getStrength() {
        return range;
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
        RadioChannel oldChannel = channel;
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
        if (oldChannel != channel) {
            oldChannel.stopEmitting(this);
        }
        refreshEmitState();
    }

    private void refreshEmitState() {
        if (isFormedAndFullyLoaded() && isPowered() && range > 0) {
            channel.emit(this);
        } else {
            channel.stopEmitting(this);
        }
    }

    public void setRange(long range) {
        this.range = range;
        setRequiredPower(powerUsagePerRange * range);
        forceMultiblockRefresh();
    }

    @Override
    public @NotNull DialogBase createDialogBase() {
        return DialogBase.builder(getNameTranslationKey())
                .inputs(List.of(
                        DialogInput.text("value", Component.translatable("pylon.gui.radio-transmitter.hint"))
                                .initial(String.valueOf(range))
                                .build()
                ))
                .build();
    }

    @Override
    public void onYesAction(@NotNull DialogResponseView response, @NotNull Audience audience) {
        long answer;
        try {
            //noinspection DataFlowIssue
            answer = Long.parseLong(response.getText("value"));
        } catch (NumberFormatException _) {
            answer = -1;
        }
        if (answer < 0) {
            audience.sendMessage(Component.translatable("pylon.gui.radio-transmitter.invalid"));
            return;
        }
        setRange(answer);
    }

    @Override
    public void onCeaseExistence(@NotNull RebarBlockCeaseExistenceEvent event, @NotNull EventPriority priority) {
        channel.stopEmitting(this);
        HandlerList.unregisterAll(this);
    }

    private static final MultiblockStructure BASE_STRUCTURE = new MultiblockStructure()
            .add("shelf", 0, 0, -1, MultiblockComponent.ofMaterialTag(Tag.ITEMS_WOODEN_SHELVES));

    @Override
    public @NotNull MultiblockStructure getStructure() {
        MultiblockStructure structure = BASE_STRUCTURE.clone();
        int resonatorCount = range == 0 ? 0 : (int) Math.ceil(antennaHeightModifier * Math.log(range));
        for (int i = 0; i < resonatorCount; i++) {
            structure.add(new Vector3i(0, i + 1, 0), PylonKeys.ANTENNA_RESONATOR);
        }
        structure.add(new Vector3i(0, resonatorCount + 1, 0), PylonKeys.ANTENNA);
        return structure;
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
        WailaDisplay display = WailaDisplay.of(this, player);
        if (!isPowered()) {
            display.add(Component.translatable(
                    "pylon.message.no_power",
                    RebarArgument.of("power", UnitFormat.WATTS.format(getRequiredPower()).decimalPlaces(2).selectPrefixAndRescale())
            ));
        }
        return display;
    }
}