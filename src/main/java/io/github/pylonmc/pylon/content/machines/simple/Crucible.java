package io.github.pylonmc.pylon.content.machines.simple;

import com.destroystokyo.paper.ParticleBuilder;
import io.github.pylonmc.pylon.PylonKeys;
import io.github.pylonmc.pylon.content.machines.fluid.FluidTankWithDisplayEntity;
import io.github.pylonmc.pylon.recipes.CrucibleRecipe;
import io.github.pylonmc.pylon.util.PylonUtils;
import io.github.pylonmc.rebar.block.BlockStorage;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockBreakContext;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.*;
import io.github.pylonmc.rebar.config.ConfigSection;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.datatypes.RebarSerializers;
import io.github.pylonmc.rebar.event.api.annotation.MultiHandler;
import io.github.pylonmc.rebar.fluid.FluidPointType;
import io.github.pylonmc.rebar.fluid.RebarFluid;
import io.github.pylonmc.rebar.logistics.LogisticGroupType;
import io.github.pylonmc.rebar.logistics.slot.LogisticSlot;
import io.github.pylonmc.rebar.recipe.ingredient.FluidWithAmount;
import io.github.pylonmc.rebar.util.ProgressBar;
import io.github.pylonmc.rebar.util.RebarUtils;
import io.github.pylonmc.rebar.waila.WailaDisplay;
import java.util.List;
import java.util.Map;
import kotlin.Pair;
import net.kyori.adventure.text.Component;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.CauldronLevelChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;

public final class Crucible extends RebarBlock implements
        InteractRebarBlockHandler,
        FluidTankWithDisplayEntity,
        DirectionalRebarBlock,
        CauldronRebarBlockHandler,
        NoJobRebarBlock,
        TickingRebarBlock,
        LogisticRebarBlock {

    public final int capacity = getSettingOrThrow("capacity", ConfigAdapter.INTEGER);
    public final int smeltTime = getSettingOrThrow("smelt-time", ConfigAdapter.INTEGER);

    private ItemStack crucibleContent = null;
    private boolean heated;

    private static final NamespacedKey PROCESSING_KEY = pylonKey("processing");

    public static final Map<BlockData, Integer> VANILLA_BLOCK_HEAT_MAP = ConfigSection.fromSettings(PylonKeys.CRUCIBLE).getOrThrow("vanilla-block-heat-map", ConfigAdapter.MAP.from(ConfigAdapter.BLOCK_DATA, ConfigAdapter.INTEGER));

    @SuppressWarnings("unused")
    public Crucible(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        createFluidDisplay(new Vector3d(0, 0, 0));
        createFluidPoint(FluidPointType.OUTPUT, BlockFace.NORTH, context, false);
        setCapacity(1000.0);
        setFacing(context.getFacing());
        heated = getHeatFactor() != null;
    }

    @SuppressWarnings("unused")
    public Crucible(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
        crucibleContent = pdc.get(PROCESSING_KEY, RebarSerializers.ITEM_STACK);
        heated = getHeatFactor() != null;
    }

    //region Inventory handling
    public int spaceAvailable() {
        return capacity - (crucibleContent != null ? crucibleContent.getAmount() : 0);
    }

    @Override
    public void onBlockBreak(@NotNull List<ItemStack> drops, @NotNull BlockBreakContext context) {
        FluidTankWithDisplayEntity.super.onBlockBreak(drops, context);
        if (crucibleContent == null) return;

        int maxStack = crucibleContent.getMaxStackSize();
        int cycles = crucibleContent.getAmount() / maxStack;
        int spare = crucibleContent.getAmount() % maxStack;
        for (int i = 0; i < cycles; i++) {
            drops.add(crucibleContent.asQuantity(maxStack));
        }

        drops.add(crucibleContent.asQuantity(spare));
    }
    //endregion

    @Override
    public void write(@NotNull PersistentDataContainer pdc) {
        RebarUtils.setNullable(pdc, PROCESSING_KEY, RebarSerializers.ITEM_STACK, crucibleContent);
    }

    @Override
    public boolean isAllowedFluid(@NotNull RebarFluid fluid) {
        return true;
    }

    @Override @MultiHandler(priorities = { EventPriority.NORMAL, EventPriority.MONITOR })
    public void onInteractedWith(@NotNull PlayerInteractEvent event, @NotNull EventPriority priority) {
        // Don't allow fluid to be manually inserted/removed
        if (event.useInteractedBlock() == Event.Result.DENY || PylonUtils.handleFluidTankRightClick(this, event, priority)) {
            return;
        }

        if (event.getPlayer().isSneaking()
            || event.getHand() != EquipmentSlot.HAND
            || event.getAction() != Action.RIGHT_CLICK_BLOCK
        ) {
            return;
        }

        ItemStack item = event.getPlayer().getInventory().getItemInMainHand();
        if (!CrucibleRecipe.isValid(item)) {
            return;
        }

        if (priority == EventPriority.NORMAL) {
            event.setUseItemInHand(Event.Result.DENY);
            return;
        }

        int amount = Math.min(item.getAmount(), spaceAvailable());
        if (amount == 0) {
            return;
        }

        if (crucibleContent == null) {
            this.crucibleContent = item.asOne();
            this.crucibleContent.setAmount(amount);
            item.subtract(amount);
        } else if (crucibleContent.isSimilar(item)) {
            this.crucibleContent.add(amount);
            item.subtract(amount);
        }
    }

    public void clearInventory() {
        this.crucibleContent = null;
    }

    public boolean tryDoRecipe() {
        if (crucibleContent == null || getHeatFactor() == null) {
            return false;
        }

        for (CrucibleRecipe recipe : CrucibleRecipe.RECIPE_TYPE.getRecipes()) {
            if (recipe.matches(crucibleContent)) {
                doRecipe(recipe);
                return true;
            }
        }

        return false;
    }

    private void doRecipe(@NotNull CrucibleRecipe recipe) {
        if (getFluidType() != null && !recipe.output().fluid().equals(getFluidType())) {
            return;
        }

        if (getFluidSpaceRemaining() < recipe.output().amount()) {
            return;
        }

        FluidWithAmount fluid = recipe.output();

        setFluidType(fluid.fluid());
        addFluid(fluid.amount());

        new ParticleBuilder(Particle.CAMPFIRE_COSY_SMOKE)
                .count(20)
                .speed(0.05)
                .location(getBlock().getLocation().toCenterLocation())
                .spawn();

        new ParticleBuilder(Particle.LAVA)
                .count(10)
                .location(getBlock().getLocation().toCenterLocation())
                .spawn();

        this.crucibleContent.subtract();
        if (crucibleContent.isEmpty()) {
            clearInventory();
        }
    }

    @Override @MultiHandler(priorities = EventPriority.LOWEST)
    public void onCauldronLevelChange(@NotNull CauldronLevelChangeEvent event, @NotNull EventPriority priority) {
        event.setCancelled(true);
    }

    @Override
    public Vector3d fluidDisplayTranslation() {
        return new Vector3d(0, -0.2, 0);
    }

    @Override
    public Vector3d fluidDisplayScale() {
        return new Vector3d(0.9, 0.65, 0.9);
    }

    @Override
    public @NotNull WailaDisplay getWaila(@NotNull Player player) {
        return WailaDisplay.of(this, player)
                .add(ProgressBar.fluidContentsWithName(
                        getFluidType(),
                        getFluidCapacity(),
                        getFluidAmount()
                ))
                .add(crucibleContent == null
                        ? Component.translatable("pylon.item.crucible.empty")
                        : crucibleContent.effectiveName()
                                .append(Component.text(" x"))
                                .append(Component.text(crucibleContent.getAmount()))
                );
    }

    //region Tick handling
    @Override
    public void tick() {
        boolean heated = getHeatFactor() != null;
        if (heated != this.heated) {
            this.heated = heated;
            refreshBlockTextureItem();
        }

        tryDoRecipe();
    }

    @Override
    public int getTickInterval() {
        if (crucibleContent == null) {
            return smeltTime; // minimize ticking when empty
        }

        Integer heatFactor = getHeatFactor();
        if (heatFactor == null) {
            return smeltTime; // probably won't even work be operating in such scenario
        }

        // stronger heat factor -> faster smelting
        return smeltTime / heatFactor;
    }

    //endregion

    @Override
    public void postInitialise() {
        createLogisticGroup("input", LogisticGroupType.INPUT, new LogisticSlot() {
            @Override
            public boolean canSet(@Nullable ItemStack stack, long amount) {
                return stack != null && CrucibleRecipe.isValid(stack) && amount < getMaxAmount(stack);
            }

            @Override
            public @Nullable ItemStack getItemStack() {
                return crucibleContent;
            }

            @Override
            public long getAmount() {
                return crucibleContent != null ? crucibleContent.getAmount() : 0;
            }

            @Override
            public long getMaxAmount(@NotNull ItemStack stack) {
                return CrucibleRecipe.isValid(stack) ? stack.getMaxStackSize() : 0;
            }

            @Override
            public void set(@Nullable ItemStack stack, long amount) {
                crucibleContent = stack;
                if (stack != null && amount < getMaxAmount(stack)) {
                    crucibleContent.setAmount((int) amount);
                }
            }
        });
    }

    //region Heat handling
    public interface HeatedBlock extends Keyed {
        int heatGenerated();
    }

    @Override
    public @NotNull Map<String, Pair<String, Integer>> getBlockTextureProperties() {
        var properties = super.getBlockTextureProperties();
        properties.put("heated", new Pair<>(String.valueOf(heated), 2));
        return properties;
    }

    public @Nullable Integer getHeatFactor() {
        return getHeatFactor(getBlock());
    }

    public static @Nullable Integer getHeatFactor(@NotNull Block block) {
        Block below = block.getRelative(BlockFace.DOWN);
        var pylonBlock = BlockStorage.get(below);
        if (pylonBlock != null) {
            if (pylonBlock instanceof HeatedBlock heatedBlock) {
                return heatedBlock.heatGenerated();
            }

            return null;
        }

        BlockData belowData = below.getBlockData();
        Integer heat = null;
        for (var entry : VANILLA_BLOCK_HEAT_MAP.entrySet()) {
            if (belowData.matches(entry.getKey()) && (heat == null || entry.getValue() > heat)) {
                heat = entry.getValue();
            }
        }

        return heat;
    }
    //endregion
}
