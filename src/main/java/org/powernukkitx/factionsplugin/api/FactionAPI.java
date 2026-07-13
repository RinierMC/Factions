package org.powernukkitx.factionsplugin.api;

import org.powernukkitx.Player;
import org.powernukkitx.factionsplugin.FactionsPlugin;
import org.powernukkitx.factionsplugin.manager.FactionManager;
import org.powernukkitx.factionsplugin.model.ClaimedChunk;
import org.powernukkitx.factionsplugin.model.Faction;
import org.powernukkitx.factionsplugin.model.Role;

import javax.annotation.Nullable;
import java.util.*;

public final class FactionAPI {

    private FactionAPI() {}

    /**
     * Returns the Faction object for a player, or null if not in a faction.
     */
    @Nullable
    public static Faction getPlayerFaction(Player player) {
        return getFactionManager().getFactionOf(player.getUniqueId());
    }

    /**
     * Returns the faction name, or null.
     */
    @Nullable
    public static String getPlayerFactionName(Player player) {
        Faction f = getPlayerFaction(player);
        return f == null ? null : f.getName();
    }

    /**
     * Returns the player's role in their faction, or null.
     */
    @Nullable
    public static Role getPlayerRole(Player player) {
        Faction f = getPlayerFaction(player);
        return f == null ? null : f.getRole(player.getUniqueId());
    }

    /**
     * Returns a copy of the list of member UUIDs.
     */
    public static List<UUID> getFactionMembers(Faction faction) {
        return new ArrayList<>(faction.getMembers().keySet());
    }

    /**
     * Returns a copy of the set of claimed chunks.
     */
    public static Set<ClaimedChunk> getFactionClaims(Faction faction) {
        return new HashSet<>(faction.getClaims());
    }

    /**
     * Returns the strength of the faction.
     */
    public static int getFactionStrength(Faction faction) {
        return faction.getStrength();
    }

    /**
     * Returns true if the two players are in the same faction.
     */
    public static boolean areSameFaction(Player p1, Player p2) {
        Faction f1 = getPlayerFaction(p1);
        Faction f2 = getPlayerFaction(p2);
        return f1 != null && f1.equals(f2);
    }

    /**
     * Returns true if the two players' factions are allied.
     */
    public static boolean areAllied(Player p1, Player p2) {
        Faction f1 = getPlayerFaction(p1);
        Faction f2 = getPlayerFaction(p2);
        if (f1 == null || f2 == null) return false;
        return f1.isAllied(f2.getName().toLowerCase()) || f2.isAllied(f1.getName().toLowerCase());
    }

    /**
     * Gets the faction by name (case-insensitive).
     */
    @Nullable
    public static Faction getFaction(String name) {
        return getFactionManager().getFaction(name);
    }

    /**
     * Returns an unmodifiable map of all factions (name -> Faction).
     */
    public static Map<String, Faction> getAllFactions() {
        return Collections.unmodifiableMap(getFactionManager().getAllFactions());
    }

    private static FactionManager getFactionManager() {
        return FactionsPlugin.INSTANCE.getFactionManager();
    }
}