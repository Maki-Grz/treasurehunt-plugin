package fr.maxgrz.plugins.listeners;

import fr.maxgrz.plugins.TreasureHuntPlugin;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.block.Action;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

public class TreasureListener implements Listener {

    private final TreasureHuntPlugin plugin;

    public TreasureListener(TreasureHuntPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Material blockType = event.getBlock().getType();

        if (blockType == Material.CHEST || blockType == Material.ENDER_CHEST || blockType == Material.BEACON) {

            Location blockLoc = event.getBlock().getLocation().toBlockLocation();
            boolean isTreasure = plugin.getGameManager().collectTreasure(player, blockLoc);

            if (isTreasure) {
                event.setCancelled(true);

                plugin.getGameManager().giveCompass(player);
            }
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();

        if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            if (event.getClickedBlock() != null) {
                Material blockType = event.getClickedBlock().getType();

                if (blockType == Material.CHEST || blockType == Material.ENDER_CHEST || blockType == Material.BEACON) {

                    boolean isTreasure = plugin.getGameManager().collectTreasure(player, event.getClickedBlock().getLocation().toBlockLocation());

                    if (isTreasure) {
                        event.setCancelled(true);

                        plugin.getGameManager().giveCompass(player);
                    }
                }
            }
        }

        if (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            if (player.getInventory().getItemInMainHand().getType() == Material.COMPASS) {

                if (plugin.getGameManager().isPlayerInGame(player)) {

                    plugin.getGameManager().giveCompass(player);
                    player.sendMessage(Component.text("🧭 Boussole mise à jour !", NamedTextColor.GREEN));

                    event.setCancelled(true);
                }
            }
        }
    }
}