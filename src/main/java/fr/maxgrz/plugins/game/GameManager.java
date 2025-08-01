package fr.maxgrz.plugins.game;

import fr.maxgrz.plugins.TreasureHuntPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.CompassMeta;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class GameManager {

    private final TreasureHuntPlugin plugin;
    private final Set<UUID> activePlayers = ConcurrentHashMap.newKeySet();
    private final Map<Location, TreasureType> activeTreasures = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> playerScores = new ConcurrentHashMap<>();

    private boolean gameActive = false;
    private int currentGameId = -1;
    private long gameStartTime;

    private final Random random = new Random();

    public GameManager(TreasureHuntPlugin plugin) {
        this.plugin = plugin;
    }

    public void startGame(int duration) {
        if(gameActive) {
            return;
        }

        gameActive = true;
        gameStartTime = System.currentTimeMillis();
        currentGameId = plugin.getDatabaseManager().createGame();

        activePlayers.clear();
        playerScores.clear();
        activeTreasures.clear();

        spawnInitialTreasures();

        Bukkit.broadcast(Component.text("🎉 CHASSE AU TRÉSOR COMMENCÉE !", NamedTextColor.GOLD));
        Bukkit.broadcast(Component.text("Durée: " + duration + " secondes", NamedTextColor.YELLOW));
        Bukkit.broadcast(Component.text("Tapez /treasure join pour participer !", NamedTextColor.GREEN));

        Location loc = Bukkit.getWorlds().getFirst().getSpawnLocation();
        plugin.getServer().getRegionScheduler().runDelayed(plugin, loc, scheduledTask -> {
            endGame();
        }, duration * 20L);
    }

    public void stopGame() {
        if (!gameActive) {
            return;
        }

        endGame();
    }

    public void endGame() {
        if(!gameActive) {
            return;
        }

        gameActive = false;

        UUID winner = null;
        int maxScore = 0;

        for(Map.Entry<UUID, Integer> entry : playerScores.entrySet()) {
            if(entry.getValue() > maxScore) {
                maxScore = entry.getValue();
                winner = entry.getKey();
            }
        }

        long actualDuration = (System.currentTimeMillis() - gameStartTime) / 1000;
        plugin.getDatabaseManager().endGame(currentGameId, winner, activeTreasures.size(), (int) actualDuration);

        clearAllTreasures();

        Bukkit.broadcast(Component.text("🏁 CHASSE AU TRÉSOR TERMINÉE !", NamedTextColor.RED));

        if (winner != null) {
            Player winnerPlayer = Bukkit.getPlayer(winner);
            String winnerName = winnerPlayer != null ? winnerPlayer.getName() : "Joueur inconnu";
            Bukkit.broadcast(Component.text("🏆 Gagnant: " + winnerName + " avec " + maxScore + " points !", NamedTextColor.GOLD));

            if (winnerPlayer != null && winnerPlayer.isOnline()) {
                giveReward(winnerPlayer, "winner");
            }
        }

        for (UUID playerUuid : activePlayers) {
            Player player = Bukkit.getPlayer(playerUuid);
            if (player != null && player.isOnline()) {
                if (!playerUuid.equals(winner)) {
                    giveReward(player, "participant");
                }

                int score = playerScores.getOrDefault(playerUuid, 0);
                player.sendMessage(Component.text("🎯 Ton score final: " + score + " points", NamedTextColor.AQUA));
            }
        }

        plugin.getLogger().info("Partie terminée - Gagnant: " + (winner != null ? winner.toString() : "Aucun"));
    }

    public void addPlayer(Player player) {
        if (!gameActive) {
            return;
        }

        UUID uuid = player.getUniqueId();
        activePlayers.add(uuid);
        playerScores.put(uuid, 0);

        plugin.getDatabaseManager().createOrUpdatePlayer(uuid, player.getName());

        giveCompass(player);

        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
        player.sendMessage(Component.text("✨ Bonne chance dans ta chasse !", NamedTextColor.GREEN));
    }

    public void removePlayer(Player player) {
        UUID uuid = player.getUniqueId();
        activePlayers.remove(uuid);

        player.getInventory().remove(Material.COMPASS);
        player.sendMessage(Component.text("👋 À bientôt pour une nouvelle chasse !", NamedTextColor.YELLOW));
    }

    public boolean isPlayerInGame(Player player) {
        return activePlayers.contains(player.getUniqueId());
    }

    public void giveCompass(Player player) {
        ItemStack compass = new ItemStack(Material.COMPASS);
        CompassMeta meta = (CompassMeta) compass.getItemMeta();

        meta.displayName(Component.text("🧭 Boussole GPS", NamedTextColor.GOLD));
        meta.lore(Arrays.asList(
                Component.text("Pointe vers le trésor le plus proche", NamedTextColor.GRAY),
                Component.text("Distance: Calcul en cours...", NamedTextColor.GREEN)
        ));

        Location nearest = findNearestTreasure(player.getLocation());
        if (nearest != null) {
            meta.setLodestone(nearest);
            meta.setLodestoneTracked(false);
        }

        compass.setItemMeta(meta);

        player.getInventory().remove(Material.COMPASS);
        player.getInventory().addItem(compass);
    }

    private void spawnInitialTreasures() {
        int MAX_TREASURES = 5;
        for (int i = 0; i < MAX_TREASURES; i++) {
            spawnRandomTreasure();
        }
    }

    private void spawnRandomTreasure() {
        World world = Bukkit.getWorlds().getFirst();
        Location spawnLoc = world.getSpawnLocation();

        int SPAWN_RADIUS = 100;
        int x = spawnLoc.getBlockX() + random.nextInt(SPAWN_RADIUS * 2) - SPAWN_RADIUS;
        int z = spawnLoc.getBlockZ() + random.nextInt(SPAWN_RADIUS * 2) - SPAWN_RADIUS;
        int y = world.getHighestBlockYAt(x, z) + 1;

        Location treasureLoc = new Location(world, x, y, z);

        TreasureType type = TreasureType.values()[random.nextInt(TreasureType.values().length)];

        spawnTreasure(treasureLoc, type.name().toLowerCase());
    }

    public void spawnTreasure(Location location, String typeString) {
        TreasureType type;
        try {
            type = TreasureType.valueOf(typeString.toUpperCase());
        } catch (IllegalArgumentException e) {
            type = TreasureType.COMMON;
        }

        Location blockLoc = location.toBlockLocation();
        blockLoc.getBlock().setType(type.material);
        activeTreasures.put(blockLoc, type);

        location.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, location.add(0.5, 1, 0.5), 10);
        location.getWorld().playSound(location, Sound.BLOCK_CHEST_OPEN, 1.0f, 1.2f);

        plugin.getLogger().info("Trésor " + type.name() + " spawné en " + location.getBlockX() + ", " + location.getBlockY() + ", " + location.getBlockZ());
    }

    public boolean collectTreasure(Player player, Location location) {
        Location blockLoc = location.toBlockLocation();
        TreasureType treasure = activeTreasures.get(blockLoc);
        if (treasure == null) {
            return false;
        }

        UUID playerUuid = player.getUniqueId();
        if (!activePlayers.contains(playerUuid)) {
            player.sendMessage(Component.text("❌ Tu ne participes pas à la chasse !", NamedTextColor.RED));
            return false;
        }

        activeTreasures.remove(blockLoc);
        blockLoc.getBlock().setType(Material.AIR);

        int points = treasure.basePoints;

        playerScores.put(playerUuid, playerScores.getOrDefault(playerUuid, 0) + points);
        plugin.getDatabaseManager().addPoints(playerUuid, points);
        plugin.getDatabaseManager().incrementTreasuresFound(playerUuid);
        plugin.getDatabaseManager().recordTreasureFind(playerUuid, currentGameId, treasure.name(), points, location.getBlockX(), location.getBlockZ());

        player.sendMessage(Component.text("💎 Trésor " + treasure.name() + " trouvé ! +" + points + " points", NamedTextColor.GREEN));
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.5f);
        player.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, player.getLocation(), 20);

        Bukkit.broadcast(Component.text(player.getName() + " a trouvé un trésor " + treasure.name() + " !", NamedTextColor.YELLOW));

        plugin.getServer().getGlobalRegionScheduler().runDelayed(plugin, (task) -> {
            spawnRandomTreasure();
            updateAllCompasses();
        }, 20L); // 1 seconde de délai

        return true;
    }

    private Location findNearestTreasure(Location from) {
        Location nearest = null;
        double nearestDistance = Double.MAX_VALUE;

        for (Location treasureLoc : activeTreasures.keySet()) {
            double distance = from.distance(treasureLoc);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = treasureLoc;
            }
        }

        return nearest;
    }

    private void updateAllCompasses() {
        for (UUID playerUuid : activePlayers) {
            Player player = Bukkit.getPlayer(playerUuid);
            if (player != null && player.isOnline()) {
                giveCompass(player);
            }
        }
    }

    private void clearAllTreasures() {
        for (Location location : activeTreasures.keySet()) {
            location.toBlockLocation().getBlock().setType(Material.AIR);
        }
        activeTreasures.clear();
    }

    private void giveReward(Player player, String type) {
        if ("winner".equals(type)) {
            player.getInventory().addItem(new ItemStack(Material.DIAMOND, 5));
            player.sendMessage(Component.text("🎁 Récompense gagnant: 5 diamants !", NamedTextColor.GOLD));
        } else {
            player.getInventory().addItem(new ItemStack(Material.GOLD_INGOT, 2));
            player.sendMessage(Component.text("🎁 Récompense participation: 2 lingots d'or !", NamedTextColor.YELLOW));
        }
    }

    public boolean isGameActive() {
        return gameActive;
    }

    public int getPlayerScore(UUID playerUuid) {
        return playerScores.getOrDefault(playerUuid, 0);
    }

    public Set<UUID> getActivePlayers() {
        return new HashSet<>(activePlayers);
    }

    public enum TreasureType {
        COMMON(Material.CHEST, 10),
        RARE(Material.ENDER_CHEST, 25),
        LEGENDARY(Material.BEACON, 50);

        public final Material material;
        public final int basePoints;

        TreasureType(Material material, int basePoints) {
            this.material = material;
            this.basePoints = basePoints;
        }
    }
}
