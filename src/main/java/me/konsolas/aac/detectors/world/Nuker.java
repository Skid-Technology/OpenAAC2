package me.konsolas.aac.detectors.world;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.detectors.Detector;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.util.Vector;

public final class Nuker extends Detector {
   private int maxBreaksPerSecond = 40;
   private int vlDivisor = 41;
   private final Map<UUID, Integer> blockBreakCounts = new HashMap<>();
   private final Map<UUID, Vector> lastBrokenPositions = new HashMap<>();

   public Nuker(AAC plugin) {
      super(plugin);
      this.maxBreaksPerSecond = this.plugin.getConfig().getInt("nuker.max_breaks_per_second", this.maxBreaksPerSecond);
      this.vlDivisor = this.plugin.getConfig().getInt("nuker.vl_divisor", this.vlDivisor);
      this.scheduledTaskIds.add(Bukkit.getServer().getScheduler().scheduleSyncRepeatingTask(this.plugin, new ResetNukerBlockCountTask(), 6L, 20L));
      this.scheduledTaskIds.add(Bukkit.getServer().getScheduler().scheduleSyncRepeatingTask(this.plugin, new NukerViolationDecayTask(), 6L, 50L));
   }

   @EventHandler
   public void onBlockBreak(BlockBreakEvent event) {
      if (!this.plugin.checkManager.isBypassed(event.getPlayer())) {
         UUID playerId = event.getPlayer().getUniqueId();
         Vector brokenPosition = event.getBlock().getLocation().toVector();
         if (!this.lastBrokenPositions.containsKey(playerId) || !this.lastBrokenPositions.get(playerId).equals(brokenPosition)) {
            if (!this.blockBreakCounts.containsKey(playerId)) {
               this.blockBreakCounts.put(playerId, 1);
            } else {
               int breakCount = this.blockBreakCounts.get(playerId) + 1;
               this.blockBreakCounts.put(playerId, breakCount);
               if (breakCount > this.maxBreaksPerSecond) {
                  if (breakCount % this.vlDivisor == 0
                     && this.recordViolation(
                        playerId,
                        1,
                        HackType.NUKER,
                        event.getPlayer().getName() + " failed Nuker: broke too many blocks (" + breakCount + " blocks/second)"
                     )) {
                     event.setCancelled(true);
                  }

                  return;
               }
            }

            this.lastBrokenPositions.put(playerId, brokenPosition);
         }
      }
   }

   private final class ResetNukerBlockCountTask implements Runnable {
      @Override
      public void run() {
         for (Player player : Bukkit.getServer().getOnlinePlayers()) {
            Nuker.this.blockBreakCounts.put(player.getUniqueId(), 0);
         }
      }
   }

   private final class NukerViolationDecayTask implements Runnable {
      @Override
      public void run() {
         for (Player player : Bukkit.getServer().getOnlinePlayers()) {
            Nuker.this.decreaseViolationLevel(player.getUniqueId(), 1);
         }
      }
   }
}
