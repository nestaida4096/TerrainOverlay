package io.github.nestaida4096.terrainoverlay;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.world.World;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/** Persistent, per-world and per-dimension waypoint storage. */
public final class WaypointStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Random RANDOM = new Random();
    private static final Path ROOT = FabricLoader.getInstance().getConfigDir().resolve("terrainoverlay").resolve("waypoints");
    private static List<Waypoint> waypoints = new ArrayList<>();
    private static String loadedKey = "";
    private WaypointStore() {}

    public static final class Waypoint {
        public String name;
        public double x, y, z;
        /** RGB, 0xRRGGBB. */
        public int color;
        public Waypoint(String name, double x, double y, double z, int color) {
            this.name = name; this.x = x; this.y = y; this.z = z; this.color = color & 0xFFFFFF;
        }
    }

    public static synchronized List<Waypoint> all() { loadIfNeeded(); return List.copyOf(waypoints); }

    public static synchronized Waypoint add(String name, double x, double y, double z, Integer color) throws IOException {
        loadIfNeeded();
        String clean = name == null ? "" : name.trim();
        if (clean.isEmpty() || clean.length() > 48) throw new IllegalArgumentException("Name must contain 1-48 characters.");
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) throw new IllegalArgumentException("Coordinates must be finite.");
        Waypoint point = new Waypoint(clean, x, y, z, color == null ? RANDOM.nextInt(0x1000000) : color);
        waypoints.add(point); save(); return point;
    }

    public static synchronized void update(Waypoint target, String name, double x, double y, double z, Integer color) throws IOException {
        loadIfNeeded();
        String clean = name == null ? "" : name.trim();
        if (clean.isEmpty() || clean.length() > 48) throw new IllegalArgumentException("Name must contain 1-48 characters.");
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) throw new IllegalArgumentException("Coordinates must be finite.");
        int index = waypoints.indexOf(target);
        if (index < 0) throw new IllegalStateException("Waypoint no longer exists in this world.");
        waypoints.set(index, new Waypoint(clean, x, y, z, color == null ? target.color : color));
        save();
    }

    public static synchronized void remove(Waypoint point) throws IOException {
        loadIfNeeded();
        if (!waypoints.remove(point)) throw new IllegalStateException("Waypoint no longer exists in this world.");
        save();
    }

    public static void teleport(Waypoint point) { teleportTo(point.x, point.y, point.z); }

    public static void teleportTo(double x, double y, double z) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.getNetworkHandler() == null) return;
        MinecraftServer server = client.getServer();
        if (server != null) {
            var playerId = client.player.getUuid();
            var dimension = client.world.getRegistryKey();
            server.execute(() -> {
                ServerPlayerEntity serverPlayer = server.getPlayerManager().getPlayer(playerId);
                ServerWorld targetWorld = server.getWorld(dimension);
                if (serverPlayer != null && targetWorld != null)
                    serverPlayer.teleport(targetWorld, x, y, z, serverPlayer.getYaw(), serverPlayer.getPitch());
            });
        } else {
            // Multiplayer teleport remains subject to the server's command permission and policy.
            client.getNetworkHandler().sendChatCommand(String.format(Locale.ROOT, "tp @s %.3f %.3f %.3f", x, y, z));
        }
    }

    public static synchronized Waypoint nearest(double x, double z) {
        loadIfNeeded();
        return waypoints.stream().min(Comparator.comparingDouble(p -> Math.hypot(p.x - x, p.z - z))).orElse(null);
    }

    private static void loadIfNeeded() {
        String key = worldKey();
        if (key.equals(loadedKey)) return;
        loadedKey = key; waypoints = new ArrayList<>();
        try {
            Files.createDirectories(ROOT);
            Path file = ROOT.resolve(fileName(key));
            if (Files.exists(file)) {
                Waypoint[] parsed = GSON.fromJson(Files.readString(file), Waypoint[].class);
                if (parsed != null) for (Waypoint p : parsed)
                    if (p != null && p.name != null && Double.isFinite(p.x) && Double.isFinite(p.y)
                            && Double.isFinite(p.z) && p.color >= 0 && p.color <= 0xFFFFFF) waypoints.add(p);
            }
        } catch (Exception e) { TerrainOverlay.LOGGER.error("Could not load world waypoints.", e); }
    }

    private static void save() throws IOException {
        Files.createDirectories(ROOT);
        Files.writeString(ROOT.resolve(fileName(loadedKey)), GSON.toJson(waypoints));
    }

    private static String worldKey() {
        MinecraftClient client = MinecraftClient.getInstance();
        String world;
        if (client.getCurrentServerEntry() != null) world = "server:" + client.getCurrentServerEntry().address;
        else if (client.getServer() != null) world = "singleplayer:" + client.getServer().getSaveProperties().getLevelName();
        else world = "unknown";
        String dimension = client.world == null ? "none" : client.world.getRegistryKey().getValue().toString();
        return world + "|" + dimension;
    }

    private static String fileName(String key) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8));
            StringBuilder out = new StringBuilder();
            for (int i = 0; i < 16; i++) out.append(String.format(Locale.ROOT, "%02x", digest[i]));
            return out + ".json";
        } catch (Exception e) { return Integer.toHexString(key.hashCode()) + ".json"; }
    }
}
