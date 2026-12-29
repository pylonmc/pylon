package io.github.pylonmc.pylon.smoketest;

import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Level;

public final class PylonStartupTest extends JavaPlugin {

    @Override
    public void onEnable() {
        getServer().getScheduler().runTask(this, getServer()::shutdown);

        Plugin pylon = getServer().getPluginManager().getPlugin("Pylon");
        try {
            boolean enabled = pylon != null && pylon.isEnabled();
            Files.writeString(Path.of("startup-test-result"), Boolean.toString(enabled));
            getLogger().info("Pylon enabled state: " + enabled);
        } catch (IOException exception) {
            getLogger().log(Level.SEVERE, "Unable to record Pylon startup test result", exception);
        }
    }
}
