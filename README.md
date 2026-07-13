# Factions Plugin

A clean, lightweight faction management system for PowerNukkitX servers.This plugin focuses on faction mechanics. It is designed as a solid core that can be extended by other plugins.

---

## Features

- ✅ Full faction lifecycle – create, disband, invite, accept, kick, promote, demote, leave
- ✅ Land claiming with a strength‑based economy
- ✅ Strength system – gain/lose strength on kills, each claim costs 100 strength
- ✅ Alliances and enemies – ally/neutral/enemy diplomacy
- ✅ Faction home – set and teleport
- ✅ Claim borders – toggle visible particle borders (officers+)
- ✅ Faction chat – toggle private chat with `/f chat`
- ✅ Chunk notifications – enter/leave messages with titles
- ✅ Top factions – list by strength
- ✅ Optional Ranks integration – placeholders `{faction}`, `{faction_role}`, `{faction_stars}`
- ✅ Developer API – `FactionAPI` for external plugins

---

## Installation

1. Place the plugin JAR in your `plugins/` folder.
2. Restart the server.
3. Configuration files (`config.yml`, `factions.yml`) will be generated automatically.
4. (Optional) Install the **Ranks** plugin for placeholder support – the integration works automatically.

---

## Commands

All commands are accessed via `/f`, `/faction`, or `/factions`.

| Command | Description | Permission |
|---------|-------------|------------|
| `/f create <name>` | Create a new faction | `factions.command.f` |
| `/f disband` | Disband your faction (leader only) | `factions.command.f` |
| `/f invite <player>` | Invite a player | `factions.command.f` |
| `/f accept [faction]` | Accept a pending invite | `factions.command.f` |
| `/f decline [faction]` | Decline a pending invite | `factions.command.f` |
| `/f join <faction>` | Join a faction via invite (alias for accept) | `factions.command.f` |
| `/f leave` | Leave your faction | `factions.command.f` |
| `/f kick <player>` | Kick a member | `factions.command.f` |
| `/f promote <player>` | Promote a member (leader only) | `factions.command.f` |
| `/f demote <player>` | Demote a member (leader only) | `factions.command.f` |
| `/f claim` | Claim the chunk you are standing in | `factions.command.f` |
| `/f unclaim` | Unclaim the chunk you are standing in | `factions.command.f` |
| `/f sethome` | Set the faction home to your location | `factions.command.f` |
| `/f home` | Teleport to the faction home | `factions.command.f` |
| `/f info [faction]` | Show faction information | `factions.command.f` |
| `/f list` | List all factions | `factions.command.f` |
| `/f chat` | Toggle faction‑only chat | `factions.command.f` |
| `/f chat <message>` | Send a one‑off faction message | `factions.command.f` |
| `/f ally <faction>` | Send an ally request (leader only) | `factions.command.f` |
| `/f unally <faction>` | Remove an alliance (leader only) | `factions.command.f` |
| `/f enemy <faction>` | Declare a faction as enemy (leader only) | `factions.command.f` |
| `/f unenemy <faction>` | Remove enemy status (leader only) | `factions.command.f` |
| `/f strength` | View your faction's strength and claim requirements | `factions.command.f` |
| `/f border` | Toggle claim border visibility (officer+) | `factions.command.f` |
| `/f top` | Show the top 10 factions by strength | `factions.command.f` |
| `/f allyaccept` | Accept a pending ally request (leader only) | `factions.command.f` |
| `/f allydecline` | Decline a pending ally request (leader only) | `factions.command.f` |

---

## Permissions

| Permission | Description | Default |
|------------|-------------|---------|
| `factions.command.f` | Allows all `/f` commands | `true` |
| `factions.admin` | Bypass claim protection (build/break anywhere) | `op` |

---

## Configuration

### `factions.yml`

Stores all faction data. It is auto‑generated and maintained by the plugin.

```yaml
MyFaction:
  leader: "uuid-of-leader"
  strength: 100
  members:
    "uuid1": "LEADER"
    "uuid2": "MEMBER"
  invites:
    - "uuid-invited"
  claims:
    - "world;0;0"
    - "world;0;1"
  allies:
    - "otherfaction"
  enemies:
    - "enemyfaction"
  home:
    level: "world"
    x: 0.0
    y: 70.0
    z: 0.0
```

- **strength** – starts at 100; each claim costs 100.
- **members** – map of UUID → Role (`LEADER`, `OFFICER`, `MEMBER`)
- **claims** – list of serialised chunks (`levelName;chunkX;chunkZ`)
- **allies** / **enemies** – list of faction names (lowercase)
- **home** – optional; set with `/f sethome`

### `config.yml`

Currently only contains a placeholder; future versions may add options.

---

## Placeholders (Ranks Integration)

If the **Ranks plugin** is installed, the following placeholders become available in rank display strings (e.g., in `ranks.yml`):

- `{faction}` – the player's faction name
- `{faction_role}` – the player's role: `MEMBER`, `OFFICER`, or `LEADER`
- `{faction_stars}` – the role symbol: `*`, `**`, or `***`

Example rank display:
```yaml
display: "&7[{faction}{faction_stars}] &r"
```
Shows as `[MyFaction***] PlayerName` for the leader of `MyFaction`.

**No action is required** – the integration is automatic. If Ranks is not installed, placeholders are simply ignored.

---

## Developer API

Other plugins can access faction data via the `FactionAPI` class.

**Package:** `org.powernukkitx.factionsplugin.api.FactionAPI`

### Methods

| Method | Description |
|--------|-------------|
| `Faction getPlayerFaction(Player)` | Returns the player's `Faction` object, or `null` |
| `String getPlayerFactionName(Player)` | Returns the faction name, or `null` |
| `Role getPlayerRole(Player)` | Returns the player's `Role`, or `null` |
| `List<UUID> getFactionMembers(Faction)` | Returns a copy of the member UUIDs |
| `Set<ClaimedChunk> getFactionClaims(Faction)` | Returns a copy of the claimed chunks |
| `int getFactionStrength(Faction)` | Returns the faction's strength |
| `boolean areSameFaction(Player, Player)` | Checks if two players are in the same faction |
| `boolean areAllied(Player, Player)` | Checks if two players' factions are allied |
| `Faction getFaction(String)` | Gets a faction by name (case‑insensitive) |
| `Map<String, Faction> getAllFactions()` | Returns an unmodifiable map of all factions |

### Usage Example

```java
import org.powernukkitx.Player;
import org.powernukkitx.factionsplugin.api.FactionAPI;
import org.powernukkitx.factionsplugin.model.Faction;
import org.powernukkitx.factionsplugin.model.Role;

public class MyPluginListener implements Listener {
    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Faction faction = FactionAPI.getPlayerFaction(player);
        if (faction != null) {
            Role role = FactionAPI.getPlayerRole(player);
            player.sendMessage("Welcome to " + faction.getName() + "! You are a " + role.name());
        }
    }
}
```

> **Note:** To use the API, add the Factions plugin as a `provided` dependency in your plugin's `pom.xml`.

---

## Support

For issues or suggestions, please open an issue on the project repository.

---