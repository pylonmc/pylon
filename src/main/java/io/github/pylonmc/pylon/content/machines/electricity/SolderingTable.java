package io.github.pylonmc.pylon.content.machines.electricity;

import com.google.common.base.Preconditions;
import io.github.pylonmc.pylon.PylonItems;
import io.github.pylonmc.pylon.PylonKeys;
import io.github.pylonmc.pylon.recipes.SolderingTableRecipe;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockBreakContext;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.*;
import io.github.pylonmc.rebar.datatypes.RebarSerializers;
import io.github.pylonmc.rebar.entity.display.ItemDisplayBuilder;
import io.github.pylonmc.rebar.entity.display.transform.TransformBuilder;
import io.github.pylonmc.rebar.item.ItemTypeWrapper;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder;
import io.github.pylonmc.rebar.logistics.LogisticGroupType;
import io.github.pylonmc.rebar.recipe.ingredient.ItemChoice;
import io.github.pylonmc.rebar.util.MachineUpdateReason;
import io.github.pylonmc.rebar.util.RebarUtils;
import io.github.pylonmc.rebar.util.gui.GuiItems;
import io.papermc.paper.persistence.PersistentDataKey;
import java.util.Map;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import xyz.xenondevs.invui.gui.Gui;
import xyz.xenondevs.invui.inventory.VirtualInventory;
import xyz.xenondevs.invui.inventory.event.ItemPreUpdateEvent;
import xyz.xenondevs.invui.inventory.event.UpdateReason;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;

public class SolderingTable extends RebarBlock implements
        DirectionalRebarBlock,
        EntityHolderRebarBlock,
        GuiRebarBlock,
        VirtualInventoryRebarBlock,
        LogisticRebarBlock {

    private final VirtualInventory pcbInventory = new VirtualInventory(1);
    private final VirtualInventory solderInventory = new VirtualInventory(1);
    private final VirtualInventory solderingIronInventory = new VirtualInventory(1);
    private final VirtualInventory outputInventory = new VirtualInventory(1);
    private final VirtualInventory ingredientsInventory = new VirtualInventory(5 * 5);

    private static final PersistentDataKey<SolderingTableRecipe> RECIPE_KEY = PersistentDataKey.of(
            pylonKey("recipe"),
            RebarSerializers.REBAR_RECIPE.recipeTypeFrom(SolderingTableRecipe.class, SolderingTableRecipe.RECIPE_TYPE)
    );
    private @Nullable SolderingTableRecipe recipe;

    @SuppressWarnings("unused")
    public SolderingTable(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        setFacing(context.getFacing());

        Location startLocation = getBlock().getLocation().add(0.5, 1, 0.5);
        Quaternionf facingQuat = new Quaternionf().lookAlong(getFacing().getDirection().toVector3f(), new Vector3f(0, 1, 0));
        Vector3f gridUnitX = new Vector3f(1f / 7, 0, 0);
        Vector3f gridUnitY = new Vector3f(0, 0, 1f / 7);
        for (int slot = 0; slot < 5 * 5; slot++) {
            int gridX = slot % 5;
            int gridY = slot / 5;
            Vector3f relative = gridUnitX.mul(gridX - 2, new Vector3f()).add(gridUnitY.mul(gridY - 2, new Vector3f()));
            relative.rotate(facingQuat);
            addEntity("slot_display_" + slot, new ItemDisplayBuilder()
                    .transformation(new TransformBuilder()
                            .lookAlong(getFacing())
                            .lookAlong(BlockFace.UP)
                            .scale(1f / 7))
                    .build(startLocation.clone().add(Vector.fromJOML(relative))));
        }
    }

    @SuppressWarnings("unused")
    public SolderingTable(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
        recipe = pdc.get(RECIPE_KEY);
    }

    @Override
    public void write(@NotNull PersistentDataContainer pdc) {
        RebarUtils.setNullable(pdc, RECIPE_KEY, recipe);
    }

    @Override
    public void postInitialise() {
        createLogisticGroup("pcb", LogisticGroupType.INPUT, pcbInventory);
        createLogisticGroup("solder", LogisticGroupType.INPUT, solderInventory);
        createLogisticGroup("soldering-iron", LogisticGroupType.BOTH, solderingIronInventory);
        createLogisticGroup("output", LogisticGroupType.OUTPUT, outputInventory);
        createLogisticGroup("ingredients", LogisticGroupType.INPUT, ingredientsInventory);
        outputInventory.addPreUpdateHandler(RebarUtils.DISALLOW_PLAYERS_FROM_ADDING_ITEMS_HANDLER);
        solderInventory.addPreUpdateHandler(specificItemAllowed(ItemTypeWrapper.of(PylonItems.SOLDER)));
        solderingIronInventory.addPreUpdateHandler(specificItemAllowed(ItemTypeWrapper.of(PylonItems.REDSTONE_SOLDERING_IRON)));
        pcbInventory.addPreUpdateHandler(specificItemAllowed(ItemTypeWrapper.of(PylonItems.PRINTED_CIRCUIT_BOARD)));
        ingredientsInventory.addPostUpdateHandler(event -> {
            if (event.getUpdateReason() instanceof MachineUpdateReason) return;
            tryNewRecipe();
        });
        solderInventory.addPostUpdateHandler(event -> {
            if (event.getUpdateReason() instanceof MachineUpdateReason) return;
            tryNewRecipe();
        });
        solderingIronInventory.addPostUpdateHandler(event -> {
            if (event.getUpdateReason() instanceof MachineUpdateReason) return;
            tryNewRecipe();
        });
        pcbInventory.addPostUpdateHandler(event -> {
            if (event.getUpdateReason() instanceof MachineUpdateReason) return;
            tryNewRecipe();
        });
        outputInventory.addPostUpdateHandler(_ -> {
            Preconditions.checkNotNull(recipe, "This should never happen");
            RebarUtils.consumeItemMachine(pcbInventory, 0);
            RebarUtils.consumeItemMachine(solderInventory, 0, recipe.solderAmount());
            for (int slot = 0; slot < 5 * 5; slot++) {
                RebarUtils.consumeItemMachine(ingredientsInventory, slot);
            }
            ItemStack solderingIron = solderingIronInventory.getUnsafeItem(0);
            RebarUtils.damageItem(solderingIron, recipe.solderAmount(), getBlock().getWorld());
            solderingIronInventory.forceSetItem(UpdateReason.SUPPRESSED, 0, solderingIron);
            tryNewRecipe();
        });

        ingredientsInventory.addPostUpdateHandler(event -> {
            ItemDisplay display = getHeldEntityOrThrow(ItemDisplay.class, "slot_display_" + event.getSlot());
            display.setItemStack(event.getNewItem());
        });
    }

    private Consumer<ItemPreUpdateEvent> specificItemAllowed(ItemTypeWrapper wrapper) {
        return event -> {
            ItemStack newItem = event.getNewItem();
            if (newItem == null) return;
            if (!wrapper.matches(newItem)) {
                event.setCancelled(true);
            }
        };
    }

    private void tryNewRecipe() {
        if (recipe != null && tryRecipe(recipe)) {
            outputInventory.setItem(UpdateReason.SUPPRESSED, 0, recipe.result());
            return;
        }
        recipe = null;
        outputInventory.setItem(UpdateReason.SUPPRESSED, 0, null);
        for (SolderingTableRecipe recipe : SolderingTableRecipe.RECIPE_TYPE) {
            if (tryRecipe(recipe)) {
                this.recipe = recipe;
                outputInventory.setItem(UpdateReason.SUPPRESSED, 0, recipe.result());
                break;
            }
        }
    }

    private boolean tryRecipe(SolderingTableRecipe recipe) {
        if (solderingIronInventory.isEmpty()) return false;
        if (!RebarItem.isRebarItem(pcbInventory.getUnsafeItem(0), PylonKeys.PRINTED_CIRCUIT_BOARD)) return false;
        if (solderInventory.getItemAmount(0) < recipe.solderAmount()) return false;
        for (int i = 0; i < 5 * 5; i++) {
            ItemChoice choice = recipe.ingredients().get(i);
            ItemStack item = ingredientsInventory.getUnsafeItem(i);
            if (choice == null) {
                if (item != null) return false;
                else continue;
            }
            if (!choice.matches(item)) return false;
        }
        return true;
    }

    @Override
    public boolean onPreBlockBreak(@NotNull BlockBreakContext context) {
        outputInventory.forceSetItem(UpdateReason.SUPPRESSED, 0, null);
        return true;
    }

    @Override
    public @NotNull Map<@NotNull String, @NotNull VirtualInventory> getVirtualInventories() {
        return Map.of(
                "pcb", pcbInventory,
                "solder", solderInventory,
                "soldering-iron", solderingIronInventory,
                "ingredients", ingredientsInventory,
                "output", outputInventory
        );
    }

    private static final ItemStackBuilder PCB_BORDER = ItemStackBuilder.gui(Material.GREEN_STAINED_GLASS_PANE, pylonKey("pcb"))
            .name(Component.translatable("pylon.inventory.pcb"));

    private static final ItemStackBuilder SOLDER_BORDER = ItemStackBuilder.gui(Material.WHITE_STAINED_GLASS_PANE, pylonKey("solder"))
            .name(Component.translatable("pylon.inventory.solder"));

    private static final ItemStackBuilder SOLDERING_IRON_BORDER = ItemStackBuilder.gui(Material.RED_STAINED_GLASS_PANE, pylonKey("soldering_iron"))
            .name(Component.translatable("pylon.inventory.soldering-iron"));

    @Override
    public @NotNull Gui createGui() {
        return Gui.builder()
                .setStructure(
                        "p P i i i i i O o",
                        "P P i i i i i O O",
                        "# # i i i i i # #",
                        "S S i i i i i R R",
                        "s S i i i i i R r"
                )
                .addIngredient('#', GuiItems.background())
                .addIngredient('i', ingredientsInventory)
                .addIngredient('p', pcbInventory)
                .addIngredient('P', PCB_BORDER)
                .addIngredient('s', solderInventory)
                .addIngredient('S', SOLDER_BORDER)
                .addIngredient('o', outputInventory)
                .addIngredient('O', GuiItems.output())
                .addIngredient('r', solderingIronInventory)
                .addIngredient('R', SOLDERING_IRON_BORDER)
                .build();
    }
}