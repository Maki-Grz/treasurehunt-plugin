package fr.maxgrz.plugins;

import fr.maxgrz.plugins.commands.AdminCommand;
import fr.maxgrz.plugins.commands.TreasureCommand;
import fr.maxgrz.plugins.data.DatabaseManager;
import fr.maxgrz.plugins.game.GameManager;
import fr.maxgrz.plugins.listeners.PlayerListener;
import fr.maxgrz.plugins.listeners.TreasureListener;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

public class TreasureHuntPlugin extends JavaPlugin {
    private static TreasureHuntPlugin instance;
    private DatabaseManager databaseManager;
    private GameManager gameManager;

    @Override
    public void onEnable() {
        instance = this;

        try {
            databaseManager = new DatabaseManager(this);
            getLogger().info("Database manager initialized");
        } catch (Exception e) {
            getLogger().severe(e.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        gameManager = new GameManager(this);

        getCommand("treasure").setExecutor(new TreasureCommand(this));
        getCommand("treasureadmin").setExecutor(new AdminCommand(this));

        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        getServer().getPluginManager().registerEvents(new TreasureListener(this), this);

        Bukkit.getConsoleSender().sendMessage(
                Component.text("[Treasure Hunt Plugin]").color(NamedTextColor.YELLOW)
        );

        getLogger().info("Treasure Hunt Plugin enabled");
    }

    @Override
    public void onDisable() {
        if(gameManager != null && gameManager.isGameActive()) {
            gameManager.stopGame();
        }

        if (databaseManager != null) {
            databaseManager.close();
        }

        getLogger().info("Treasure Hunt Plugin disabled");
    }

    public static TreasureHuntPlugin getInstance() {
        return instance;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public GameManager getGameManager() {
        return gameManager;
    }
}