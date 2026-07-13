package org.powernukkitx.factionsplugin.model;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class Faction {

    private final String name;
    private final Map<UUID, Role> members = new HashMap<>();
    private final Set<UUID> invites = new HashSet<>();
    private final Set<ClaimedChunk> claims = new HashSet<>();
    private final Set<String> allies = new HashSet<>();
    private final Set<String> enemies = new HashSet<>();

    private int strength = 100;
    private final Set<ClaimedChunk> claimHistory = new HashSet<>(); // Track claim order

    private String homeLevel;
    private double homeX;
    private double homeY;
    private double homeZ;
    private boolean homeSet;

    public Faction(String name, UUID leader) {
        this.name = name;
        this.members.put(leader, Role.LEADER);
    }

    public String getName() {
        return name;
    }

    public Map<UUID, Role> getMembers() {
        return members;
    }

    public Set<UUID> getInvites() {
        return invites;
    }

    public Set<ClaimedChunk> getClaims() {
        return claims;
    }

    public Set<String> getAllies() {
        return allies;
    }

    public Set<String> getEnemies() {
        return enemies;
    }

    public boolean isMember(UUID uuid) {
        return members.containsKey(uuid);
    }

    public Role getRole(UUID uuid) {
        return members.get(uuid);
    }

    public UUID getLeader() {
        for (Map.Entry<UUID, Role> entry : members.entrySet()) {
            if (entry.getValue() == Role.LEADER) {
                return entry.getKey();
            }
        }
        return null;
    }

    public boolean isHomeSet() {
        return homeSet;
    }

    public String getHomeLevel() {
        return homeLevel;
    }

    public double getHomeX() {
        return homeX;
    }

    public double getHomeY() {
        return homeY;
    }

    public double getHomeZ() {
        return homeZ;
    }

    public void setHome(String levelName, double x, double y, double z) {
        this.homeLevel = levelName;
        this.homeX = x;
        this.homeY = y;
        this.homeZ = z;
        this.homeSet = true;
    }

    public boolean isAllied(String otherFactionLowerName) {
        return allies.contains(otherFactionLowerName);
    }

    public boolean isEnemy(String otherFactionLowerName) {
        return enemies.contains(otherFactionLowerName);
    }

    // Strength system

    public int getStrength() {
        return strength;
    }

    public void setStrength(int strength) {
        this.strength = Math.max(0, strength);
    }

    public void addStrength(int amount) {
        this.strength = Math.max(0, this.strength + amount);
    }

    public int getRequiredStrength() {
        return claims.size() * 100;
    }

    public boolean hasEnoughStrength() {
        return strength >= getRequiredStrength();
    }

    public Set<ClaimedChunk> getClaimHistory() {
        return claimHistory;
    }

    public void addClaim(ClaimedChunk chunk) {
        claims.add(chunk);
        claimHistory.add(chunk);
    }

    public void removeClaim(ClaimedChunk chunk) {
        claims.remove(chunk);
        claimHistory.remove(chunk);
    }
}