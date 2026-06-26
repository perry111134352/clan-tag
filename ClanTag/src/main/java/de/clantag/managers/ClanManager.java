package de.clantag.managers;

import de.clantag.ClanTagPlugin;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.*;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class ClanManager {

    private final ClanTagPlugin plugin;
    private final File dataFile;

    /** clanName (lowercase) → Clan */
    private final Map<String, Clan> clans = new HashMap<>();
    /** playerUUID → clanName (lowercase) */
    private final Map<UUID, String> playerClan = new HashMap<>();
    /** invited player UUID → clanName (lowercase) */
    private final Map<UUID, String> pendingInvites = new HashMap<>();

    public ClanManager(ClanTagPlugin plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "clans.yml");
    }

    // ──────────────── CRUD ────────────────

    public boolean createClan(Player leader, String clanName, String tag) {
        String key = clanName.toLowerCase();
        if (clans.containsKey(key)) return false;
        if (playerClan.containsKey(leader.getUniqueId())) return false;

        Clan clan = new Clan(clanName, tag.toUpperCase(), leader.getUniqueId());
        clans.put(key, clan);
        playerClan.put(leader.getUniqueId(), key);
        applyTag(leader, clan);
        save();
        return true;
    }

    public void invitePlayer(Player invitee, String clanKey) {
        pendingInvites.put(invitee.getUniqueId(), clanKey);
    }

    public boolean acceptInvite(Player player) {
        String clanKey = pendingInvites.remove(player.getUniqueId());
        if (clanKey == null) return false;
        Clan clan = clans.get(clanKey);
        if (clan == null) return false;
        clan.addMember(player.getUniqueId());
        playerClan.put(player.getUniqueId(), clanKey);
        applyTag(player, clan);
        save();
        return true;
    }

    public boolean leaveClan(Player player) {
        String clanKey = playerClan.remove(player.getUniqueId());
        if (clanKey == null) return false;
        Clan clan = clans.get(clanKey);
        if (clan == null) return false;
        clan.removeMember(player.getUniqueId());

        // If leader leaves and clan is now empty, disband
        if (clan.getMembers().isEmpty()) {
            clans.remove(clanKey);
        } else if (clan.getLeader().equals(player.getUniqueId())) {
            // Pass leadership to first remaining member
            UUID newLeader = clan.getMembers().iterator().next();
            // Clan class doesn't expose setLeader, so we rebuild — simpler: just promote inline
            // We keep Clan immutable-ish; promote via reflection-free workaround:
            rebuildLeader(clan, newLeader);
        }

        removeTag(player);
        save();
        return true;
    }

    private void rebuildLeader(Clan clan, UUID newLeader) {
        // Replace the clan object (name & tag stay the same)
        String key = clan.getName().toLowerCase();
        Clan updated = new Clan(clan.getName(), clan.getTag(), newLeader, clan.getMembers());
        clans.put(key, updated);
    }

    // ──────────────── Queries ────────────────

    public Clan getClanOf(Player player) {
        String key = playerClan.get(player.getUniqueId());
        return key == null ? null : clans.get(key);
    }

    public Clan getClanOf(UUID uuid) {
        String key = playerClan.get(uuid);
        return key == null ? null : clans.get(key);
    }

    public boolean hasPendingInvite(Player player) {
        return pendingInvites.containsKey(player.getUniqueId());
    }

    public String getPendingClanName(Player player) {
        String key = pendingInvites.get(player.getUniqueId());
        if (key == null) return null;
        Clan clan = clans.get(key);
        return clan == null ? null : clan.getName();
    }

    // ──────────────── Scoreboard / Tab ────────────────

    /**
     * Applies the clan tag as a scoreboard team prefix so it appears
     * above the head, in tab list, and in chat (via ChatListener).
     */
    public void applyTag(Player player, Clan clan) {
        Scoreboard board = getOrCreateBoard(player);
        String teamName = "clan_" + clan.getTag(); // max 16 chars fine
        Team team = board.getTeam(teamName);
        if (team == null) team = board.registerNewTeam(teamName);
        team.setPrefix("§6[" + clan.getTag() + "]§r ");
        team.addEntry(player.getName());
        player.setScoreboard(board);
    }

    public void removeTag(Player player) {
        Scoreboard board = player.getScoreboard();
        Team team = board.getEntryTeam(player.getName());
        if (team != null) team.removeEntry(player.getName());
        player.setScoreboard(plugin.getServer().getScoreboardManager().getMainScoreboard());
    }

    /** Re-applies tag when a player joins (data loaded from file). */
    public void reapplyTagOnJoin(Player player) {
        Clan clan = getClanOf(player);
        if (clan != null) applyTag(player, clan);
    }

    private Scoreboard getOrCreateBoard(Player player) {
        Scoreboard board = player.getScoreboard();
        // If they have the server default board, give them a fresh one
        if (board == plugin.getServer().getScoreboardManager().getMainScoreboard()) {
            board = plugin.getServer().getScoreboardManager().getNewScoreboard();
        }
        return board;
    }

    // ──────────────── Persistence ────────────────

    public void save() {
        YamlConfiguration cfg = new YamlConfiguration();
        for (Map.Entry<String, Clan> entry : clans.entrySet()) {
            String key = "clans." + entry.getKey();
            Clan clan = entry.getValue();
            cfg.set(key + ".name", clan.getName());
            cfg.set(key + ".tag", clan.getTag());
            cfg.set(key + ".leader", clan.getLeader().toString());
            List<String> members = new ArrayList<>();
            for (UUID uuid : clan.getMembers()) members.add(uuid.toString());
            cfg.set(key + ".members", members);
        }
        try {
            cfg.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save clans.yml: " + e.getMessage());
        }
    }

    public void load() {
        if (!dataFile.exists()) return;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(dataFile);
        if (!cfg.isConfigurationSection("clans")) return;

        for (String key : cfg.getConfigurationSection("clans").getKeys(false)) {
            String path = "clans." + key;
            String name   = cfg.getString(path + ".name");
            String tag    = cfg.getString(path + ".tag");
            UUID leader   = UUID.fromString(cfg.getString(path + ".leader"));
            List<String> rawMembers = cfg.getStringList(path + ".members");
            Set<UUID> members = new HashSet<>();
            for (String s : rawMembers) members.add(UUID.fromString(s));

            Clan clan = new Clan(name, tag, leader, members);
            clans.put(key, clan);
            for (UUID uuid : members) playerClan.put(uuid, key);
        }
        plugin.getLogger().info("Loaded " + clans.size() + " clan(s).");
    }
}
