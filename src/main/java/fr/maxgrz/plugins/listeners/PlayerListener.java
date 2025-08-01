package fr.maxgrz.plugins.listeners;

import fr.maxgrz.plugins.TreasureHuntPlugin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

public class PlayerListener implements Listener {

    private final TreasureHuntPlugin plugin;

    public PlayerListener(TreasureHuntPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        plugin.getDatabaseManager().createOrUpdatePlayer(player.getUniqueId(), player.getName());

        if (plugin.getGameManager().isGameActive()) {
            player.sendMessage(Component.text("🎮 Une chasse au trésor est en cours !", NamedTextColor.GREEN));
            player.sendMessage(Component.text("Tapez /treasure join pour participer !", NamedTextColor.YELLOW));
        }

        var stats = plugin.getDatabaseManager().getPlayerStats(player.getUniqueId());
        if (stats != null && stats.totalPoints > 0) {
            player.sendMessage(Component.text("🏆 Tes stats TreasureHunt:", NamedTextColor.GOLD));
            player.sendMessage(Component.text("• Points: " + stats.totalPoints, NamedTextColor.WHITE));
            player.sendMessage(Component.text("• Trésors trouvés: " + stats.treasuresFound, NamedTextColor.WHITE));
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        if (plugin.getGameManager().isPlayerInGame(player)) {
            plugin.getGameManager().removePlayer(player);
            plugin.getLogger().info("Joueur " + player.getName() + " retiré automatiquement de la partie (déconnexion)");
        }
    }
}