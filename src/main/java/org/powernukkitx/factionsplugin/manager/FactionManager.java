package org.powernukkitx.factionsplugin.manager;

import org.powernukkitx.factionsplugin.FactionsPlugin;
import org.powernukkitx.factionsplugin.model.ClaimedChunk;
import org.powernukkitx.factionsplugin.model.Faction;
import org.powernukkitx.factionsplugin.model.Role;
import org.powernukkitx.utils.Config;

import java.util.*;

public class FactionManager {

    private final FactionsPlugin plugin;
    private final Config config;

    private final Map<String, Faction> factions = new HashMap<>();
    private final Map<UUID, String> memberIndex = new HashMap<>();
    private final Map<ClaimedChunk, String> claimIndex = new HashMap<>();

    private final Map<UUID, Long> lastEnteredChunk = new HashMap<>();
    private final Map<UUID, ClaimedChunk> lastKnownChunk = new HashMap<>();
    private final Map<UUID, ClaimedChunk> lastNotifiedChunk = new HashMap<>();
    private final Map<UUID, UUID> allyRequests = new HashMap<>();

    private final Set<UUID> factionChatToggled = new HashSet<>();

    public FactionManager(FactionsPlugin plugin) {
        this.plugin = plugin;
        this.config = new Config(plugin.getDataFolder() + "/factions.yml", Config.YAML);
        load();
    }


    private void load() {
        Map<String, Object> root = (Map<String, Object>) config.getAll();
        for (Map.Entry<String, Object> entry : root.entrySet()) {
            String factionName = entry.getKey();
            if (!(entry.getValue() instanceof Map)) {
                continue;
            }
            Map<String, Object> data = (Map<String, Object>) entry.getValue();

            String leaderRaw = String.valueOf(data.get("leader"));
            UUID leader;
            try {
                leader = UUID.fromString(leaderRaw);
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Skipping faction '" + factionName + "': invalid leader UUID.");
                continue;
            }

            Faction faction = new Faction(factionName, leader);

            Object membersObj = data.get("members");
            if (membersObj instanceof Map) {
                Map<String, Object> membersMap = (Map<String, Object>) membersObj;
                for (Map.Entry<String, Object> m : membersMap.entrySet()) {
                    UUID uuid = UUID.fromString(m.getKey());
                    Role role = Role.valueOf(String.valueOf(m.getValue()));
                    faction.getMembers().put(uuid, role);
                }
            }

            Object invitesObj = data.get("invites");
            if (invitesObj instanceof List) {
                for (Object o : (List<?>) invitesObj) {
                    faction.getInvites().add(UUID.fromString(String.valueOf(o)));
                }
            }

            Object claimsObj = data.get("claims");
            if (claimsObj instanceof List) {
                for (Object o : (List<?>) claimsObj) {
                    ClaimedChunk chunk = ClaimedChunk.deserialize(String.valueOf(o));
                    faction.addClaim(chunk);
                    claimIndex.put(chunk, factionName.toLowerCase());
                }
            }

            Object alliesObj = data.get("allies");
            if (alliesObj instanceof List) {
                for (Object o : (List<?>) alliesObj) {
                    faction.getAllies().add(String.valueOf(o).toLowerCase());
                }
            }

            Object enemiesObj = data.get("enemies");
            if (enemiesObj instanceof List) {
                for (Object o : (List<?>) enemiesObj) {
                    faction.getEnemies().add(String.valueOf(o).toLowerCase());
                }
            }

            Object homeObj = data.get("home");
            if (homeObj instanceof Map) {
                Map<String, Object> homeMap = (Map<String, Object>) homeObj;
                String level = String.valueOf(homeMap.get("level"));
                double x = Double.parseDouble(String.valueOf(homeMap.get("x")));
                double y = Double.parseDouble(String.valueOf(homeMap.get("y")));
                double z = Double.parseDouble(String.valueOf(homeMap.get("z")));
                faction.setHome(level, x, y, z);
            }

            // Load strength
            Object strengthObj = data.get("strength");
            if (strengthObj instanceof Number) {
                faction.setStrength(((Number) strengthObj).intValue());
            } else {
                faction.setStrength(100);
            }

            factions.put(factionName.toLowerCase(), faction);
            for (UUID uuid : faction.getMembers().keySet()) {
                memberIndex.put(uuid, factionName.toLowerCase());
            }
        }
    }

    public void save() {
        for (String key : config.getKeys()) {
            config.remove(key);
        }

        for (Faction faction : factions.values()) {
            String name = faction.getName();
            config.set(name + ".leader", String.valueOf(faction.getLeader()));
            config.set(name + ".strength", faction.getStrength());

            Map<String, String> membersMap = new HashMap<>();
            for (Map.Entry<UUID, Role> entry : faction.getMembers().entrySet()) {
                membersMap.put(entry.getKey().toString(), entry.getValue().name());
            }
            config.set(name + ".members", membersMap);

            List<String> invites = faction.getInvites().stream().map(UUID::toString).toList();
            config.set(name + ".invites", invites);

            List<String> claims = faction.getClaims().stream().map(ClaimedChunk::serialize).toList();
            config.set(name + ".claims", claims);

            config.set(name + ".allies", new java.util.ArrayList<>(faction.getAllies()));
            config.set(name + ".enemies", new java.util.ArrayList<>(faction.getEnemies()));

            if (faction.isHomeSet()) {
                Map<String, Object> home = new HashMap<>();
                home.put("level", faction.getHomeLevel());
                home.put("x", faction.getHomeX());
                home.put("y", faction.getHomeY());
                home.put("z", faction.getHomeZ());
                config.set(name + ".home", home);
            }
        }
        config.save();
    }

    public Faction getFaction(String name) {
        return factions.get(name.toLowerCase());
    }

    public Faction getFactionOf(UUID uuid) {
        String name = memberIndex.get(uuid);
        return name == null ? null : factions.get(name);
    }

    public boolean factionExists(String name) {
        return factions.containsKey(name.toLowerCase());
    }

    public Faction getFactionOwning(ClaimedChunk chunk) {
        String name = claimIndex.get(chunk);
        return name == null ? null : factions.get(name);
    }

    public Map<String, Faction> getAllFactions() {
        return factions;
    }

    public Faction createFaction(String name, UUID leader) {
        Faction faction = new Faction(name, leader);
        factions.put(name.toLowerCase(), faction);
        memberIndex.put(leader, name.toLowerCase());
        save();
        return faction;
    }

    public void disbandFaction(Faction faction) {
        for (ClaimedChunk chunk : faction.getClaims()) {
            claimIndex.remove(chunk);
        }

        for (UUID uuid : faction.getMembers().keySet()) {
            memberIndex.remove(uuid);
        }

        factions.remove(faction.getName().toLowerCase());

        save();
    }

    public void addMember(Faction faction, UUID uuid, Role role) {
        faction.getMembers().put(uuid, role);
        memberIndex.put(uuid, faction.getName().toLowerCase());
        faction.getInvites().remove(uuid);
        save();
    }

    public void removeMember(Faction faction, UUID uuid) {
        faction.getMembers().remove(uuid);
        memberIndex.remove(uuid);
        save();
    }

    public void invite(Faction faction, UUID uuid) {
        faction.getInvites().add(uuid);
        save();
    }

    public void revokeInvite(Faction faction, UUID uuid) {
        faction.getInvites().remove(uuid);
        save();
    }

    public void setRole(Faction faction, UUID uuid, Role role) {
        faction.getMembers().put(uuid, role);
        save();
    }

    public boolean claimChunk(Faction faction, ClaimedChunk chunk) {
        if (claimIndex.containsKey(chunk)) {
            return false;
        }

        int newClaimCount = faction.getClaims().size() + 1;
        if (faction.getStrength() < newClaimCount * 100) {
            return false;
        }

        faction.addClaim(chunk);
        claimIndex.put(chunk, faction.getName().toLowerCase());
        save();
        return true;
    }

    public boolean unclaimChunk(Faction faction, ClaimedChunk chunk) {
        if (!faction.getClaims().contains(chunk)) {
            return false;
        }
        faction.removeClaim(chunk);
        claimIndex.remove(chunk);
        save();
        return true;
    }

    public void setHome(Faction faction, String levelName, double x, double y, double z) {
        faction.setHome(levelName, x, y, z);
        save();
    }

    public boolean addAlly(Faction faction, Faction other) {
        boolean a = faction.getAllies().add(other.getName().toLowerCase());
        boolean b = other.getAllies().add(faction.getName().toLowerCase());
        boolean changed = a || b;
        if (changed) {
            save();
        }
        return changed;
    }

    public boolean removeAlly(Faction faction, Faction other) {
        boolean a = faction.getAllies().remove(other.getName().toLowerCase());
        boolean b = other.getAllies().remove(faction.getName().toLowerCase());
        boolean changed = a || b;
        if (changed) {
            save();
        }
        return changed;
    }

    public boolean addEnemy(Faction faction, Faction other) {
        boolean a = faction.getEnemies().add(other.getName().toLowerCase());
        boolean b = other.getEnemies().add(faction.getName().toLowerCase());
        boolean changed = a || b;
        if (changed) {
            save();
        }
        return changed;
    }

    public boolean removeEnemy(Faction faction, Faction other) {
        boolean a = faction.getEnemies().remove(other.getName().toLowerCase());
        boolean b = other.getEnemies().remove(faction.getName().toLowerCase());
        boolean changed = a || b;
        if (changed) {
            save();
        }
        return changed;
    }

    public boolean isFactionChatEnabled(UUID uuid) {
        return factionChatToggled.contains(uuid);
    }

    public boolean toggleFactionChat(UUID uuid) {
        if (factionChatToggled.contains(uuid)) {
            factionChatToggled.remove(uuid);
            return false;
        } else {
            factionChatToggled.add(uuid);
            return true;
        }
    }

    public void setFactionChatEnabled(UUID uuid, boolean enabled) {
        if (enabled) {
            factionChatToggled.add(uuid);
        } else {
            factionChatToggled.remove(uuid);
        }
    }

    public void adjustStrength(Faction faction, int amount) {
        faction.addStrength(amount);
        enforceStrengthRequirements(faction);
        save();
    }

    public void enforceStrengthRequirements(Faction faction) {
        while (!faction.getClaims().isEmpty() && !faction.hasEnoughStrength()) {
            ClaimedChunk lastClaim = null;
            for (ClaimedChunk chunk : faction.getClaimHistory()) {
                lastClaim = chunk;
            }

            if (lastClaim != null) {
                unclaimChunk(faction, lastClaim);
                String message = "Strength too low! Auto-unclaimed a chunk due to insufficient strength.";
                for (UUID uuid : faction.getMembers().keySet()) {
                    org.powernukkitx.Player online = org.powernukkitx.Server.getInstance().getOnlinePlayers().get(uuid);
                    if (online != null) {
                        online.sendMessage(org.powernukkitx.utils.TextFormat.RED + message);
                    }
                }
            }
        }
    }

    public boolean canPvP(org.powernukkitx.Player attacker, org.powernukkitx.Player target) {
        Faction attackerFaction = getFactionOf(attacker.getUniqueId());
        Faction targetFaction = getFactionOf(target.getUniqueId());

        if (attackerFaction == null || targetFaction == null) {
            return true;
        }

        if (attackerFaction == targetFaction) {
            return false;
        }

        if (attackerFaction.isAllied(targetFaction.getName().toLowerCase())) {
            return false;
        }

        return true;
    }

    public ClaimedChunk getChunkAt(org.powernukkitx.Player player) {
        return new ClaimedChunk(
                player.getLevel().getFolderName(),
                player.getFloorX() >> 4,
                player.getFloorZ() >> 4
        );
    }

    public void updatePlayerChunk(org.powernukkitx.Player player) {
        ClaimedChunk currentChunk = getChunkAt(player);
        UUID uuid = player.getUniqueId();
        ClaimedChunk lastChunk = lastKnownChunk.get(uuid);
        ClaimedChunk lastNotified = lastNotifiedChunk.get(uuid);

        if (lastChunk == null || !lastChunk.equals(currentChunk)) {
            lastKnownChunk.put(uuid, currentChunk);

            if (lastNotified == null || !lastNotified.equals(currentChunk)) {
                sendChunkNotification(player, currentChunk);
                lastNotifiedChunk.put(uuid, currentChunk);
            }
        }
    }

    private void sendChunkNotification(org.powernukkitx.Player player, ClaimedChunk chunk) {
        Faction owner = getFactionOwning(chunk);
        Faction playerFaction = getFactionOf(player.getUniqueId());
        ClaimedChunk lastNotified = lastNotifiedChunk.get(player.getUniqueId());

        Faction lastOwner = (lastNotified != null) ? getFactionOwning(lastNotified) : null;
        boolean wasClaimed = (lastOwner != null);
        boolean isClaimed = (owner != null);

        if (isClaimed) {
            if (!wasClaimed) {
                if (playerFaction != null && owner == playerFaction) {
                    player.sendTitle(
                            org.powernukkitx.utils.TextFormat.GREEN + "Entering: " + owner.getName(),
                            org.powernukkitx.utils.TextFormat.GRAY + "Your faction's land",
                            10, 40, 10
                    );
                } else if (playerFaction != null && playerFaction.isAllied(owner.getName().toLowerCase())) {
                    player.sendTitle(
                            org.powernukkitx.utils.TextFormat.YELLOW + "Entering: " + owner.getName(),
                            org.powernukkitx.utils.TextFormat.GRAY + "Allied territory",
                            10, 40, 10
                    );
                } else {
                    player.sendTitle(
                            org.powernukkitx.utils.TextFormat.RED + "Entering: " + owner.getName(),
                            org.powernukkitx.utils.TextFormat.GRAY + (playerFaction != null && playerFaction.isEnemy(owner.getName().toLowerCase()) ?
                                    "Enemy territory" : "Neutral territory"),
                            10, 40, 10
                    );
                }
            } else if (wasClaimed && lastOwner != owner) {
                player.sendTitle(
                        org.powernukkitx.utils.TextFormat.WHITE + "Leaving: " + lastOwner.getName(),
                        org.powernukkitx.utils.TextFormat.GRAY + "Entering: " + owner.getName(),
                        10, 40, 10
                );
            }
        } else {
            if (wasClaimed) {
                player.sendTitle(
                        org.powernukkitx.utils.TextFormat.WHITE + "Leaving: " + lastOwner.getName(),
                        org.powernukkitx.utils.TextFormat.GRAY + "Entering Wilderness",
                        10, 40, 10
                );
            }
        }
    }

    public boolean requestAlly(UUID requester, UUID target) {
        if (allyRequests.containsKey(requester)) {
            return false;
        }
        allyRequests.put(requester, target);
        return true;
    }

    public boolean acceptAlly(UUID accepter) {
        UUID requester = null;
        for (Map.Entry<UUID, UUID> entry : allyRequests.entrySet()) {
            if (entry.getValue().equals(accepter)) {
                requester = entry.getKey();
                break;
            }
        }
        if (requester == null) return false;

        Faction requesterFaction = getFactionOf(requester);
        Faction accepterFaction = getFactionOf(accepter);

        if (requesterFaction == null || accepterFaction == null) return false;
        if (requesterFaction == accepterFaction) return false;

        if (requesterFaction.isAllied(accepterFaction.getName().toLowerCase())) return false;
        if (accepterFaction.isAllied(requesterFaction.getName().toLowerCase())) return false;

        requesterFaction.getAllies().add(accepterFaction.getName().toLowerCase());
        accepterFaction.getAllies().add(requesterFaction.getName().toLowerCase());
        save();

        allyRequests.remove(requester);
        return true;
    }

    public boolean declineAlly(UUID decliner) {
        UUID requester = null;
        for (Map.Entry<UUID, UUID> entry : allyRequests.entrySet()) {
            if (entry.getValue().equals(decliner)) {
                requester = entry.getKey();
                break;
            }
        }
        if (requester == null) return false;

        allyRequests.remove(requester);
        return true;
    }

    public Map<UUID, UUID> getAllyRequests() {
        return new HashMap<>(allyRequests);
    }

    public boolean hasAllyRequest(UUID player) {
        return allyRequests.containsValue(player) || allyRequests.containsKey(player);
    }

    public boolean hasAllyRequestFrom(UUID requester, UUID target) {
        return allyRequests.containsKey(requester) && allyRequests.get(requester).equals(target);
    }
}