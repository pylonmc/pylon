package io.github.pylonmc.pylon.content.redstone;

import io.github.pylonmc.pylon.Pylon;
import io.github.pylonmc.pylon.PylonKeys;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockBreakContext;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.BlockBreakRebarBlockHandler;
import io.github.pylonmc.rebar.block.interfaces.DirectionalRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.GhostBlockHolderRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.InteractRebarBlockHandler;
import io.github.pylonmc.rebar.block.interfaces.NoVanillaInventoryRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.RedstoneRebarBlockHandler;
import io.github.pylonmc.rebar.block.interfaces.SimpleRebarMultiblock;
import io.github.pylonmc.rebar.block.interfaces.UnloadRebarBlockHandler;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.datatypes.RebarSerializers;
import io.github.pylonmc.rebar.entity.display.ItemDisplayBuilder;
import io.github.pylonmc.rebar.event.RebarBlockUnloadEvent;
import io.github.pylonmc.rebar.event.api.annotation.MultiHandler;
import io.github.pylonmc.rebar.item.ItemTypeWrapper;
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder;
import io.github.pylonmc.rebar.util.Octree;
import io.github.pylonmc.rebar.util.RebarUtils;
import io.github.pylonmc.rebar.waila.WailaDisplay;
import io.papermc.paper.block.TileStateInventoryHolder;
import io.papermc.paper.persistence.PersistentDataKey;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.RedstoneWallTorch;
import org.bukkit.block.data.type.Shelf;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockRedstoneEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.util.BoundingBox;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3i;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;
import static io.github.pylonmc.rebar.util.RebarUtils.rotateVectorToFace;

/**
 * TODO:
 * - organize this class some more currently pretty messy
 * - proper lang entries for redstone link
 * - more code polish & content polish
 */
public class RedstoneLink extends RebarBlock implements RedstoneRebarBlockHandler, InteractRebarBlockHandler, UnloadRebarBlockHandler, BlockBreakRebarBlockHandler, DirectionalRebarBlock, GhostBlockHolderRebarBlock, NoVanillaInventoryRebarBlock {

    private static final Map<UUID, Map<Channel, Octree<RedstoneLink>>> TRANSMITTERS = new HashMap<>();
    private static final Map<UUID, Map<Channel, Octree<RedstoneLink>>> RECEIVERS = new HashMap<>();

    private static final ItemStack ANTENNA = ItemStackBuilder.of(Material.EXPOSED_LIGHTNING_ROD)
            .addCustomModelDataString(PylonKeys.REDSTONE_LINK + ":antenna_broadcast")
            .addCustomModelDataString("powered=false")
            .build();
    private static final ItemStack ANTENNA_POWERED = ItemStackBuilder.of(Material.LIGHTNING_ROD)
            .addCustomModelDataString(PylonKeys.REDSTONE_LINK + ":antenna_broadcast")
            .addCustomModelDataString("powered=true")
            .build();
    private static final ItemStack RECEIVER_ANTENNA = ItemStackBuilder.of(Material.WEATHERED_LIGHTNING_ROD)
            .addCustomModelDataString(PylonKeys.REDSTONE_LINK + ":antenna_receiver")
            .addCustomModelDataString("powered=false")
            .build();
    private static final ItemStack RECEIVER_ANTENNA_POWERED = ItemStackBuilder.of(Material.OXIDIZED_LIGHTNING_ROD)
            .addCustomModelDataString(PylonKeys.REDSTONE_LINK + ":antenna_receiver")
            .addCustomModelDataString("powered=true")
            .build();

    private static final PersistentDataKey<Boolean> receiverKey = pylonKey("receiver", RebarSerializers.BOOLEAN);
    private static final Vector3i OUTPUT_POSITION = new Vector3i(0, 0, -1);

    private final double signalRadius = getSettingOrThrow("signal-radius", ConfigAdapter.DOUBLE);
    private final BoundingBox signalBox = BoundingBox.of(getBlock().getLocation(), signalRadius, signalRadius, signalRadius);

    private SimpleRebarMultiblock.MultiblockComponent outputComponent;

    private Channel channel = Channel.NO_CHANNEL;
    @Getter private boolean receiver = false;
    private RedstoneLinkReceiver linkReceiver = null;

    @SuppressWarnings("unused")
    public RedstoneLink(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        if (block.getBlockData() instanceof Shelf shelfData) {
            setFacing(shelfData.getFacing().getOppositeFace());
            shelfData.setPowered(false);
            block.setBlockData(shelfData);
        } else {
            setFacing(BlockFace.NORTH);
        }
        addEntity("antenna", new ItemDisplayBuilder()
                .itemStack(ANTENNA)
                .transformation(builder -> builder
                        .rotate(0, RebarUtils.faceToYaw(getFacing()), 0)
                        .translate(0.5615, 0.25, -0.4))
                .build(block.getLocation().toCenterLocation()));
    }

    @SuppressWarnings("unused")
    public RedstoneLink(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
        this.receiver = pdc.getOrDefault(receiverKey, false);
    }

    public void setLinkReceiver(RedstoneLinkReceiver linkReceiver) {
        this.linkReceiver = linkReceiver;
        if (this.linkReceiver != null) {
            this.removeGhostBlock(getOutputOffset());
        } else {
            this.spawnGhostBlock();
        }
        this.updatePowered();
    }

    @Override
    public void write(@NotNull PersistentDataContainer pdc) {
        pdc.set(receiverKey, this.receiver);
    }

    @Override
    public @Nullable WailaDisplay getWaila(@NotNull Player player) {
        return WailaDisplay.of(this, player)
                .add(Component.translatable("pylon.message.redstone-link." + (receiver ? "receiver" : "transmitter")));
    }

    public Vector3i getOutputOffset() {
        return rotateVectorToFace(OUTPUT_POSITION, getFacing());
    }

    @Override
    public void postInitialise() {
        // TODO: introduce a way to do a rebar multiblock component with specific block data
        this.outputComponent = SimpleRebarMultiblock.MultiblockComponent.of(PylonKeys.REDSTONE_LINK_RECEIVER);
        updateChannel();
    }

    public void spawnGhostBlock() {
        if (!hasGhostBlockAt(getOutputOffset())) {
            this.outputComponent.spawnGhostBlock(this, getOutputOffset());
        }
    }

    private void updateReceivers(Channel channel) {
        Octree<RedstoneLink> otherLinks = getOctree(getBlock().getWorld(), channel, true, false);
        if (otherLinks == null) {
            return;
        }

        boolean isPowered = this.channel == channel && isInputPowered();
        for (RedstoneLink otherLink : otherLinks.query(this.signalBox)) {
            if (isPowered) {
                otherLink.setOutputPowered(true);
            } else {
                otherLink.updatePowered();
            }
        }
    }

    public void updatePowered() {
        Octree<RedstoneLink> transmitters = getOctree(getBlock().getWorld(), channel, false, false);
        if (transmitters == null) {
            setOutputPowered(false);
            return;
        }

        for (RedstoneLink otherLink : transmitters.query(this.signalBox)) {
            if (otherLink != this && otherLink.isInputPowered()) {
                setOutputPowered(true);
                return;
            }
        }
        setOutputPowered(false);
    }

    @Override @MultiHandler(priorities = EventPriority.MONITOR)
    public void onRedstoneCurrentChange(@NotNull BlockRedstoneEvent event, @NotNull EventPriority priority) {
        if (receiver) {
            event.setNewCurrent(isOutputPowered() ? 15 : 0);
            return;
        }

        boolean wasPowered = isInputPowered();
        Bukkit.getScheduler().runTask(Pylon.getInstance(), () -> {
            boolean isPowered = isInputPowered();
            if (wasPowered != isPowered) {
                updateItemStack();
                updateReceivers(channel);
            }
        });
    }

    @Override @MultiHandler(priorities = EventPriority.MONITOR)
    public void onInteractedWith(@NotNull PlayerInteractEvent event, @NotNull EventPriority priority) {
        if (event.useInteractedBlock() == Event.Result.DENY || !event.getAction().isRightClick()) {
            return;
        }

        Player player = event.getPlayer();
        if (player.isSneaking()) {
            if (event.getHand() == EquipmentSlot.HAND) {
                event.setUseInteractedBlock(Event.Result.DENY);
                event.setUseItemInHand(Event.Result.DENY);
                if (this.receiver) {
                    this.receiver = false;
                    removeGhostBlock(getOutputOffset());
                    setOutputPowered(RebarUtils.hasNeighborRedstoneSignal(getBlock()));
                } else {
                    this.receiver = true;
                    updatePowered();
                }
                updateReceivers(channel);
                updateCache(null);
                player.swingMainHand();
            }
            return;
        }

        Bukkit.getScheduler().runTask(Pylon.getInstance(), this::updateChannel);
    }

    @Override
    public void onPostBlockBreak(@NotNull BlockBreakContext context) {
        cleanup();
    }

    @Override
    public void onUnload(@NotNull RebarBlockUnloadEvent event, @NotNull EventPriority priority) {
        cleanup();
    }

    private void cleanup() {
        Channel oldChannel = channel;
        channel = Channel.NO_CHANNEL;
        updateCache(oldChannel);
        if (!receiver) {
            updateReceivers(oldChannel);
        }
    }

    private void updateItemStack() {
        ItemDisplay antenna = getHeldEntity(ItemDisplay.class, "antenna");
        if (antenna != null) {
            boolean powered = receiver ? isOutputPowered() : isInputPowered();
            antenna.setItemStack(receiver
                    ? (powered ? RECEIVER_ANTENNA_POWERED : RECEIVER_ANTENNA)
                    : (powered ? ANTENNA_POWERED : ANTENNA)
            );
        }
    }

    private void updateCache(Channel oldChannel) {
        World world = getBlock().getWorld();
        if (oldChannel != null) {
            Octree<RedstoneLink> oldTransmitters = getOctree(world, oldChannel, false, false);
            if (oldTransmitters != null) {
                oldTransmitters.remove(this);
                tryCleanupOctree(world, oldChannel, false);
            }
            Octree<RedstoneLink> oldReceivers = getOctree(world, oldChannel, true, false);
            if (oldReceivers != null) {
                oldReceivers.remove(this);
                tryCleanupOctree(world, oldChannel, true);
            }
        }

        if (channel == Channel.NO_CHANNEL) {
            return;
        }

        Octree<RedstoneLink> otherLinks = getOctree(world, channel, !receiver, false);
        if (otherLinks != null) {
            otherLinks.remove(this);
            tryCleanupOctree(world, channel, !receiver);
        }
        getOctree(world, channel, receiver, true).insert(this);
    }

    private void updateChannel() {
        Channel oldChannel = channel;
        if (!(getBlock().getState(false) instanceof TileStateInventoryHolder shelf) || !Tag.WOODEN_SHELVES.isTagged(getBlock().getType())) {
            channel = Channel.NO_CHANNEL;
            updateCache(oldChannel);
            if (receiver) {
                updatePowered();
            } else {
                updateReceivers(oldChannel);
                updateItemStack();
            }
            return;
        }

        ItemTypeWrapper[] frequencies = new ItemTypeWrapper[3];
        for (int i = 0; i < frequencies.length; i++) {
            ItemStack itemStack = shelf.getInventory().getItem(i);
            frequencies[i] = itemStack == null || itemStack.isEmpty() ? ItemTypeWrapper.AIR : ItemTypeWrapper.of(itemStack);
        }
        this.channel = new Channel(frequencies[0], frequencies[1], frequencies[2]);
        updateCache(oldChannel);

        if (receiver) {
            updatePowered();
        } else {
            updateReceivers(oldChannel);
            updateReceivers(channel);
            updateItemStack();
        }
    }

    private boolean isInputPowered() {
        return getBlockData() instanceof Shelf shelf && shelf.isPowered();
    }

    private boolean isOutputPowered() {
        return linkReceiver != null && linkReceiver.getBlockData() instanceof RedstoneWallTorch outputData && outputData.isLit();
    }

    private void setOutputPowered(boolean powered) {
        if (linkReceiver != null && linkReceiver.getBlockData() instanceof RedstoneWallTorch outputData) {
            outputData.setLit(powered);
            linkReceiver.getBlock().setBlockData(outputData);
        } else if (receiver && linkReceiver == null) {
            spawnGhostBlock();
        }
        editBlockDataAs(Shelf.class, shelfData -> shelfData.setPowered(powered));
        updateItemStack();
    }

    public record Channel(ItemTypeWrapper frequency1, ItemTypeWrapper frequency2, ItemTypeWrapper frequency3) {
        private static final Channel NO_CHANNEL = new Channel(ItemTypeWrapper.AIR, ItemTypeWrapper.AIR, ItemTypeWrapper.AIR);
    }

    @Contract("_, _, _, true -> !null")
    private static Octree<RedstoneLink> getOctree(World world, Channel channel, boolean receiver, boolean createIfAbsent) {
        Map<UUID, Map<Channel, Octree<RedstoneLink>>> worldTrees = receiver ? RECEIVERS : TRANSMITTERS;
        Map<Channel, Octree<RedstoneLink>> channelTrees = createIfAbsent ? worldTrees.computeIfAbsent(world.getUID(), _ -> new HashMap<>()) : worldTrees.get(world.getUID());
        if (channelTrees == null) {
            return null;
        }

        return createIfAbsent ? channelTrees.computeIfAbsent(channel, _ -> new Octree<>(
                Octree.DEFAULT_MAX_DEPTH,
                Octree.DEFAULT_MAX_ENTRIES,
                Octree.getOctreeBounds(world),
                0,
                entry -> BoundingBox.of(entry.getBlock()),
                false,
                true
        )) : channelTrees.get(channel);
    }

    private static void tryCleanupOctree(World world, Channel channel, boolean receiver) {
        Map<UUID, Map<Channel, Octree<RedstoneLink>>> worldTrees = receiver ? RECEIVERS : TRANSMITTERS;
        Map<Channel, Octree<RedstoneLink>> channelTrees = worldTrees.get(world.getUID());
        if (channelTrees == null) {
            return;
        }

        Octree<RedstoneLink> octree = channelTrees.get(channel);
        if (octree != null && !octree.iterator().hasNext()) {
            channelTrees.remove(channel);
            if (channelTrees.isEmpty()) {
                worldTrees.remove(world.getUID());
            }
        }
    }
}
