package fr.maxgrz.plugins.commands;

import fr.maxgrz.plugins.TreasureHuntPlugin;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.jetbrains.annotations.NotNull;

public class TreasureCommand implements CommandExecutor {

    private final TreasureHuntPlugin plugin;

    public TreasureCommand(TreasureHuntPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Cette commande est réservée aux joueurs !", NamedTextColor.RED));
            return true;
        }

        if (args.length == 0) {
            showHelp(player);
            return true;
        }

        return switch (args[0].toLowerCase()) {
            case "join" -> handleJoin(player);
            case "leave" -> handleLeave(player);
            case "stats" -> handleStats(player);
            case "top" -> handleTop(player);
            case "compass" -> handleCompass(player);
            default -> {
                showHelp(player);
                yield true;
            }
        };
    }

    private void showHelp(Player player) {
        player.sendMessage(Component.text("=== TreasureHunt Commands ===", NamedTextColor.GOLD));
        player.sendMessage(Component.text("/treasure join", NamedTextColor.YELLOW)
                .append(Component.text(" - Rejoindre la chasse", NamedTextColor.WHITE)));
        player.sendMessage(Component.text("/treasure leave", NamedTextColor.YELLOW)
                .append(Component.text(" - Quitter la chasse", NamedTextColor.WHITE)));
        player.sendMessage(Component.text("/treasure stats", NamedTextColor.YELLOW)
                .append(Component.text(" - Voir tes statistiques", NamedTextColor.WHITE)));
        player.sendMessage(Component.text("/treasure top", NamedTextColor.YELLOW)
                .append(Component.text(" - Classement global", NamedTextColor.WHITE)));
        player.sendMessage(Component.text("/treasure compass", NamedTextColor.YELLOW)
                .append(Component.text(" - Nouveau compass GPS", NamedTextColor.WHITE)));
    }

    @SuppressWarnings("SameReturnValue")
    private boolean handleJoin(Player player) {
        if (!plugin.getGameManager().isGameActive()) {
            player.sendMessage(Component.text("❌ Aucune chasse au trésor en cours !", NamedTextColor.RED));
            return true;
        }

        if (plugin.getGameManager().isPlayerInGame(player)) {
            player.sendMessage(Component.text("⚠️ Tu participes déjà à la chasse !", NamedTextColor.YELLOW));
            return true;
        }

        plugin.getGameManager().addPlayer(player);
        player.sendMessage(Component.text("🎉 Tu as rejoint la chasse au trésor !", NamedTextColor.GREEN));
        player.sendMessage(Component.text("💡 Utilise ta boussole pour trouver les trésors !", NamedTextColor.AQUA));

        return true;
    }

    private boolean handleLeave(Player player) {
        if (!plugin.getGameManager().isPlayerInGame(player)) {
            player.sendMessage(Component.text("❌ Tu ne participes pas à la chasse !", NamedTextColor.RED));
            return true;
        }

        plugin.getGameManager().removePlayer(player);
        player.sendMessage(Component.text("👋 Tu as quitté la chasse au trésor !", NamedTextColor.YELLOW));

        return true;
    }

    private boolean handleStats(Player player) {
        var stats = plugin.getDatabaseManager().getPlayerStats(player.getUniqueId());

        if (stats == null) {
            player.sendMessage(Component.text("❌ Aucune statistique trouvée !", NamedTextColor.RED));
            return true;
        }

        player.sendMessage(Component.text("📊 Tes statistiques :", NamedTextColor.GOLD));
        player.sendMessage(Component.text("• Points totaux: " + stats.totalPoints, NamedTextColor.WHITE));
        player.sendMessage(Component.text("• Trésors trouvés: " + stats.treasuresFound, NamedTextColor.WHITE));
        player.sendMessage(Component.text("• Parties jouées: " + stats.gamesPlayed, NamedTextColor.WHITE));

        if (plugin.getGameManager().isPlayerInGame(player)) {
            int currentScore = plugin.getGameManager().getPlayerScore(player.getUniqueId());
            player.sendMessage(Component.text("• Score actuel: " + currentScore, NamedTextColor.GREEN));
        }

        return true;
    }

    private boolean handleTop(Player player) {
        var topPlayers = plugin.getDatabaseManager().getTopPlayers(10);

        if (topPlayers.isEmpty()) {
            player.sendMessage(Component.text("❌ Aucun classement disponible !", NamedTextColor.RED));
            return true;
        }

        player.sendMessage(Component.text("🏆 Classement global :", NamedTextColor.GOLD));

        for (int i = 0; i < topPlayers.size(); i++) {
            var stats = topPlayers.get(i);
            String position = (i + 1) + ". ";

            Component line = Component.text(position, NamedTextColor.YELLOW)
                    .append(Component.text(stats.name, NamedTextColor.WHITE))
                    .append(Component.text(" - " + stats.totalPoints + " points", NamedTextColor.GREEN));

            player.sendMessage(line);
        }

        return true;
    }

    private boolean handleCompass(Player player) {
        if (!plugin.getGameManager().isPlayerInGame(player)) {
            player.sendMessage(Component.text("❌ Tu ne participes pas à la chasse !", NamedTextColor.RED));
            return true;
        }

        plugin.getGameManager().giveCompass(player);
        player.sendMessage(Component.text("🧭 Nouvelle boussole reçue !", NamedTextColor.GREEN));

        return true;
    }
}