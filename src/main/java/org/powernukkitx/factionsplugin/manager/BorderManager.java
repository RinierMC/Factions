package org.powernukkitx.factionsplugin.manager;

import org.powernukkitx.Player;
import org.powernukkitx.Server;
import org.powernukkitx.factionsplugin.FactionsPlugin;
import org.powernukkitx.factionsplugin.model.ClaimedChunk;
import org.powernukkitx.factionsplugin.model.Faction;
import org.powernukkitx.level.Location;
import org.powernukkitx.level.particle.ExplodeParticle;
import org.powernukkitx.utils.TextFormat;

import java.util.*;

public class BorderManager {

    private final FactionsPlugin plugin;
    private final Map<UUID, Boolean> showingBorders = new HashMap<>();
    private final Map<UUID, Set<ClaimedChunk>> displayedChunks = new HashMap<>();

    private static final int PARTICLE_STEP = 2;
    private static final int HEIGHT_STEP = 4;
    private static final int UPDATE_INTERVAL = 5; // ticks (0.25 seconds)

    public BorderManager(FactionsPlugin plugin) {
        this.plugin = plugin;
        startBorderUpdater();
    }

    public void startShowingBorders(Player player) {
        UUID uuid = player.getUniqueId();
        showingBorders.put(uuid, true);
        displayedChunks.put(uuid, new HashSet<>());
    }

    public void stopShowingBorders(Player player) {
        UUID uuid = player.getUniqueId();
        showingBorders.remove(uuid);
        displayedChunks.remove(uuid);
    }

    public boolean isShowingBorders(UUID uuid) {
        return showingBorders.getOrDefault(uuid, false);
    }

    private void startBorderUpdater() {
        Server.getInstance().getScheduler().scheduleRepeatingTask(plugin, () -> {
            for (Player player : Server.getInstance().getOnlinePlayers().values()) {
                if (isShowingBorders(player.getUniqueId())) {
                    updateBorders(player);
                }
            }
        }, UPDATE_INTERVAL);
    }

    private void updateBorders(Player player) {
        UUID uuid = player.getUniqueId();
        FactionManager factionManager = plugin.getFactionManager();

        String worldName = player.getLevel().getFolderName();
        Set<ClaimedChunk> allClaims = new HashSet<>();

        for (Faction faction : factionManager.getAllFactions().values()) {
            for (ClaimedChunk chunk : faction.getClaims()) {
                if (chunk.levelName().equals(worldName)) {
                    allClaims.add(chunk);
                }
            }
        }

        Set<ClaimedChunk> previousChunks = displayedChunks.getOrDefault(uuid, new HashSet<>());
        Set<ClaimedChunk> currentChunks = new HashSet<>();

        int viewDistance = 16; // Chunks
        int playerChunkX = player.getFloorX() >> 4;
        int playerChunkZ = player.getFloorZ() >> 4;

        for (ClaimedChunk chunk : allClaims) {
            int dx = Math.abs(chunk.chunkX() - playerChunkX);
            int dz = Math.abs(chunk.chunkZ() - playerChunkZ);
            if (dx <= viewDistance && dz <= viewDistance) {
                currentChunks.add(chunk);
            }
        }

        for (ClaimedChunk chunk : previousChunks) {
            if (!currentChunks.contains(chunk)) {

            }
        }

        for (ClaimedChunk chunk : currentChunks) {
            Faction owner = factionManager.getFactionOwning(chunk);
            if (owner != null) {
                showChunkBorder(player, chunk, owner);
            }
        }

        displayedChunks.put(uuid, currentChunks);
    }

    private void showChunkBorder(Player player, ClaimedChunk chunk, Faction owner) {
        FactionManager factionManager = plugin.getFactionManager();
        Faction playerFaction = factionManager.getFactionOf(player.getUniqueId());

        int particleColor;
        if (playerFaction != null && playerFaction == owner) {
            particleColor = 43;
        } else if (playerFaction != null && playerFaction.isAllied(owner.getName().toLowerCase())) {
            particleColor = 42;
        } else if (playerFaction != null && playerFaction.isEnemy(owner.getName().toLowerCase())) {
            particleColor = 44;
        } else {
            particleColor = 40;
        }

        String levelName = chunk.levelName();
        int chunkX = chunk.chunkX();
        int chunkZ = chunk.chunkZ();
        org.powernukkitx.level.Level level = Server.getInstance().getLevelByName(levelName);

        if (level == null) return;

        int minX = chunkX << 4;
        int maxX = minX + 15;
        int minZ = chunkZ << 4;
        int maxZ = minZ + 15;
        int y = (int) player.getY();

        double px = player.getX();
        double pz = player.getZ();
        boolean nearBorder = px < minX + 10 || px > maxX - 10 || pz < minZ + 10 || pz > maxZ - 10;

        if (!nearBorder) return;

        for (int height = y - 5; height <= y + 5; height += HEIGHT_STEP) {
            for (int x = minX; x <= maxX; x += PARTICLE_STEP) {
                spawnParticle(player, x, height, minZ);
            }
            for (int x = minX; x <= maxX; x += PARTICLE_STEP) {
                spawnParticle(player, x, height, maxZ);
            }
            for (int z = minZ; z <= maxZ; z += PARTICLE_STEP) {
                spawnParticle(player, minX, height, z);
            }
            for (int z = minZ; z <= maxZ; z += PARTICLE_STEP) {
                spawnParticle(player, maxX, height, z);
            }
        }
    }

    private void spawnParticle(Player player, int x, int y, int z) {
        Location loc = new Location(
                x + 0.5,
                (double) y,
                z + 0.5,
                player.getLevel()
        );

        player.getLevel().addParticle(new ExplodeParticle(loc));
    }
}