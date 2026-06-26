package de.clantag.listeners;

import de.clantag.managers.ClanManager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class JoinListener implements Listener {

    private final ClanManager clanManager;

    public JoinListener(ClanManager clanManager) {
        this.clanManager = clanManager;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        // Re-apply scoreboard prefix so the tag shows above the head and in tab
        clanManager.reapplyTagOnJoin(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        // Nothing needed – scoreboard state is per-session; persistence handled in save()
    }
}
