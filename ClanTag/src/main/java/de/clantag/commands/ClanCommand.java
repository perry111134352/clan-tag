package de.clantag.commands;

import de.clantag.ClanTagPlugin;
import de.clantag.managers.Clan;
import de.clantag.managers.ClanManager;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ClanCommand implements CommandExecutor {

    private final ClanTagPlugin plugin;
    private final ClanManager clanManager;

    public ClanCommand(ClanTagPlugin plugin, ClanManager clanManager) {
        this.plugin = plugin;
        this.clanManager = clanManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cNur Spieler können diesen Befehl benutzen.");
            return true;
        }

        if (args.length == 0) {
            sendHelp(player);
            return true;
        }

        switch (args[0].toLowerCase()) {

            case "create" -> {
                // /clan create <Name> <Tag>
                if (args.length < 3) {
                    player.sendMessage("§cVerwendung: /clan create <Name> <Tag>");
                    return true;
                }
                String clanName = args[1];
                String tag = args[2];

                if (clanName.length() > 20) {
                    player.sendMessage("§cDer Clan-Name darf maximal 20 Zeichen lang sein.");
                    return true;
                }
                if (tag.length() > 5) {
                    player.sendMessage("§cDer Tag darf maximal 5 Zeichen lang sein.");
                    return true;
                }
                if (!tag.matches("[A-Za-z0-9]+")) {
                    player.sendMessage("§cDer Tag darf nur Buchstaben und Zahlen enthalten.");
                    return true;
                }
                if (clanManager.getClanOf(player) != null) {
                    player.sendMessage("§cDu bist bereits in einem Clan.");
                    return true;
                }

                boolean created = clanManager.createClan(player, clanName, tag);
                if (created) {
                    player.sendMessage("§aClan §6" + clanName + " §a[§6" + tag.toUpperCase() + "§a] wurde erstellt!");
                } else {
                    player.sendMessage("§cEin Clan mit diesem Namen existiert bereits.");
                }
            }

            case "invite" -> {
                // /clan invite <Spielername>
                if (args.length < 2) {
                    player.sendMessage("§cVerwendung: /clan invite <Spielername>");
                    return true;
                }
                Clan clan = clanManager.getClanOf(player);
                if (clan == null) {
                    player.sendMessage("§cDu bist in keinem Clan.");
                    return true;
                }
                if (!clan.getLeader().equals(player.getUniqueId())) {
                    player.sendMessage("§cNur der Clan-Leader kann Spieler einladen.");
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) {
                    player.sendMessage("§cDieser Spieler ist nicht online.");
                    return true;
                }
                if (target.equals(player)) {
                    player.sendMessage("§cDu kannst dich nicht selbst einladen.");
                    return true;
                }
                if (clanManager.getClanOf(target) != null) {
                    player.sendMessage("§c" + target.getName() + " ist bereits in einem Clan.");
                    return true;
                }

                clanManager.invitePlayer(target, clan.getName().toLowerCase());
                player.sendMessage("§aEinladung an §6" + target.getName() + " §agesendet.");
                target.sendMessage("§6" + player.getName() + " §ahat dich in den Clan §6" + clan.getName()
                        + " §a[§6" + clan.getTag() + "§a] eingeladen. Tippe §e/clan accept §aum beizutreten.");
            }

            case "accept" -> {
                // /clan accept
                if (!clanManager.hasPendingInvite(player)) {
                    player.sendMessage("§cDu hast keine ausstehende Einladung.");
                    return true;
                }
                String clanName = clanManager.getPendingClanName(player);
                boolean joined = clanManager.acceptInvite(player);
                if (joined) {
                    player.sendMessage("§aDu bist dem Clan §6" + clanName + " §abeigetreten!");
                    // notify online members
                    Clan clan = clanManager.getClanOf(player);
                    if (clan != null) {
                        for (java.util.UUID memberUuid : clan.getMembers()) {
                            Player member = Bukkit.getPlayer(memberUuid);
                            if (member != null && !member.equals(player)) {
                                member.sendMessage("§6" + player.getName() + " §aist dem Clan beigetreten.");
                            }
                        }
                    }
                } else {
                    player.sendMessage("§cFehler beim Beitreten des Clans.");
                }
            }

            case "leave" -> {
                // /clan leave
                Clan clan = clanManager.getClanOf(player);
                if (clan == null) {
                    player.sendMessage("§cDu bist in keinem Clan.");
                    return true;
                }
                String clanName = clan.getName();
                boolean left = clanManager.leaveClan(player);
                if (left) {
                    player.sendMessage("§aDu hast den Clan §6" + clanName + " §averlassen.");
                    // notify remaining online members
                    Clan updatedClan = clanManager.getClanOf(player); // null now
                    // We need to notify manually — fetch remaining members from clan obj before leave
                    // Already done above; notify via a cached name lookup isn't possible cleanly here,
                    // so we broadcast to online players in that clan key
                    for (Player online : Bukkit.getOnlinePlayers()) {
                        Clan oc = clanManager.getClanOf(online);
                        if (oc != null && oc.getName().equalsIgnoreCase(clanName)) {
                            online.sendMessage("§6" + player.getName() + " §chat den Clan verlassen.");
                        }
                    }
                } else {
                    player.sendMessage("§cFehler beim Verlassen des Clans.");
                }
            }

            default -> sendHelp(player);
        }

        return true;
    }

    private void sendHelp(Player player) {
        player.sendMessage("§6§l── ClanTag Befehle ──");
        player.sendMessage("§e/clan create <Name> <Tag> §7– Erstelle einen Clan");
        player.sendMessage("§e/clan invite <Spieler> §7– Lade einen Spieler ein");
        player.sendMessage("§e/clan accept §7– Einladung annehmen");
        player.sendMessage("§e/clan leave §7– Clan verlassen");
    }
}
