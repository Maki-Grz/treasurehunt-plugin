package fr.maxgrz.plugins.commands;

import fr.maxgrz.plugins.TreasureHuntPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class AdminCommand  implements CommandExecutor {

    private final TreasureHuntPlugin plugin;

    public AdminCommand(TreasureHuntPlugin treasureHuntPlugin) {
        this.plugin = treasureHuntPlugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Cette commande est réservée aux joueurs !", NamedTextColor.RED));
            return true;
        }

        if (!player.hasPermission("treasurehunt.admin")) {
            player.sendMessage(Component.text("Vous n'avez pas la permission d'exécuter cette commande.", NamedTextColor.RED));
            return true;
        }

        if (args.length == 0) {
            showHelp(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "start" -> plugin.getGameManager().startGame(Integer.parseInt(args[1].toLowerCase()));
            case "stop" -> plugin.getGameManager().stopGame();
            default -> {
                player.sendMessage(Component.text("Sous-commande inconnue. Utilisez /commande help pour l'aide.", NamedTextColor.YELLOW));
                return true;
            }
        }
        return true;
    }

    private void showHelp(Player player) {
        player.sendMessage(Component.text("=== TreasureHunt Admin Commands ===", NamedTextColor.GOLD));
        player.sendMessage(Component.text("/treasure start <duration>", NamedTextColor.YELLOW)
                .append(Component.text(" - Commencer la chasse", NamedTextColor.WHITE)));
        player.sendMessage(Component.text("/treasure stop", NamedTextColor.YELLOW)
                .append(Component.text(" - Arrêter la chasse", NamedTextColor.WHITE)));
    }
}
