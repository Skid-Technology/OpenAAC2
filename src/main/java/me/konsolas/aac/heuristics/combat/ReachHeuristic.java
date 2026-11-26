package me.konsolas.aac.heuristics.combat;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import me.konsolas.aac.AAC;
import me.konsolas.aac.heuristics.base.Heuristic;
import me.konsolas.aac.heuristics.util.SampleData;
import me.konsolas.aac.util.EntityTargetCategories;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class ReachHeuristic extends Heuristic {
   private final Map<UUID, ReachHistory> reachHistory = new HashMap<>();

   public ReachHeuristic(AAC plugin) {
      super(plugin);

      for (Player player : Bukkit.getServer().getOnlinePlayers()) {
         this.reachHistory.put(player.getUniqueId(), new ReachHistory());
      }
   }

   @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
   public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
      if (event.getCause() != DamageCause.ENTITY_ATTACK) {
         return;
      }

      try {
         if (!EntityTargetCategories.isReachTarget(event.getEntity().getType())) {
            return;
         }

         if (event.getDamager().getType() == EntityType.PLAYER && !this.plugin.checkManager.isBypassed((Player) event.getDamager())) {
            ReachHistory history = this.reachHistory.get(event.getDamager().getUniqueId());
            if (System.currentTimeMillis() - history.lastAttackTime > 1200L) {
               history.lastAttackTime = System.currentTimeMillis();
               return;
            }

            Player attacker = (Player) event.getDamager();

            try {
               if (history.lastTarget != null && history.lastTarget.equals(event.getEntity())) {
                  double targetMoved = history.lastTargetLocation.distance(event.getEntity().getLocation());
                  if (targetMoved <= 0.1 || attacker.getLocation().distanceSquared(event.getEntity().getLocation()) <= 1.2) {
                     return;
                  }
               }
            } catch (Exception ex) {
               return;
            }

            history.distances.add(attacker.getLocation().distance(event.getEntity().getLocation()));
            if (history.distances.getSamples().size() > 12) {
               double averageDistance = history.distances.getAverage();
               this.setRawScore(attacker, (int) ((averageDistance - 2.9) * 1000.0));
            }

            history.lastAttackTime = System.currentTimeMillis();
            history.lastTargetLocation = event.getEntity().getLocation();
            history.lastTarget = event.getEntity();
         }
      } catch (NullPointerException ex) {
         this.plugin.logger.log("(ReachHeuristic) caught an NPE");
      }
   }

   @Override
   protected void updateScore(Player player) {
   }

   @Override
   public int getProbability(Player player) {
      double probability = Math.pow(this.getRawScore(player), 0.9) / 440.0;
      return (int) Math.round(probability * 100.0 > 99.0 ? 99.0 : probability * 100.0);
   }

   @EventHandler(priority = EventPriority.MONITOR)
   @Override
   public void onPlayerJoin(PlayerJoinEvent event) {
      super.onPlayerJoin(event);
      this.reachHistory.put(event.getPlayer().getUniqueId(), new ReachHistory());
   }

   @EventHandler(priority = EventPriority.MONITOR)
   @Override
   public void onPlayerQuit(PlayerQuitEvent event) {
      super.onPlayerQuit(event);
      this.reachHistory.remove(event.getPlayer().getUniqueId());
   }

   @EventHandler(priority = EventPriority.MONITOR)
   @Override
   public void onPlayerKick(PlayerKickEvent event) {
      super.onPlayerKick(event);
      this.reachHistory.remove(event.getPlayer().getUniqueId());
   }

   private static final class ReachHistory {
      private final SampleData<Double> distances = new SampleData<>(16);
      private long lastAttackTime = System.currentTimeMillis();
      private Location lastTargetLocation = null;
      private Entity lastTarget = null;
   }
}
