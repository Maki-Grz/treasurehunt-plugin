package fr.maxgrz.plugins.data;

import fr.maxgrz.plugins.TreasureHuntPlugin;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class DatabaseManager {

    private final TreasureHuntPlugin plugin;
    private final String databasePath;

    public DatabaseManager(TreasureHuntPlugin plugin) throws SQLException {
        this.plugin = plugin;
        this.databasePath = setupDatabase();
        createTables();
    }

    private String setupDatabase() {
        File dataFolder = plugin.getDataFolder();
        if (!dataFolder.exists()) {
            dataFolder.mkdir();
        }

        return "jdbc:sqlite:" + dataFolder.getAbsolutePath() + "/treasurehunt.db";
    }

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(databasePath);
    }

    private void createTables() throws SQLException {
        String[] tables = {
                """
            CREATE TABLE IF NOT EXISTS players (
                uuid VARCHAR(36) PRIMARY KEY,
                name VARCHAR(16) NOT NULL,
                total_points INTEGER DEFAULT 0,
                treasures_found INTEGER DEFAULT 0,
                games_played INTEGER DEFAULT 0,
                best_time INTEGER DEFAULT 0,
                last_played TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
            """,
                """
            CREATE TABLE IF NOT EXISTS games (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                start_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                end_time TIMESTAMP,
                winner_uuid VARCHAR(36),
                total_treasures INTEGER DEFAULT 0,
                duration INTEGER DEFAULT 0
            )
            """,
                """
            CREATE TABLE IF NOT EXISTS treasure_finds (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                player_uuid VARCHAR(36) NOT NULL,
                game_id INTEGER,
                treasure_type VARCHAR(20) NOT NULL,
                points_earned INTEGER NOT NULL,
                find_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                location_x INTEGER NOT NULL,
                location_z INTEGER NOT NULL,
                FOREIGN KEY (player_uuid) REFERENCES players(uuid),
                FOREIGN KEY (game_id) REFERENCES games(id)
            )
            """
        };

        try (Connection conn = getConnection()) {
            for (String table : tables) {
                try (PreparedStatement stmt = conn.prepareStatement(table)) {
                    stmt.execute();
                }
            }
        }

        plugin.getLogger().info("Tables de base de données créées avec succès !");
    }

    public void createOrUpdatePlayer(UUID uuid, String name) {
        String sql = """
            INSERT OR REPLACE INTO players (uuid, name, total_points, treasures_found, games_played, best_time)
            VALUES (?, ?, 
                COALESCE((SELECT total_points FROM players WHERE uuid = ?), 0),
                COALESCE((SELECT treasures_found FROM players WHERE uuid = ?), 0),
                COALESCE((SELECT games_played FROM players WHERE uuid = ?), 0),
                COALESCE((SELECT best_time FROM players WHERE uuid = ?), 0)
            )
        """;

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, uuid.toString());
            stmt.setString(2, name);
            stmt.setString(3, uuid.toString());
            stmt.setString(4, uuid.toString());
            stmt.setString(5, uuid.toString());
            stmt.setString(6, uuid.toString());

            stmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().severe("Erreur création joueur: " + e.getMessage());
        }
    }

    public PlayerStats getPlayerStats(UUID uuid) {
        String sql = "SELECT * FROM players WHERE uuid = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, uuid.toString());
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return new PlayerStats(
                        UUID.fromString(rs.getString("uuid")),
                        rs.getString("name"),
                        rs.getInt("total_points"),
                        rs.getInt("treasures_found"),
                        rs.getInt("games_played"),
                        rs.getInt("best_time")
                );
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Erreur récupération stats: " + e.getMessage());
        }

        return null;
    }

    public void addPoints(UUID uuid, int points) {
        String sql = "UPDATE players SET total_points = total_points + ? WHERE uuid = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, points);
            stmt.setString(2, uuid.toString());
            stmt.executeUpdate();

        } catch (SQLException e) {
            plugin.getLogger().severe("Erreur ajout points: " + e.getMessage());
        }
    }

    public void incrementTreasuresFound(UUID uuid) {
        String sql = "UPDATE players SET treasures_found = treasures_found + 1 WHERE uuid = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, uuid.toString());
            stmt.executeUpdate();

        } catch (SQLException e) {
            plugin.getLogger().severe("Erreur incrémentation trésors: " + e.getMessage());
        }
    }

    public List<PlayerStats> getTopPlayers(int limit) {
        String sql = "SELECT * FROM players ORDER BY total_points DESC LIMIT ?";
        List<PlayerStats> topPlayers = new ArrayList<>();

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, limit);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                topPlayers.add(new PlayerStats(
                        UUID.fromString(rs.getString("uuid")),
                        rs.getString("name"),
                        rs.getInt("total_points"),
                        rs.getInt("treasures_found"),
                        rs.getInt("games_played"),
                        rs.getInt("best_time")
                ));
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Erreur récupération top: " + e.getMessage());
        }

        return topPlayers;
    }

    public int createGame() {
        String sql = "INSERT INTO games (start_time) VALUES (CURRENT_TIMESTAMP)";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {

            stmt.executeUpdate();
            ResultSet rs = stmt.getGeneratedKeys();

            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Erreur création partie: " + e.getMessage());
        }

        return -1;
    }

    public void endGame(int gameId, UUID winner, int totalTreasures, int duration) {
        String sql = "UPDATE games SET end_time = CURRENT_TIMESTAMP, winner_uuid = ?, total_treasures = ?, duration = ? WHERE id = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, winner != null ? winner.toString() : null);
            stmt.setInt(2, totalTreasures);
            stmt.setInt(3, duration);
            stmt.setInt(4, gameId);
            stmt.executeUpdate();

        } catch (SQLException e) {
            plugin.getLogger().severe("Erreur fin partie: " + e.getMessage());
        }
    }

    public void recordTreasureFind(UUID playerUuid, int gameId, String treasureType, int points, int x, int z) {
        String sql = "INSERT INTO treasure_finds (player_uuid, game_id, treasure_type, points_earned, location_x, location_z) VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, playerUuid.toString());
            stmt.setInt(2, gameId);
            stmt.setString(3, treasureType);
            stmt.setInt(4, points);
            stmt.setInt(5, x);
            stmt.setInt(6, z);
            stmt.executeUpdate();

        } catch (SQLException e) {
            plugin.getLogger().severe("Erreur enregistrement trouvaille: " + e.getMessage());
        }
    }

    public void close() {
        plugin.getLogger().info("Base de données fermée.");
    }

    public static class PlayerStats {
        public final UUID uuid;
        public final String name;
        public final int totalPoints;
        public final int treasuresFound;
        public final int gamesPlayed;
        public final int bestTime;

        public PlayerStats(UUID uuid, String name, int totalPoints, int treasuresFound, int gamesPlayed, int bestTime) {
            this.uuid = uuid;
            this.name = name;
            this.totalPoints = totalPoints;
            this.treasuresFound = treasuresFound;
            this.gamesPlayed = gamesPlayed;
            this.bestTime = bestTime;
        }
    }
}