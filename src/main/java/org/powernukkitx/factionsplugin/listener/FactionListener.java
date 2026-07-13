package org.powernukkitx.factionsplugin.listener;

import org.powernukkitx.Player;
import org.powernukkitx.Server;
import org.powernukkitx.event.EventHandler;
import org.powernukkitx.event.EventPriority;
import org.powernukkitx.event.Listener;
import org.powernukkitx.event.block.BlockBreakEvent;
import org.powernukkitx.event.block.BlockPlaceEvent;
import org.powernukkitx.event.entity.EntityDamageByEntityEvent;
import org.powernukkitx.event.entity.EntityDamageEvent;
import org.powernukkitx.event.player.PlayerChatEvent;
import org.powernukkitx.event.player.PlayerJoinEvent;
import org.powernukkitx.event.player.PlayerMoveEvent;
import org.powernukkitx.event.player.PlayerDeathEvent;
import org.powernukkitx.event.player.PlayerQuitEvent;
import org.powernukkitx.factionsplugin.FactionsPlugin;
import org.powernukkitx.factionsplugin.manager.FactionManager;
import org.powernukkitx.factionsplugin.model.ClaimedChunk;
import org.powernukkitx.factionsplugin.model.Faction;
import org.powernukkitx.utils.TextFormat;

import java.util.UUID;

public class FactionListener implements Listener {

    private final FactionsPlugin plugin;
    private static final String PREFIX =
            TextFormat.GRAY + "[" + TextFormat.GOLD + "Factions" + TextFormat.GRAY + "] " + TextFormat.WHITE;

    public FactionListener(FactionsPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (player.hasPermission("factions.admin")) return;

        int blockX = event.getBlock().getFloorX();
        int blockZ = event.getBlock().getFloorZ();
        String levelName = event.getBlock().getLevel().getFolderName();
        if (!canBuild(player, blockX, blockZ, levelName)) {
            event.setCancelled(true);
            player.sendMessage(TextFormat.RED + "You can't break blocks here - this land is claimed.");
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBlockPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        if (player.hasPermission("factions.admin")) return;

        int blockX = event.getBlock().getFloorX();
        int blockZ = event.getBlock().getFloorZ();
        String levelName = event.getBlock().getLevel().getFolderName();
        if (!canBuild(player, blockX, blockZ, levelName)) {
            event.setCancelled(true);
            player.sendMessage(TextFormat.RED + "You can't place blocks here - this land is claimed.");
        }
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        FactionManager manager = plugin.getFactionManager();
        Faction faction = manager.getFactionOf(player.getUniqueId());

        if (faction != null) {
            String joinMessage = TextFormat.GREEN + player.getName() + " has joined the server!";
            broadcastToFaction(faction, joinMessage, player.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        FactionManager manager = plugin.getFactionManager();
        Faction faction = manager.getFactionOf(player.getUniqueId());

        if (faction != null) {
            String leaveMessage = TextFormat.RED + player.getName() + " has left the server!";
            broadcastToFaction(faction, leaveMessage, player.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerChat(PlayerChatEvent event) {
        Player player = event.getPlayer();
        FactionManager manager = plugin.getFactionManager();
        UUID uuid = player.getUniqueId();
        Faction faction = manager.getFactionOf(uuid);

        if (manager.isFactionChatEnabled(uuid)) {
            event.setCancelled(true);

            if (faction == null) {
                manager.setFactionChatEnabled(uuid, false);
                player.sendMessage(TextFormat.RED + "You're not in a faction anymore - faction chat turned off.");
                return;
            }

            String displayName = getDisplayNameWithRanks(player);
            String formatted = TextFormat.GRAY + "[" + TextFormat.AQUA + "F" + TextFormat.GRAY + "] "
                    + displayName + TextFormat.GRAY + " - " + TextFormat.WHITE + event.getMessage();

            for (UUID memberUuid : faction.getMembers().keySet()) {
                Player online = Server.getInstance().getOnlinePlayers().get(memberUuid);
                if (online != null) {
                    online.sendMessage(formatted);
                }
            }
            plugin.getLogger().info("[F] " + displayName + " - " + event.getMessage());
            return;
        }
    }

    private String getDisplayNameWithRanks(Player player) {
        try {
            Class<?> apiClass = Class.forName("org.powernukkitx.ranks.RanksAPI");
            java.lang.reflect.Method method = apiClass.getMethod("getPlayerDisplayNameWithRank", Player.class);
            return (String) method.invoke(null, player);
        } catch (Exception e) {
            return player.getName();
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onEntityDamage(EntityDamageEvent event) {
        if (!(event instanceof EntityDamageByEntityEvent damageEvent)) return;
        if (!(damageEvent.getDamager() instanceof Player attacker)) return;
        if (!(damageEvent.getEntity() instanceof Player target)) return;

        FactionManager manager = plugin.getFactionManager();
        if (!manager.canPvP(attacker, target)) {
            event.setCancelled(true);
            attacker.sendMessage(TextFormat.RED + "You cannot attack this player (same faction or ally).");
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();

        Player killer = null;

        if (victim.getKiller() instanceof Player) {
            killer = (Player) victim.getKiller();
        }

        FactionManager manager = plugin.getFactionManager();
        Faction victimFaction = manager.getFactionOf(victim.getUniqueId());

        if (killer != null && killer != victim) {
            Faction killerFaction = manager.getFactionOf(killer.getUniqueId());

            if (victimFaction != null) {
                manager.adjustStrength(victimFaction, -10);
                victim.sendMessage(TextFormat.RED + "Your faction lost 10 strength from your death.");
                broadcastToFaction(victimFaction, TextFormat.RED + victim.getName() + " was killed by " +
                        killer.getName() + "! Faction lost 10 strength.", victim.getUniqueId());
            }

            if (killerFaction != null) {
                manager.adjustStrength(killerFaction, 10);
                killer.sendMessage(TextFormat.GREEN + "Your faction gained 10 strength from the kill!");
                broadcastToFaction(killerFaction, TextFormat.GREEN + killer.getName() + " killed " +
                        victim.getName() + "! Faction gained 10 strength.", killer.getUniqueId());
            }
        } else if (victimFaction != null) {
            manager.adjustStrength(victimFaction, -5);
            victim.sendMessage(TextFormat.RED + "Your faction lost 5 strength from your natural death.");
            broadcastToFaction(victimFaction, TextFormat.RED + victim.getName() + " died naturally! Faction lost 5 strength.",
                    victim.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        FactionManager manager = plugin.getFactionManager();
        manager.updatePlayerChunk(player);
    }

    private boolean canBuild(Player player, int blockX, int blockZ, String levelName) {
        ClaimedChunk chunk = new ClaimedChunk(levelName, blockX >> 4, blockZ >> 4);
        Faction owner = plugin.getFactionManager().getFactionOwning(chunk);
        if (owner == null) return true;
        Faction playerFaction = plugin.getFactionManager().getFactionOf(player.getUniqueId());
        if (playerFaction != null && playerFaction == owner) return true;
        if (playerFaction != null && owner.isAllied(playerFaction.getName().toLowerCase())) return true;
        return player.hasPermission("factions.admin");
    }

    private void broadcastToFaction(Faction faction, String message, UUID exclude) {
        for (UUID uuid : faction.getMembers().keySet()) {
            if (exclude != null && exclude.equals(uuid)) continue;
            Player online = Server.getInstance().getOnlinePlayers().get(uuid);
            if (online != null) {
                online.sendMessage(message);
            }
        }
    }
}