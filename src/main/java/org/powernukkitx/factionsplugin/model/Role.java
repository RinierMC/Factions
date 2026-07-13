package org.powernukkitx.factionsplugin.model;

public enum Role {

    MEMBER("*", 1),
    OFFICER("**", 2),
    LEADER("***", 3);

    private final String symbol;
    private final int weight;

    Role(String symbol, int weight) {
        this.symbol = symbol;
        this.weight = weight;
    }

    public int getWeight() {
        return weight;
    }

    public String getSymbol() {
        return symbol;
    }

    public boolean outranks(Role other) {
        return this.weight > other.weight;
    }
}
