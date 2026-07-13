package org.powernukkitx.factionsplugin;

import org.powernukkitx.Player;
import org.powernukkitx.factionsplugin.command.FactionCommand;
import org.powernukkitx.factionsplugin.listener.FactionListener;
import org.powernukkitx.factionsplugin.manager.BorderManager;
import org.powernukkitx.factionsplugin.manager.FactionManager;
import org.powernukkitx.factionsplugin.model.Faction;
import org.powernukkitx.factionsplugin.model.Role;
import org.powernukkitx.plugin.Plugin;
import org.powernukkitx.plugin.PluginBase;
import org.powernukkitx.utils.TextFormat;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

public class FactionsPlugin extends PluginBase {

    public static FactionsPlugin INSTANCE;

    private FactionManager factionManager;
    private BorderManager borderManager;

    public FactionsPlugin() {
        INSTANCE = this;
    }

    @Override
    public void onLoad() {
        getLogger().info(TextFormat.WHITE + "FactionsPlugin is loading...");
    }

    @Override
    public void onEnable() {
        getDataFolder().mkdirs();
        saveDefaultConfig();

        this.factionManager = new FactionManager(this);
        this.borderManager = new BorderManager(this);

        getServer().getPluginManager().registerEvents(new FactionListener(this), this);
        getServer().getCommandMap().register("factionsplugin", new FactionCommand(this));

        getServer().getScheduler().scheduleDelayedTask(this, this::registerPlaceholderResolver, 100);

        getLogger().info(TextFormat.DARK_GREEN + "FactionsPlugin has been enabled!");
        getLogger().info(TextFormat.DARK_GREEN + "Loaded " + factionManager.getAllFactions().size() + " faction(s)");
        getLogger().info(TextFormat.DARK_GREEN + "Border system started");
    }

    @Override
    public void onDisable() {
        if (factionManager != null) {
            factionManager.save();
        }
        getLogger().info(TextFormat.DARK_RED + "FactionsPlugin has been disabled!");
    }

    public FactionManager getFactionManager() {
        return factionManager;
    }

    public BorderManager getBorderManager() {
        return borderManager;
    }

    private void registerPlaceholderResolver() {
        try {
            Plugin ranksPlugin = getServer().getPluginManager().getPlugin("Ranks");
            if (ranksPlugin == null) {
                getLogger().info("Ranks plugin not found - faction placeholders will not be available.");
                return;
            }

            ClassLoader ranksClassLoader = ranksPlugin.getClass().getClassLoader();
            Class<?> ranksApiClass;
            Class<?> resolverInterface;

            try {
                ranksApiClass = Class.forName("org.powernukkitx.ranks.RanksAPI", true, ranksClassLoader);
                resolverInterface = Class.forName("org.powernukkitx.ranks.PlaceholderResolver", true, ranksClassLoader);
            } catch (ClassNotFoundException e) {
                ranksApiClass = Class.forName("org.powernukkitx.ranks.RanksAPI");
                resolverInterface = Class.forName("org.powernukkitx.ranks.PlaceholderResolver");
            }

            Method registerMethod = ranksApiClass.getMethod("registerPlaceholderResolver", resolverInterface);

            InvocationHandler handler = (proxy, method, args) -> {
                if (method.getName().equals("resolve")) {
                    String tag = (String) args[0];
                    Player player = (Player) args[1];
                    Faction faction = getFactionManager().getFactionOf(player.getUniqueId());
                    if (faction == null) {
                        return null;
                    }
                    Role role = faction.getRole(player.getUniqueId());
                    switch (tag.toLowerCase()) {
                        case "faction":       return faction.getName();
                        case "faction_role":  return role == null ? "" : role.name();
                        case "faction_stars": return role == null ? "" : role.getSymbol();
                        default:              return null;
                    }
                }
                if (method.getName().equals("toString")) return "FactionPlaceholderResolver";
                if (method.getName().equals("hashCode")) return System.identityHashCode(proxy);
                if (method.getName().equals("equals")) return proxy == args[0];
                return null;
            };

            Object resolver = Proxy.newProxyInstance(
                    resolverInterface.getClassLoader(),
                    new Class<?>[]{resolverInterface},
                    handler
            );

            registerMethod.invoke(null, resolver);
            getLogger().info("Registered faction placeholders with Ranks plugin.");
        } catch (ClassNotFoundException e) {
            getLogger().info("Ranks API classes not found - faction placeholders will not be available.");
        } catch (Exception e) {
            getLogger().warning("Failed to register placeholder resolver: " + e.getMessage());
        }
    }
}