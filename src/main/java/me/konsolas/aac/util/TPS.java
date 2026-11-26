package me.konsolas.aac.util;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

public class TPS extends BukkitRunnable {
   private static TPS instance;
   private final int sampleCount = 4;
   private long lastTickTime = System.currentTimeMillis();
   private final Deque<Long> tickDurations = new ArrayDeque<>(Collections.nCopies(this.sampleCount, 50L));

   private TPS(Plugin plugin) {
      this.runTaskTimer(plugin, 1L, 1L);
   }

   public static double getTps() {
      try {
         double tps = 1000.0 / instance.getAverageTickMillis();
         return tps > 20.0 ? 20.0 : tps;
      } catch (Exception e) {
         return 20.0;
      }
   }

   public static void startMonitoring(Plugin plugin) {
      instance = new TPS(plugin);
   }

   @Override
   public void run() {
      long now = System.currentTimeMillis();
      long delta = now - this.lastTickTime;
      this.lastTickTime = now;
      this.tickDurations.removeFirst();
      this.tickDurations.addLast(delta);
   }

   public double getAverageTickMillis() {
      int total = 0;

      for (long duration : this.tickDurations) {
         total = (int) (total + duration);
      }

      return (double) total / this.sampleCount;
   }
}
