package br.survival.asas;

import org.bukkit.NamespacedKey;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class AsasPlugin extends JavaPlugin {

    private FlightTask task;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        WingsItems items = new WingsItems(this, new NamespacedKey(this, "wings_level"));
        task = new FlightTask(this, items);
        task.runTaskTimer(this, 20L, FlightTask.INTERVAL);

        getServer().getPluginManager().registerEvents(new WingsListener(items, task), this);

        AsasCommand command = new AsasCommand(this, items);
        PluginCommand pc = getCommand("asas");
        if (pc != null) {
            pc.setExecutor(command);
            pc.setTabCompleter(command);
        }
        getLogger().info("Asas carregado.");
    }

    @Override
    public void onDisable() {
        if (task != null) {
            task.releaseAll();
        }
    }
}
