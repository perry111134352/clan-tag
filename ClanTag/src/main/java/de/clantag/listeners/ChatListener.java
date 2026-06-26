package de.clantag.listeners;

import de.clantag.managers.Clan;
import de.clantag.managers.ClanManager;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

public class ChatListener implements Listener {

    private final ClanManager clanManager;

    public ChatListener(ClanManager clanManager) {
        this.clanManager = clanManager;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onChat(AsyncChatEvent event) {
        Clan clan = clanManager.getClanOf(event.getPlayer());
        if (clan == null) return;

        // Build the tag component and prepend it to the display name used in chat
        Component tagComponent = LegacyComponentSerializer.legacyAmpersand()
                .deserialize("&6[" + clan.getTag() + "]&r ");

        Component originalName = event.getPlayer().displayName();
        event.renderer((source, sourceDisplayName, message, viewer) ->
                tagComponent
                        .append(sourceDisplayName)
                        .append(Component.text(": "))
                        .append(message)
        );
    }
}
