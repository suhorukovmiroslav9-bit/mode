package com.elementalx.disaster;

import com.elementalx.config.DisasterConfig;
import com.elementalx.disaster.disasters.*;
import com.elementalx.network.ModPackets;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

import java.util.*;

public class DisasterManager {

    public static final DisasterManager INSTANCE = new DisasterManager();

    private final List<DisasterEvent> activeDisasters = new ArrayList<>();
    private final Map<DisasterType, BaseDisaster> handlers = new HashMap<>();
    private final Set<String> immunePlayers = new HashSet<>();

    private long timerTicks = 0;
    private long timerDuration = 0; // 0 = disabled

    // Statistics
    private final Map<DisasterType, Integer> stats = new EnumMap<>(DisasterType.class);

    private DisasterManager() {
        // Register all disaster handlers
        handlers.put(DisasterType.EARTHQUAKE,      new EarthquakeDisaster());
        handlers.put(DisasterType.FOREST_FIRE,     new ForestFireDisaster());
        handlers.put(DisasterType.TORNADO,         new TornadoDisaster());
        handlers.put(DisasterType.FLOOD,           new FloodDisaster());
        handlers.put(DisasterType.METEOR_SHOWER,   new MeteorShowerDisaster());
        handlers.put(DisasterType.VOLCANO,         new VolcanoDisaster());
        handlers.put(DisasterType.SANDSTORM,       new SandstormDisaster());
        handlers.put(DisasterType.MAGNETIC_STORM,  new MagneticStormDisaster());
        handlers.put(DisasterType.DROUGHT,         new DroughtDisaster());
        handlers.put(DisasterType.BLIZZARD,        new BlizzardDisaster());

        for (DisasterType type : DisasterType.values()) {
            stats.put(type, 0);
        }
    }

    public void onServerTick(MinecraftServer server) {
        // Auto-timer logic
        if (timerDuration > 0) {
            timerTicks++;
            if (timerTicks >= timerDuration) {
                timerTicks = 0;
                startRandomDisaster(server);
            }
        }

        // Tick all active disasters
        List<DisasterEvent> toRemove = new ArrayList<>();
        for (DisasterEvent event : activeDisasters) {
            BaseDisaster handler = handlers.get(event.getType());
            if (handler != null) {
                handler.tick(event);
            }
            event.tick();
            if (event.isFinished()) {
                if (handler != null) handler.end(event);
                toRemove.add(event);
                broadcastDisasterEnd(server, event);
            }
        }
        activeDisasters.removeAll(toRemove);
    }

    public void startDisaster(MinecraftServer server, DisasterType type,
                              BlockPos center, int intensity, int radius) {
        ServerWorld world = server.getOverworld();
        BaseDisaster handler = handlers.get(type);
        if (handler == null) return;

        int duration = handler.getDurationTicks(intensity);
        DisasterEvent event = new DisasterEvent(type, world, center, intensity, radius, duration);
        activeDisasters.add(event);
        handler.start(event);

        stats.merge(type, 1, Integer::sum);

        // Broadcast start to all players
        String msg = "§c⚠ §e" + type.getDisplayName() + " §cначалось! §7(Интенсивность: " + intensityName(intensity) + ")";
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            player.sendMessage(Text.literal(msg));
        }

        // Send packet to clients for visual effects
        ModPackets.sendDisasterStartToAll(server, type, center, intensity);
    }

    public void startRandomDisaster(MinecraftServer server) {
        DisasterType[] types = DisasterType.values();
        DisasterType chosen = types[new Random().nextInt(types.length)];
        BlockPos pos = findRandomPlayerPos(server);
        startDisaster(server, chosen, pos, 1, 80);
    }

    public void stopAllDisasters(MinecraftServer server) {
        for (DisasterEvent event : activeDisasters) {
            BaseDisaster handler = handlers.get(event.getType());
            if (handler != null) handler.end(event);
        }
        activeDisasters.clear();
        ModPackets.sendDisasterStopToAll(server);
    }

    private void broadcastDisasterEnd(MinecraftServer server, DisasterEvent event) {
        String msg = "§a✓ §e" + event.getType().getDisplayName() + " §aзакончилось.";
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            player.sendMessage(Text.literal(msg));
        }
        ModPackets.sendDisasterStopToAll(server);
    }

    private BlockPos findRandomPlayerPos(MinecraftServer server) {
        List<ServerPlayerEntity> players = server.getPlayerManager().getPlayerList();
        if (players.isEmpty()) return BlockPos.ORIGIN;
        ServerPlayerEntity player = players.get(new Random().nextInt(players.size()));
        return player.getBlockPos();
    }

    public void setTimer(long ticks) { this.timerDuration = ticks; this.timerTicks = 0; }
    public long getTimerDuration()   { return timerDuration; }

    public void giveImmunity(String playerName)  { immunePlayers.add(playerName); }
    public void takeImmunity(String playerName)  { immunePlayers.remove(playerName); }
    public boolean hasImmunity(ServerPlayerEntity p) { return immunePlayers.contains(p.getName().getString()); }

    public Map<DisasterType, Integer> getStats() { return Collections.unmodifiableMap(stats); }
    public List<DisasterEvent> getActiveDisasters() { return Collections.unmodifiableList(activeDisasters); }

    private String intensityName(int i) {
        return switch (i) { case 0 -> "Легко"; case 2 -> "Адски"; default -> "Средне"; };
    }
}
