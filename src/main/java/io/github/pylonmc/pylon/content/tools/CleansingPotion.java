package io.github.pylonmc.pylon.content.tools;

import io.github.pylonmc.rebar.event.api.annotation.MultiHandler;
import io.github.pylonmc.rebar.item.RebarItem;
import io.github.pylonmc.rebar.item.interfaces.SplashPotionRebarItemHandler;
import org.bukkit.OfflinePlayer;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.ZombieVillager;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import static java.util.Objects.requireNonNull;

public class CleansingPotion extends RebarItem implements SplashPotionRebarItemHandler {

    public CleansingPotion(@NotNull ItemStack stack) {
        super(stack);
    }

    @Override @MultiHandler(priorities = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPotionSplash(@NotNull PotionSplashEvent event, @NotNull EventPriority priority) {
        for (LivingEntity entity : event.getAffectedEntities()) {
            if (entity instanceof ZombieVillager villager) {
                // Convert to regular villager
                villager.setConversionTime(0, true);
                if (event.getEntity().getShooter() instanceof OfflinePlayer player) {
                    // This has to be done after setting the conversion time, otherwise it has no effect
                    villager.setConversionPlayer(player);
                }
                villager.heal(requireNonNull(villager.getAttribute(Attribute.MAX_HEALTH)).getValue());
            }
        }
    }
}
