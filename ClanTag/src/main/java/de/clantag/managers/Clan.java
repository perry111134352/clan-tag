package de.clantag.managers;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class Clan {

    private final String name;
    private final String tag;
    private UUID leader;
    private final Set<UUID> members;

    public Clan(String name, String tag, UUID leader) {
        this.name = name;
        this.tag = tag;
        this.leader = leader;
        this.members = new HashSet<>();
        members.add(leader);
    }

    public Clan(String name, String tag, UUID leader, Set<UUID> members) {
        this.name = name;
        this.tag = tag;
        this.leader = leader;
        this.members = new HashSet<>(members);
    }

    public String getName() { return name; }
    public String getTag()  { return tag; }
    public UUID getLeader() { return leader; }
    public Set<UUID> getMembers() { return members; }

    public void addMember(UUID uuid)    { members.add(uuid); }
    public void removeMember(UUID uuid) { members.remove(uuid); }
    public boolean hasMember(UUID uuid) { return members.contains(uuid); }

    /** Formatted tag shown in chat / tab, e.g. §6[ECL]§r */
    public String getFormattedTag() {
        return "§6[" + tag + "]§r ";
    }
}
