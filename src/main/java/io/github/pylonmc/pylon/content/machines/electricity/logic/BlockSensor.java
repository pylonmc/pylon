package io.github.pylonmc.pylon.content.machines.electricity.logic;

import com.google.common.collect.ImmutableSet;
import io.github.pylonmc.pylon.PylonConfig;
import io.github.pylonmc.rebar.block.BlockChoice;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.block.interfaces.ConfirmationDialogGuiRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.DirectionalRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.RebarMultiblock;
import io.github.pylonmc.rebar.block.interfaces.SimpleElectricRebarBlock;
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter;
import io.github.pylonmc.rebar.datatypes.RebarSerializers;
import io.github.pylonmc.rebar.electricity.nodes.ElectricNodeType;
import io.github.pylonmc.rebar.electricity.nodes.ElectricPortSpec;
import io.github.pylonmc.rebar.i18n.RebarArgument;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat;
import io.github.pylonmc.rebar.util.position.ChunkPosition;
import io.github.pylonmc.rebar.waila.WailaDisplay;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.persistence.PersistentDataKey;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import lombok.Getter;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import static io.github.pylonmc.pylon.util.PylonUtils.pylonKey;

public class BlockSensor extends RebarBlock implements
        DirectionalRebarBlock,
        ConfirmationDialogGuiRebarBlock,
        RebarMultiblock,
        SimpleElectricRebarBlock {

    public static class Item extends RebarItem {

        @SuppressWarnings("unused")
        public Item(@NotNull ItemStack stack) {
            super(stack);
        }

        @Override
        public @NotNull List<@NotNull RebarArgument> getPlaceholders() {
            return List.of(RebarArgument.of("power", UnitFormat.WATTS.format(PylonConfig.MIN_LOGIC_POWER).selectPrefixAndRescale().decimalPlaces(2)));
        }
    }

    private static final PersistentDataKey<List<String>> SELECTORS_KEY = PersistentDataKey.of(
            pylonKey("selectors"),
            RebarSerializers.LIST.listTypeFrom(RebarSerializers.STRING)
    );
    @Getter
    private final List<String> selectors = new ArrayList<>();

    private BlockChoice choice = BlockChoice.empty();

    @SuppressWarnings("unused")
    public BlockSensor(@NotNull Block block, @NotNull BlockCreateContext context) {
        super(block, context);
        setFacing(context.getFacingVertical());
        addElectricPort(new ElectricPortSpec(createSimpleElectricNode(ElectricNodeType.PRODUCER), getFacing()).material(Material.ORANGE_CONCRETE));
    }

    @SuppressWarnings({"unused", "DataFlowIssue"})
    public BlockSensor(@NotNull Block block, @NotNull PersistentDataContainer pdc) {
        super(block, pdc);
        refreshChoice(pdc.get(SELECTORS_KEY));
    }

    @Override
    public void write(@NotNull PersistentDataContainer pdc) {
        pdc.set(SELECTORS_KEY, selectors);
    }

    public @NotNull Block getDetectedBlock() {
        return getBlock().getRelative(getFacing().getOppositeFace());
    }

    @Override
    public boolean checkFormed() {
        return true;
    }

    @Override
    public @NotNull Set<@NotNull ChunkPosition> getChunksOccupied() {
        return ImmutableSet.of(new ChunkPosition(getBlock()), new ChunkPosition(getDetectedBlock()));
    }

    @Override
    public boolean isPartOfMultiblock(@NotNull Block otherBlock) {
        return otherBlock.equals(getDetectedBlock());
    }

    @Override
    public void onMultiblockRefreshed() {
        if (choice.matches(getDetectedBlock())) {
            setPowerProduced(PylonConfig.MIN_LOGIC_POWER);
        } else {
            setPowerProduced(0);
        }
    }

    @Override
    public void onMultiblockFormed() {
        onMultiblockRefreshed();
    }

    private void refreshChoice(List<String> selectors) {
        choice = BlockChoice.empty();
        for (String selector : selectors) {
            choice = choice.plus(ConfigAdapter.BLOCK_CHOICE.convert(selector));
        }

        this.selectors.clear();
        this.selectors.addAll(selectors);
    }

    private static final Pattern PIPE = Pattern.compile("\\s*\\|\\s*");

    @Override
    public @NotNull DialogBase createDialogBase() {
        return DialogBase.builder(getNameTranslationKey())
                .canCloseWithEscape(true)
                .inputs(List.of(
                        DialogInput.text("selectors", Component.translatable("pylon.gui.block-sensor.selector-hint"))
                                .initial(String.join(" | ", selectors))
                                .build()
                ))
                .build();
    }

    @Override
    public void onYesAction(@NotNull DialogResponseView response, @NotNull Audience audience) {
        BlockChoice oldChoice = choice;
        List<@NotNull String> candidates = Arrays.asList(PIPE.split(response.getText("selectors")));
        try {
            refreshChoice(candidates);
        } catch (Exception e) {
            choice = oldChoice;
            audience.sendMessage(Component.translatable("pylon.gui.invalid-selector"));
        }
    }

    @Override
    public @Nullable WailaDisplay getWaila(@NotNull Player player) {
        return WailaDisplay.of(this, player)
                .add(Component.translatable("pylon.gui.logic." + (getPowerProduced() > 0)));
    }
}