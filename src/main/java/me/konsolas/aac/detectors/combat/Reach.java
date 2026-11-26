package me.konsolas.aac.detectors.combat;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.detectors.DamageListener;
import me.konsolas.aac.detectors.Detector;
import me.konsolas.aac.detectors.MoveListener;
import me.konsolas.aac.util.EntityTargetCategories;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerMoveEvent;

public final class Reach extends Detector implements DamageListener, MoveListener {
   private double maxReach = 4.0;
   private double maxBukkitReach = 9.0;
   private double moveMultiplier = 3.0;
   public Map<UUID, PlayerMoveEvent> lastMoves = new HashMap<>();

   public Reach(AAC plugin) {
      super(plugin);
      this.maxReach = this.plugin.getConfig().getDouble("reach.max_reach", this.maxReach);
      this.maxBukkitReach = this.plugin.getConfig().getDouble("reach.max_bukkit_reach", this.maxBukkitReach);
      this.moveMultiplier = this.plugin.getConfig().getDouble("reach.move_multiplier", this.moveMultiplier);
   }

   @Override
   public boolean shouldProcessDamage(EntityDamageByEntityEvent event) {
      return event.getDamager().getType() == EntityType.PLAYER
         && !event.getCause().equals(DamageCause.THORNS)
         && EntityTargetCategories.isReachTarget(event.getEntity().getType());
   }

   @Override
   public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
      Location attackerEye = event.getDamager().getLocation().add(0.0, 1.5, 0.0);
      Location targetFeet = event.getEntity().getLocation();
      Location targetEye = event.getEntity().getLocation().add(0.0, 1.5, 0.0);
      double reachDistance = Math.min(attackerEye.distance(targetFeet), attackerEye.distance(targetEye));
      this.plugin
         .logger
         .logPlayerDebug((Player)event.getDamager(), "(Reach) EntityDamageByEntityEvent dist[m:" + this.maxReach + ",r:" + reachDistance + "]");
      if (!(reachDistance > this.maxReach) || !(reachDistance < this.maxBukkitReach)) {
         this.decreaseViolationLevel(event.getDamager().getUniqueId(), 1);
      } else if (event.getEntity() instanceof Player) {
         PlayerMoveEvent lastTargetMove = this.lastMoves.get(event.getEntity().getUniqueId());
         double moveAllowance = lastTargetMove != null ? lastTargetMove.getFrom().distance(lastTargetMove.getTo()) * this.moveMultiplier : 0.0;
         if (reachDistance > this.maxReach + moveAllowance
            && this.recordViolation(
               event.getDamager().getUniqueId(),
               1,
               HackType.REACH,
               event.getDamager().getName() + " failed Reach: Tried to hit a player " + reachDistance + " blocks away"
            )) {
            event.setCancelled(true);
         }
      } else if (reachDistance > this.maxReach + 1.2
         && this.recordViolation(
            event.getDamager().getUniqueId(),
            1,
            HackType.REACH,
            event.getDamager().getName() + " failed Reach: Tried to hit an entity " + reachDistance + " blocks away"
         )) {
         event.setCancelled(true);
      }
   }

   @Override
   public void onPlayerMove(PlayerMoveEvent event, boolean fromOnGround, boolean toOnGround) {
      this.lastMoves.put(event.getPlayer().getUniqueId(), new PlayerMoveEvent(event.getPlayer(), event.getFrom(), event.getTo()));
   }

   @Override
   public boolean shouldProcessMove(PlayerMoveEvent event) {
      return true;
   }
}
