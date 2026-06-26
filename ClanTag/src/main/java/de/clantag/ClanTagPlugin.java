package de.clantag;

import de.clantag.commands.ClanCommand;
import de.clantag.listeners.ChatListener;
import de.clantag.listeners.JoinListener;
import de.clantag.managers.ClanManager;
import org.bukkit.plugin.java.JavaPlugin;

public class ClanTagPlugin extends JavaPlugin {

    private ClanManager clanManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        clanManager = new ClanManager(this);
        clanManager.load();

        getCommand("clan").setExecutor(new ClanCommand(this, clanManager));
        getServer().getPluginManager().registerEvents(new ChatListener(clanManager), this);
        getServer().getPluginManager().registerEvents(new JoinListener(clanManager), this);

        getLogger().info("ClanTag plugin enabled.");
    }

    @Override
    public void onDisable() {
        if (clanManager != null) {
            clanManager.save();
        }
        getLogger().info("ClanTag plugin disabled.");
    }
}
