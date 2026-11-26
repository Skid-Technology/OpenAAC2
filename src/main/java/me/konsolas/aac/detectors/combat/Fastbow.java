package me.konsolas.aac.detectors.combat;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.detectors.Detector;
import org.bukkit.Bukkit;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class Fastbow extends Detector {
   private int shotsFiredThreshold = 2;
   private double minForce = 0.5;
   private final Map<UUID, Integer> shotCounts = new HashMap<>();
   private final Set<UUID> cooldownPlayers = new HashSet<>();

   public Fastbow(AAC plugin) {
      super(plugin);
      this.minForce = this.plugin.getConfig().getDouble("fastbow.min_force", this.minForce);
      this.shotsFiredThreshold = this.plugin.getConfig().getInt("fastbow.shots_fired_threshold", this.shotsFiredThreshold);
      this.scheduledTaskIds.add(Bukkit.getServer().getScheduler().scheduleSyncRepeatingTask(this.plugin, new FastBowSampleTask(), 30L, 20L));
   }

   @EventHandler
   public void onEntityShootBow(EntityShootBowEvent event) {
      if (event.getEntity().getType() == EntityType.PLAYER) {
         Player shooter = (Player)event.getEntity();
         if (this.plugin.checkManager.isBypassed(shooter)) {
            return;
         }

         UUID playerId = shooter.getUniqueId();
         if (this.cooldownPlayers.contains(playerId)) {
            this.plugin
               .logger
               .logPlayerDebug(
                  shooter,
                  "(FastBow) EntityShootBowEvent !allowed force[n:"
                     + this.minForce
                     + ",r:"
                     + event.getForce()
                     + "] + totalShots[t:"
                     + this.shotsFiredThreshold
                     + ",r:"
                     + this.shotCounts.get(playerId)
               );
            event.setCancelled(true);
            return;
         }

         if (event.getForce() > this.minForce) {
            if (!this.shotCounts.containsKey(playerId)) {
               this.shotCounts.put(playerId, 1);
            } else {
               this.shotCounts.put(playerId, this.shotCounts.get(playerId) + 1);
            }

            if (this.shotCounts.get(playerId) > this.shotsFiredThreshold) {
               event.setCancelled(true);
               this.plugin
                  .logger
                  .logPlayerDebug(
                     shooter,
                     "(FastBow) EntityShootBowEvent !allowed force[n:"
                        + this.minForce
                        + ",r:"
                        + event.getForce()
                        + "] + totalShots[t:"
                        + this.shotsFiredThreshold
                        + ",r:"
                        + this.shotCounts.get(playerId)
                  );
            } else {
               this.plugin
                  .logger
                  .logPlayerDebug(
                     shooter,
                     "(FastBow) EntityShootBowEvent allowed force[n:"
                        + this.minForce
                        + ",r:"
                        + event.getForce()
                        + "] + totalShots[t:"
                        + this.shotsFiredThreshold
                        + ",r:"
                        + this.shotCounts.get(playerId)
                  );
            }
         }
      }
   }

   @EventHandler(priority = EventPriority.MONITOR)
   @Override
   public void onPlayerJoin(PlayerJoinEvent event) {
      super.onPlayerJoin(event);
      this.shotCounts.put(event.getPlayer().getUniqueId(), 0);
   }

   @EventHandler(priority = EventPriority.MONITOR)
   @Override
   public void onPlayerQuit(PlayerQuitEvent event) {
      super.onPlayerQuit(event);
      this.shotCounts.remove(event.getPlayer().getUniqueId());
   }

   private final class FastBowSampleTask implements Runnable {
      @Override
      public void run() {
         for (UUID playerId : Fastbow.this.shotCounts.keySet()) {
            int shots = Fastbow.this.shotCounts.get(playerId);
            if (shots > Fastbow.this.shotsFiredThreshold && !Fastbow.this.cooldownPlayers.contains(playerId)) {
               if (Fastbow.this.recordViolation(
                  playerId,
                  4,
                  HackType.FASTBOW,
                  Bukkit.getOfflinePlayer(playerId).getName() + " failed Fastbow: tried to fire " + shots + " arrows in 1 second."
               )) {
                  Fastbow.this.cooldownPlayers.add(playerId);
                  Bukkit.getPlayer(playerId).sendMessage(AAC.messagePrefix + Fastbow.this.plugin.messages.getMessage("too_many_shots"));
                  Bukkit.getServer()
                     .getScheduler()
                     .scheduleSyncDelayedTask(Fastbow.this.plugin, new ExpireFastBowCooldownTask(playerId), 100L);
               }
            } else if (!Fastbow.this.cooldownPlayers.contains(playerId)) {
               Fastbow.this.decreaseViolationLevel(playerId, 1);
            }

            Fastbow.this.shotCounts.put(playerId, 0);
         }
      }
   }

   private final class ExpireFastBowCooldownTask implements Runnable {
      private final UUID playerId;

      private ExpireFastBowCooldownTask(UUID playerId) {
         this.playerId = playerId;
      }

      @Override
      public void run() {
         Fastbow.this.cooldownPlayers.remove(this.playerId);
         Player player = Bukkit.getPlayer(this.playerId);
         if (player != null) {
            player.sendMessage(AAC.messagePrefix + Fastbow.this.plugin.messages.getMessage("allow_bow"));
         }
      }
   }
}
