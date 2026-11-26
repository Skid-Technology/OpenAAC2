package me.konsolas.aac.detectors;

import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.events.PacketListener;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.api.PlayerViolationEvent;
import me.konsolas.aac.internal.Destroyable;
import me.konsolas.aac.util.Ping;
import me.konsolas.aac.util.TPS;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public abstract class Detector implements Listener, Destroyable {
   protected long currentTick = 0L;
   protected final AAC plugin;
   public Map<UUID, Integer> violationLevels = new HashMap<>();
   public Map<UUID, Integer> recentViolationCounts = new HashMap<>();
   public Map<UUID, Integer> totalViolationCounts = new HashMap<>();
   protected List<Integer> scheduledTaskIds = new ArrayList<>();
   protected List<PacketListener> packetListeners = new ArrayList<>();

   public Detector(AAC plugin) {
      this.initializeOnlinePlayers();
      this.plugin = plugin;
   }

   public int getViolationLevel(Player player) {
      return this.violationLevels.get(player.getUniqueId()) != null ? this.violationLevels.get(player.getUniqueId()) : 0;
   }

   public int getRecentViolationCount(Player player) {
      if (player == null) {
         return 0;
      } else {
         return this.recentViolationCounts.get(player.getUniqueId()) != null ? this.recentViolationCounts.get(player.getUniqueId()) : 0;
      }
   }

   public int getTotalViolationCount(Player player) {
      return this.totalViolationCounts.get(player.getUniqueId()) != null ? this.totalViolationCounts.get(player.getUniqueId()) : 0;
   }

   public final void initializeOnlinePlayers() {
      for (Player player : Bukkit.getServer().getOnlinePlayers()) {
         this.violationLevels.put(player.getUniqueId(), 0);
         this.recentViolationCounts.put(player.getUniqueId(), 0);
      }
   }

   @Override
   public void destroy() {
      for (int taskId : this.scheduledTaskIds) {
         Bukkit.getServer().getScheduler().cancelTask(taskId);
      }

      for (PacketListener listener : this.packetListeners) {
         ProtocolLibrary.getProtocolManager().removePacketListener(listener);
      }
   }

   protected boolean recordViolation(UUID playerId, int amount, HackType hackType, String message) {
      Player player = Bukkit.getPlayer(playerId);
      PlayerViolationEvent violationEvent = new PlayerViolationEvent(player, hackType, this.getRecentViolationCount(Bukkit.getPlayer(playerId)), message);
      Bukkit.getServer().getPluginManager().callEvent(violationEvent);
      if (!violationEvent.isCancelled()) {
         if (!this.recentViolationCounts.containsKey(playerId)) {
            this.recentViolationCounts.put(playerId, 1);
         }

         if (!this.totalViolationCounts.containsKey(playerId)) {
            this.totalViolationCounts.put(playerId, 1);
         }

         if (!this.violationLevels.containsKey(playerId)) {
            this.violationLevels.put(playerId, 1);
         }

         this.violationLevels.put(playerId, this.violationLevels.get(playerId) + amount);
         this.recentViolationCounts.put(playerId, this.recentViolationCounts.get(playerId) + 1);
         Bukkit.getServer().getScheduler().scheduleSyncDelayedTask(this.plugin, new ExpireRecentViolationTask(playerId), 1200L);
         this.totalViolationCounts.put(playerId, this.totalViolationCounts.get(playerId) + 1);
         this.plugin
            .logger
            .log(
               message
                  + " [ping:"
                  + Ping.getPing(player)
                  + " tps:"
                  + Math.round(TPS.getTps() * 100.0) / 100.0
                  + "] VL:"
                  + this.violationLevels.get(playerId)
            );
         return true;
      } else {
         return false;
      }
   }

   protected void decreaseViolationLevel(UUID playerId, int amount) {
      if (this.violationLevels.containsKey(playerId)) {
         int updatedLevel = this.violationLevels.get(playerId) - amount;
         this.violationLevels.put(playerId, updatedLevel < 0 ? 0 : updatedLevel);
      } else {
         this.violationLevels.put(playerId, 0);
      }
   }

   public void setViolationLevel(Player player, int level) {
      this.violationLevels.put(player.getUniqueId(), level);
   }

   public void onPlayerJoin(PlayerJoinEvent event) {
      this.violationLevels.put(event.getPlayer().getUniqueId(), 0);
      this.recentViolationCounts.put(event.getPlayer().getUniqueId(), 0);
   }

   public void onPlayerQuit(PlayerQuitEvent event) {
      this.violationLevels.remove(event.getPlayer().getUniqueId());
      this.recentViolationCounts.put(event.getPlayer().getUniqueId(), 0);
   }

   public void onPlayerKick(PlayerKickEvent event) {
      this.violationLevels.remove(event.getPlayer().getUniqueId());
      this.recentViolationCounts.put(event.getPlayer().getUniqueId(), 0);
   }

   public void updateTick(long tick) {
      this.currentTick = tick;
   }

   private final class ExpireRecentViolationTask implements Runnable {
      private final UUID playerId;

      private ExpireRecentViolationTask(UUID playerId) {
         this.playerId = playerId;
      }

      @Override
      public void run() {
         int updatedCount = Detector.this.recentViolationCounts.get(this.playerId) - 1;
         Detector.this.recentViolationCounts.put(this.playerId, updatedCount < 0 ? 0 : updatedCount);
      }
   }
}
