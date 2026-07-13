package org.powernukkitx.factionsplugin.command;

import org.powernukkitx.Player;
import org.powernukkitx.Server;
import org.powernukkitx.command.CommandSender;
import org.powernukkitx.command.PluginCommand;
import org.powernukkitx.factionsplugin.FactionsPlugin;
import org.powernukkitx.factionsplugin.manager.FactionManager;
import org.powernukkitx.factionsplugin.model.ClaimedChunk;
import org.powernukkitx.factionsplugin.model.Faction;
import org.powernukkitx.factionsplugin.model.Role;
import org.powernukkitx.level.Level;
import org.powernukkitx.utils.TextFormat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class FactionCommand extends PluginCommand<FactionsPlugin> {

    private static final String PREFIX =
            TextFormat.GRAY + "[" + TextFormat.GOLD + "Factions" + TextFormat.GRAY + "] " + TextFormat.WHITE;

    public FactionCommand(FactionsPlugin plugin) {
        super("f", plugin);
        setDescription("Faction management command");
        setPermission("factions.command.f");
        setAliases(new String[]{"faction", "factions"});
    }

    @Override
    public boolean execute(CommandSender sender, String commandLabel, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(PREFIX + "This command can only be used in-game.");
            return true;
        }

        FactionManager manager = getPlugin().getFactionManager();

        if (args.length == 0) {
            sendHelp(player);
            return true;
        }

        String sub = args[0].toLowerCase();
        String[] rest = Arrays.copyOfRange(args, 1, args.length);

        switch (sub) {
            case "create" -> handleCreate(manager, player, rest);
            case "disband" -> handleDisband(manager, player);
            case "invite" -> handleInvite(manager, player, rest);
            case "accept" -> handleAccept(manager, player, rest);
            case "decline" -> handleDecline(manager, player, rest);
            case "join" -> handleJoin(manager, player, rest);
            case "leave" -> handleLeave(manager, player);
            case "kick" -> handleKick(manager, player, rest);
            case "promote" -> handlePromote(manager, player, rest);
            case "demote" -> handleDemote(manager, player, rest);
            case "claim" -> handleClaim(manager, player);
            case "unclaim" -> handleUnclaim(manager, player);
            case "sethome" -> handleSetHome(manager, player);
            case "home" -> handleHome(manager, player);
            case "info" -> handleInfo(manager, player, rest);
            case "list" -> handleList(manager, player);
            case "chat" -> handleChat(manager, player, rest);
            case "ally" -> handleAlly(manager, player, rest);
            case "unally" -> handleUnally(manager, player, rest);
            case "enemy" -> handleEnemy(manager, player, rest);
            case "unenemy" -> handleUnenemy(manager, player, rest);
            case "strength" -> handleStrength(manager, player);
            case "border" -> handleBorder(manager, player);
            case "top" -> handleTop(manager, player);
            case "allyaccept" -> handleAllyAccept(manager, player);
            case "allydecline" -> handleAllyDecline(manager, player);
            default -> sendHelp(player);
        }
        return true;
    }

    private void handleAllyAccept(FactionManager manager, Player player) {
        Faction faction = requireFaction(manager, player);
        if (faction == null) return;
        if (!isLeader(faction, player)) {
            msg(player, "Only the faction leader can accept ally requests.");
            return;
        }

        UUID requester = null;
        for (Map.Entry<UUID, UUID> entry : manager.getAllyRequests().entrySet()) {
            if (entry.getValue().equals(player.getUniqueId())) {
                requester = entry.getKey();
                break;
            }
        }

        if (requester == null) {
            msg(player, TextFormat.RED + "You don't have any pending ally requests.");
            return;
        }

        Player requesterPlayer = Server.getInstance().getOnlinePlayers().get(requester);
        if (requesterPlayer == null) {
            msg(player, TextFormat.RED + "The requester is no longer online.");
            manager.getAllyRequests().remove(requester);
            return;
        }

        Faction requesterFaction = manager.getFactionOf(requester);
        if (requesterFaction == null) {
            msg(player, TextFormat.RED + "The requester's faction no longer exists.");
            manager.getAllyRequests().remove(requester);
            return;
        }

        if (manager.acceptAlly(player.getUniqueId())) {
            msg(player, TextFormat.GREEN + "You accepted the ally request from " +
                    requesterFaction.getName() + "!");
            msg(requesterPlayer, TextFormat.GREEN + faction.getName() +
                    " accepted your ally request!");

            broadcastToFaction(faction, TextFormat.GREEN + "Your faction is now allied with " +
                    requesterFaction.getName() + "!", player.getUniqueId());
            broadcastToFaction(requesterFaction, TextFormat.GREEN + "Your faction is now allied with " +
                    faction.getName() + "!", requester);
        } else {
            msg(player, TextFormat.RED + "Failed to accept ally request.");
        }
    }

    private void handleAllyDecline(FactionManager manager, Player player) {
        Faction faction = requireFaction(manager, player);
        if (faction == null) return;
        if (!isLeader(faction, player)) {
            msg(player, "Only the faction leader can decline ally requests.");
            return;
        }

        UUID requester = null;
        for (Map.Entry<UUID, UUID> entry : manager.getAllyRequests().entrySet()) {
            if (entry.getValue().equals(player.getUniqueId())) {
                requester = entry.getKey();
                break;
            }
        }

        if (requester == null) {
            msg(player, TextFormat.RED + "You don't have any pending ally requests.");
            return;
        }

        Player requesterPlayer = Server.getInstance().getOnlinePlayers().get(requester);

        if (manager.declineAlly(player.getUniqueId())) {
            msg(player, TextFormat.YELLOW + "You declined the ally request.");
            if (requesterPlayer != null) {
                msg(requesterPlayer, TextFormat.RED + faction.getName() +
                        " declined your ally request.");
            }
        } else {
            msg(player, TextFormat.RED + "Failed to decline ally request.");
        }
    }

    private void handleTop(FactionManager manager, Player player) {
        Map<String, Faction> allFactions = manager.getAllFactions();

        if (allFactions.isEmpty()) {
            msg(player, TextFormat.RED + "There are no factions to display.");
            return;
        }

        List<Faction> sortedFactions = new ArrayList<>(allFactions.values());
        sortedFactions.sort((f1, f2) -> Integer.compare(f2.getStrength(), f1.getStrength()));

        int count = Math.min(10, sortedFactions.size());
        player.sendMessage(PREFIX + TextFormat.GOLD + "=== Top Factions by Strength ===");
        player.sendMessage(TextFormat.GRAY + "----------------------------------------");

        for (int i = 0; i < count; i++) {
            Faction faction = sortedFactions.get(i);
            int rank = i + 1;
            String rankColor = getRankColor(rank);
            String prefix = getRankPrefix(rank);

            UUID leaderUuid = faction.getLeader();
            String leaderName = leaderUuid != null ? nameOf(leaderUuid) : "Unknown";

            String line = prefix + rankColor + "#" + rank + ": " +
                    TextFormat.AQUA + faction.getName() + TextFormat.WHITE + " | " +
                    TextFormat.GRAY + "Str: " + TextFormat.GREEN + faction.getStrength() +
                    TextFormat.GRAY + " | Claims: " + TextFormat.AQUA + faction.getClaims().size() +
                    TextFormat.GRAY + " | Members: " + TextFormat.YELLOW + faction.getMembers().size() +
                    TextFormat.GRAY + " | Leader: " + TextFormat.WHITE + leaderName;

            player.sendMessage(line);
        }

        player.sendMessage(TextFormat.GRAY + "----------------------------------------");

        Faction playerFaction = manager.getFactionOf(player.getUniqueId());
        if (playerFaction != null) {
            int playerRank = sortedFactions.indexOf(playerFaction) + 1;
            if (playerRank > 0 && playerRank <= sortedFactions.size()) {
                msg(player, TextFormat.GRAY + "Your faction: " + TextFormat.AQUA + playerFaction.getName() +
                        TextFormat.GRAY + " is ranked #" + TextFormat.GOLD + playerRank +
                        TextFormat.GRAY + " with " + TextFormat.GREEN + playerFaction.getStrength() +
                        TextFormat.GRAY + " strength.");
            }
        }
    }

    private String getRankColor(int rank) {
        if (rank == 1) {
            return ""+TextFormat.GOLD;
        } else if (rank == 2) {
            return ""+TextFormat.GRAY;
        } else if (rank == 3) {
            return ""+TextFormat.DARK_AQUA;
        } else {
            return ""+TextFormat.WHITE;
        }
    }

    private String getRankPrefix(int rank) {
        if (rank == 1) {
            return TextFormat.GOLD + "★ ";
        } else if (rank == 2) {
            return TextFormat.GRAY + "◆ ";
        } else if (rank == 3) {
            return TextFormat.DARK_AQUA + "● ";
        } else {
            return "  ";
        }
    }

    private void handleBorder(FactionManager manager, Player player) {
        Faction faction = requireFaction(manager, player);
        if (faction == null) return;
        if (!hasRankAtLeast(faction, player, Role.OFFICER)) {
            msg(player, "Only officers and the leader can toggle claim borders.");
            return;
        }

        boolean enabled = getPlugin().getBorderManager().isShowingBorders(player.getUniqueId());
        if (enabled) {
            getPlugin().getBorderManager().stopShowingBorders(player);
            msg(player, TextFormat.YELLOW + "Claim borders disabled.");
        } else {
            getPlugin().getBorderManager().startShowingBorders(player);
            msg(player, TextFormat.GREEN + "Claim borders enabled. You will see visible borders around all claimed chunks.");
        }
    }

    private void handleStrength(FactionManager manager, Player player) {
        Faction faction = requireFaction(manager, player);
        if (faction == null) return;

        int strength = faction.getStrength();
        int required = faction.getRequiredStrength();
        int claims = faction.getClaims().size();

        msg(player, TextFormat.GRAY + "=== " + faction.getName() + " Strength ===");
        msg(player, TextFormat.AQUA + "Strength: " + TextFormat.WHITE + strength);
        msg(player, TextFormat.AQUA + "Claims: " + TextFormat.WHITE + claims +
                " (requires " + required + " strength)");

        if (strength >= required) {
            msg(player, TextFormat.GREEN + "Status: " + TextFormat.WHITE + "Sufficient");
        } else {
            msg(player, TextFormat.RED + "Status: " + TextFormat.WHITE + "Insufficient! " +
                    TextFormat.YELLOW + "Auto-unclaiming may occur.");
        }
    }

    private void handleCreate(FactionManager manager, Player player, String[] args) {
        if (manager.getFactionOf(player.getUniqueId()) != null) {
            msg(player, "You are already in a faction.");
            return;
        }
        if (args.length < 1) {
            msg(player, "Usage: /f create <name>");
            return;
        }
        String name = args[0];
        if (!name.matches("[A-Za-z0-9_]{3,16}")) {
            msg(player, "Faction names must be 3-16 characters (letters, numbers, underscore only).");
            return;
        }
        if (manager.factionExists(name)) {
            msg(player, "A faction with that name already exists.");
            return;
        }
        manager.createFaction(name, player.getUniqueId());
        msg(player, "Faction " + TextFormat.AQUA + name + TextFormat.WHITE + " created! You are the leader.");
    }

    private void handleDisband(FactionManager manager, Player player) {
        Faction faction = requireFaction(manager, player);
        if (faction == null) return;
        if (!isLeader(faction, player)) {
            msg(player, "Only the faction leader can disband the faction.");
            return;
        }
        broadcastToFaction(faction, "The faction has been disbanded.", player.getUniqueId());
        List<UUID> members = new ArrayList<>(faction.getMembers().keySet());
        manager.disbandFaction(faction);
        msg(player, "Faction disbanded.");
    }

    private void handleInvite(FactionManager manager, Player player, String[] args) {
        Faction faction = requireFaction(manager, player);
        if (faction == null) return;
        if (!hasRankAtLeast(faction, player, Role.OFFICER)) {
            msg(player, "Only officers and the leader can invite players.");
            return;
        }
        if (args.length < 1) {
            msg(player, "Usage: /f invite <player>");
            return;
        }
        Player target = Server.getInstance().getPlayerExact(args[0]);
        if (target == null) {
            msg(player, "That player isn't online.");
            return;
        }
        if (manager.getFactionOf(target.getUniqueId()) != null) {
            msg(player, target.getName() + " is already in a faction.");
            return;
        }
        manager.invite(faction, target.getUniqueId());
        msg(player, "Invited " + target.getName() + " to " + faction.getName() + ".");
        msg(target, player.getName() + " invited you to join " + faction.getName()
                + ". Use /f accept " + faction.getName() + " to join.");
    }

    private void handleAccept(FactionManager manager, Player player, String[] args) {
        if (manager.getFactionOf(player.getUniqueId()) != null) {
            msg(player, "You are already in a faction.");
            return;
        }
        Faction faction = resolveInviteTarget(manager, player, args);
        if (faction == null) return;
        manager.addMember(faction, player.getUniqueId(), Role.MEMBER);
        msg(player, "You joined " + faction.getName() + "!");
        broadcastToFaction(faction, player.getName() + " has joined the faction!", player.getUniqueId());
    }

    private void handleDecline(FactionManager manager, Player player, String[] args) {
        Faction faction = resolveInviteTarget(manager, player, args);
        if (faction == null) return;
        manager.revokeInvite(faction, player.getUniqueId());
        msg(player, "You declined the invite to " + faction.getName() + ".");
    }

    private void handleJoin(FactionManager manager, Player player, String[] args) {
        handleAccept(manager, player, args);
    }

    private Faction resolveInviteTarget(FactionManager manager, Player player, String[] args) {
        if (args.length >= 1) {
            Faction faction = manager.getFaction(args[0]);
            if (faction == null) {
                msg(player, "No such faction.");
                return null;
            }
            if (!faction.getInvites().contains(player.getUniqueId())) {
                msg(player, "You don't have a pending invite from " + faction.getName() + ".");
                return null;
            }
            return faction;
        }

        Faction found = null;
        for (Faction faction : manager.getAllFactions().values()) {
            if (faction.getInvites().contains(player.getUniqueId())) {
                if (found != null) {
                    msg(player, "You have invites from multiple factions - specify one, e.g. /f accept <faction>.");
                    return null;
                }
                found = faction;
            }
        }
        if (found == null) {
            msg(player, "You don't have any pending faction invites.");
        }
        return found;
    }

    private void handleLeave(FactionManager manager, Player player) {
        Faction faction = requireFaction(manager, player);
        if (faction == null) return;

        manager.removeMember(faction, player.getUniqueId());

        if (faction.getMembers().isEmpty()) {
            manager.disbandFaction(faction);
            msg(player, "You left " + faction.getName() + ". It had no members left, so it was disbanded.");
        } else {
            if (faction.getLeader() == null) {
                UUID next = null;
                Role highest = null;
                for (Map.Entry<UUID, Role> entry : faction.getMembers().entrySet()) {
                    if (highest == null || entry.getValue().outranks(highest)) {
                        highest = entry.getValue();
                        next = entry.getKey();
                    }
                }
                if (next != null) {
                    manager.setRole(faction, next, Role.LEADER);
                    Player newLeader = onlinePlayer(next);
                    if (newLeader != null) {
                        // no tag refresh
                    }
                }
            }
            broadcastToFaction(faction, player.getName() + " has left the faction.", player.getUniqueId());
            msg(player, "You left " + faction.getName() + ".");
        }
    }

    private void handleKick(FactionManager manager, Player player, String[] args) {
        Faction faction = requireFaction(manager, player);
        if (faction == null) return;
        if (!hasRankAtLeast(faction, player, Role.OFFICER)) {
            msg(player, "Only officers and the leader can kick members.");
            return;
        }
        if (args.length < 1) {
            msg(player, "Usage: /f kick <player>");
            return;
        }
        UUID targetUuid = resolveMemberUuid(faction, args[0]);
        if (targetUuid == null) {
            msg(player, "That player is not in your faction.");
            return;
        }
        Role targetRole = faction.getRole(targetUuid);
        Role selfRole = faction.getRole(player.getUniqueId());
        if (!selfRole.outranks(targetRole)) {
            msg(player, "You can't kick someone with an equal or higher rank than you.");
            return;
        }
        String targetName = nameOf(targetUuid);
        manager.removeMember(faction, targetUuid);
        msg(player, "Kicked " + targetName + " from the faction.");
        broadcastToFaction(faction, targetName + " was kicked from the faction.", null);
        Player targetOnline = onlinePlayer(targetUuid);
        if (targetOnline != null) {
            msg(targetOnline, "You were kicked from " + faction.getName() + " by " + player.getName() + ".");
        }
    }

    private void handlePromote(FactionManager manager, Player player, String[] args) {
        changeRank(manager, player, args, true);
    }

    private void handleDemote(FactionManager manager, Player player, String[] args) {
        changeRank(manager, player, args, false);
    }

    private void changeRank(FactionManager manager, Player player, String[] args, boolean promote) {
        Faction faction = requireFaction(manager, player);
        if (faction == null) return;
        if (!isLeader(faction, player)) {
            msg(player, "Only the faction leader can " + (promote ? "promote" : "demote") + " members.");
            return;
        }
        if (args.length < 1) {
            msg(player, "Usage: /f " + (promote ? "promote" : "demote") + " <player>");
            return;
        }
        UUID targetUuid = resolveMemberUuid(faction, args[0]);
        if (targetUuid == null) {
            msg(player, "That player is not in your faction.");
            return;
        }
        if (targetUuid.equals(player.getUniqueId())) {
            msg(player, "You can't change your own rank.");
            return;
        }
        Role current = faction.getRole(targetUuid);
        Role next = promote
                ? (current == Role.MEMBER ? Role.OFFICER : Role.LEADER)
                : (current == Role.LEADER ? Role.OFFICER : Role.MEMBER);

        if (next == current) {
            msg(player, nameOf(targetUuid) + " is already at the " + roleLabel(current) + TextFormat.WHITE + " rank.");
            return;
        }

        manager.setRole(faction, targetUuid, next);

        if (next == Role.LEADER) {
            manager.setRole(faction, player.getUniqueId(), Role.OFFICER);
        }

        msg(player, nameOf(targetUuid) + " is now " + roleLabel(next) + TextFormat.WHITE + ".");
        Player targetOnline = onlinePlayer(targetUuid);
        if (targetOnline != null) {
            msg(targetOnline, "You were " + (promote ? "promoted" : "demoted") + " to "
                    + roleLabel(next) + TextFormat.WHITE + " in " + faction.getName() + ".");
        }
    }

    private void handleClaim(FactionManager manager, Player player) {
        Faction faction = requireFaction(manager, player);
        if (faction == null) return;
        if (!hasRankAtLeast(faction, player, Role.OFFICER)) {
            msg(player, "Only officers and the leader can claim land.");
            return;
        }

        ClaimedChunk chunk = chunkOf(player);
        Faction owner = manager.getFactionOwning(chunk);

        if (owner == faction) {
            msg(player, "Your faction already owns this chunk.");
            return;
        }
        if (owner != null) {
            msg(player, "This chunk is already claimed by " + owner.getName() + ".");
            return;
        }

        int currentClaims = faction.getClaims().size();
        int requiredStrength = (currentClaims + 1) * 100;
        if (faction.getStrength() < requiredStrength) {
            msg(player, TextFormat.RED + "Not enough strength! You need " + requiredStrength +
                    " strength to claim another chunk. Current strength: " + faction.getStrength());
            return;
        }

        boolean success = manager.claimChunk(faction, chunk);
        if (success) {
            msg(player, TextFormat.GREEN + "Claimed this chunk for " + faction.getName() +
                    ". Total claims: " + faction.getClaims().size() +
                    " (Strength: " + faction.getStrength() + "/" + faction.getRequiredStrength() + ")");
        } else {
            msg(player, TextFormat.RED + "Failed to claim chunk. Please try again.");
        }
    }

    private void handleUnclaim(FactionManager manager, Player player) {
        Faction faction = requireFaction(manager, player);
        if (faction == null) return;
        if (!hasRankAtLeast(faction, player, Role.OFFICER)) {
            msg(player, "Only officers and the leader can unclaim land.");
            return;
        }
        ClaimedChunk chunk = chunkOf(player);
        if (manager.getFactionOwning(chunk) != faction) {
            msg(player, "Your faction doesn't own this chunk.");
            return;
        }
        manager.unclaimChunk(faction, chunk);
        msg(player, "Unclaimed this chunk.");
    }

    private void handleSetHome(FactionManager manager, Player player) {
        Faction faction = requireFaction(manager, player);
        if (faction == null) return;
        if (!hasRankAtLeast(faction, player, Role.OFFICER)) {
            msg(player, "Only officers and the leader can set the faction home.");
            return;
        }
        manager.setHome(faction, player.getLevel().getFolderName(), player.getX(), player.getY(), player.getZ());
        msg(player, "Faction home set to your current location.");
    }

    private void handleHome(FactionManager manager, Player player) {
        Faction faction = requireFaction(manager, player);
        if (faction == null) return;
        if (!faction.isHomeSet()) {
            msg(player, "Your faction hasn't set a home yet.");
            return;
        }
        Level level = Server.getInstance().getLevelByName(faction.getHomeLevel());
        if (level == null) {
            msg(player, "The faction home's world isn't loaded right now.");
            return;
        }
        player.teleport(new org.powernukkitx.level.Position(
                faction.getHomeX(), faction.getHomeY(), faction.getHomeZ(), level));
        msg(player, "Teleported to faction home.");
    }

    private void handleInfo(FactionManager manager, Player player, String[] args) {
        Faction faction;
        if (args.length >= 1) {
            faction = manager.getFaction(args[0]);
            if (faction == null) {
                msg(player, "No such faction.");
                return;
            }
        } else {
            faction = requireFaction(manager, player);
            if (faction == null) return;
        }

        List<String> officers = new ArrayList<>();
        List<String> members = new ArrayList<>();
        for (Map.Entry<UUID, Role> entry : faction.getMembers().entrySet()) {
            switch (entry.getValue()) {
                case OFFICER -> officers.add(nameOf(entry.getKey()));
                case MEMBER -> members.add(nameOf(entry.getKey()));
                default -> {}
            }
        }

        player.sendMessage(PREFIX + "=== " + faction.getName() + " ===");
        msg(player, "Leader: " + nameOf(faction.getLeader()));
        msg(player, "Officers: " + String.join(", ", officers));
        msg(player, "Members: " + String.join(", ", members));
        msg(player, "Claims: " + faction.getClaims().size());
        msg(player, "Allies: " + String.join(", ", faction.getAllies()));
        msg(player, "Enemies: " + String.join(", ", faction.getEnemies()));
    }

    private void handleList(FactionManager manager, Player player) {
        Map<String, Faction> all = manager.getAllFactions();
        player.sendMessage(PREFIX + "=== Factions (" + all.size() + ") ===");
        for (Faction faction : all.values()) {
            msg(player, "- " + faction.getName() + " (" + faction.getMembers().size()
                    + " members, " + faction.getClaims().size() + " claims)");
        }
    }

    private void handleChat(FactionManager manager, Player player, String[] args) {
        Faction faction = requireFaction(manager, player);
        if (faction == null) return;

        if (args.length == 0) {
            boolean nowOn = manager.toggleFactionChat(player.getUniqueId());
            if (nowOn) {
                msg(player, TextFormat.GREEN + "Faction chat enabled." + TextFormat.WHITE
                        + " Everything you type now goes to " + faction.getName() + " only. Use /f chat again to turn it off.");
            } else {
                msg(player, TextFormat.YELLOW + "Faction chat disabled." + TextFormat.WHITE + " Back to public chat.");
            }
            return;
        }

        String message = String.join(" ", args);
        String displayName = getDisplayNameWithRanks(player);
        String formatted = TextFormat.GRAY + "[" + TextFormat.AQUA + "F" + TextFormat.GRAY + "] "
                + displayName + TextFormat.GRAY + " - " + TextFormat.WHITE + message;
        for (UUID memberUuid : faction.getMembers().keySet()) {
            Player online = onlinePlayer(memberUuid);
            if (online != null) {
                online.sendMessage(formatted);
            }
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

    private void handleAlly(FactionManager manager, Player player, String[] args) {
        Faction faction = requireFaction(manager, player);
        if (faction == null) return;
        if (!isLeader(faction, player)) {
            msg(player, "Only the faction leader can send ally requests.");
            return;
        }
        if (args.length < 1) {
            msg(player, "Usage: /f ally <faction>");
            return;
        }

        Faction target = manager.getFaction(args[0]);
        if (target == null) {
            msg(player, "No such faction.");
            return;
        }
        if (target == faction) {
            msg(player, TextFormat.RED + "You can't ally your own faction.");
            return;
        }

        if (faction.isAllied(target.getName().toLowerCase())) {
            msg(player, TextFormat.YELLOW + "You are already allied with this faction.");
            return;
        }

        if (faction.isEnemy(target.getName().toLowerCase())) {
            msg(player, TextFormat.RED + "You cannot ally with an enemy faction. Remove them as enemy first with /f unenemy.");
            return;
        }

        if (manager.hasAllyRequestFrom(player.getUniqueId(), target.getLeader())) {
            msg(player, TextFormat.YELLOW + "You already have a pending ally request to this faction.");
            return;
        }

        if (manager.requestAlly(player.getUniqueId(), target.getLeader())) {
            msg(player, TextFormat.GREEN + "Ally request sent to " + target.getName() + "!");
            Player targetLeader = Server.getInstance().getOnlinePlayers().get(target.getLeader());
            if (targetLeader != null) {
                msg(targetLeader, TextFormat.YELLOW + faction.getName() +
                        " has requested to ally with your faction! Use " +
                        TextFormat.AQUA + "/f allyaccept" + TextFormat.YELLOW + " to accept or " +
                        TextFormat.AQUA + "/f allydecline" + TextFormat.YELLOW + " to decline.");
            }
        } else {
            msg(player, TextFormat.RED + "Failed to send ally request. You may already have a pending request.");
        }
    }

    private void handleUnally(FactionManager manager, Player player, String[] args) {
        relation(manager, player, args, true, false);
    }

    private void handleEnemy(FactionManager manager, Player player, String[] args) {
        relation(manager, player, args, false, true);
    }

    private void handleUnenemy(FactionManager manager, Player player, String[] args) {
        relation(manager, player, args, false, false);
    }

    private void relation(FactionManager manager, Player player, String[] args, boolean allyKind, boolean add) {
        Faction faction = requireFaction(manager, player);
        if (faction == null) return;
        if (!isLeader(faction, player)) {
            msg(player, "Only the faction leader can manage diplomacy.");
            return;
        }
        if (args.length < 1) {
            msg(player, "Usage: /f " + (allyKind ? (add ? "ally" : "unally") : (add ? "enemy" : "unenemy")) + " <faction>");
            return;
        }
        Faction other = manager.getFaction(args[0]);
        if (other == null) {
            msg(player, "No such faction.");
            return;
        }
        if (other == faction) {
            msg(player, TextFormat.RED + "You can't target your own faction.");
            return;
        }

        if (allyKind && add) {
            if (faction.isEnemy(other.getName().toLowerCase())) {
                msg(player, TextFormat.RED + "You cannot ally with an enemy faction. Remove them as enemy first with /f unenemy.");
                return;
            }
            if (faction.isAllied(other.getName().toLowerCase())) {
                msg(player, TextFormat.YELLOW + "You are already allied with this faction.");
                return;
            }
        } else if (!allyKind && add) {
            if (faction.isAllied(other.getName().toLowerCase())) {
                msg(player, TextFormat.RED + "You cannot enemy an allied faction. Remove them as ally first with /f unally.");
                return;
            }
            if (faction.isEnemy(other.getName().toLowerCase())) {
                msg(player, TextFormat.YELLOW + "You are already enemies with this faction.");
                return;
            }
        }

        boolean changed;
        String verb;
        if (allyKind) {
            changed = add ? manager.addAlly(faction, other) : manager.removeAlly(faction, other);
            verb = add ? "allied with" : "no longer allied with";
        } else {
            changed = add ? manager.addEnemy(faction, other) : manager.removeEnemy(faction, other);
            verb = add ? "now at war with" : "no longer at war with";
        }

        if (!changed) {
            msg(player, "No change - that relation is already set.");
            return;
        }

        msg(player, "Your faction is " + verb + " " + other.getName() + ".");
        broadcastToFaction(other, faction.getName() + " is " + verb + " your faction.", null);
    }

    private Faction requireFaction(FactionManager manager, Player player) {
        Faction faction = manager.getFactionOf(player.getUniqueId());
        if (faction == null) {
            msg(player, "You're not in a faction. Use /f create <name> or /f accept <faction> to join one.");
        }
        return faction;
    }

    private boolean isLeader(Faction faction, Player player) {
        return faction.getRole(player.getUniqueId()) == Role.LEADER;
    }

    private boolean hasRankAtLeast(Faction faction, Player player, Role minimum) {
        Role role = faction.getRole(player.getUniqueId());
        return role != null && (role == minimum || role.outranks(minimum));
    }

    private UUID resolveMemberUuid(Faction faction, String nameOrUuid) {
        for (UUID uuid : faction.getMembers().keySet()) {
            if (nameOf(uuid).equalsIgnoreCase(nameOrUuid)) {
                return uuid;
            }
        }
        return null;
    }

    private Player onlinePlayer(UUID uuid) {
        return Server.getInstance().getOnlinePlayers().get(uuid);
    }

    private String nameOf(UUID uuid) {
        if (uuid == null) return "unknown";
        Player online = onlinePlayer(uuid);
        if (online != null) return online.getName();
        return uuid.toString();
    }

    private String roleLabel(Role role) {
        return switch (role) {
            case LEADER -> TextFormat.GOLD + "Leader" + TextFormat.RESET;
            case OFFICER -> TextFormat.AQUA + "Officer" + TextFormat.RESET;
            case MEMBER -> TextFormat.GREEN + "Member" + TextFormat.RESET;
        };
    }

    private ClaimedChunk chunkOf(Player player) {
        return new ClaimedChunk(player.getLevel().getFolderName(),
                player.getFloorX() >> 4, player.getFloorZ() >> 4);
    }

    private void broadcastToFaction(Faction faction, String message, UUID exclude) {
        for (UUID uuid : faction.getMembers().keySet()) {
            if (exclude != null && exclude.equals(uuid)) continue;
            Player online = onlinePlayer(uuid);
            if (online != null) {
                msg(online, message);
            }
        }
    }

    private void msg(Player player, String text) {
        player.sendMessage(PREFIX + text);
    }

    private void sendHelp(Player player) {
        player.sendMessage(PREFIX + "=== Factions Help ===");
        String[] lines = {
                "/f create <name> - create a faction",
                "/f disband - disband your faction",
                "/f invite <player> - invite a player",
                "/f accept [faction] - accept an invite",
                "/f decline [faction] - decline an invite",
                "/f join <faction> - join a faction via invite",
                "/f leave - leave your faction",
                "/f kick <player> - kick a member",
                "/f promote <player> - promote a member",
                "/f demote <player> - demote a member",
                "/f claim - claim the chunk you're standing in",
                "/f unclaim - unclaim the chunk you're standing in",
                "/f sethome - set the faction home",
                "/f home - teleport to the faction home",
                "/f info [faction] - view faction info",
                "/f list - list all factions",
                "/f chat - toggle faction-only chat on/off",
                "/f chat <message> - send one message to faction chat",
                "/f ally/unally <faction> - manage allies",
                "/f enemy/unenemy <faction> - manage enemies",
                "/f top - view top factions by strength",
                "/f strength - view your faction strength",
                "/f border - toggle claim borders visibility",
        };
        for (String line : lines) {
            player.sendMessage(TextFormat.GRAY + line);
        }
    }
}