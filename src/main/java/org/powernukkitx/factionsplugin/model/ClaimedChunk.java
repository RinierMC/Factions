package org.powernukkitx.factionsplugin.model;

import java.util.Objects;

public record ClaimedChunk(String levelName, int chunkX, int chunkZ) {

    public String serialize() {
        return levelName + ";" + chunkX + ";" + chunkZ;
    }

    public static ClaimedChunk deserialize(String raw) {
        String[] parts = raw.split(";");
        return new ClaimedChunk(parts[0], Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
    }
}