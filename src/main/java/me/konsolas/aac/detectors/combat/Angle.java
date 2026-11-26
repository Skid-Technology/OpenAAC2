package me.konsolas.aac.detectors.combat;

import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.detectors.DamageListener;
import me.konsolas.aac.detectors.Detector;
import me.konsolas.aac.util.general.NumberUtil;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.util.Vector;

public final class Angle extends Detector implements DamageListener {
   private double maxDiff = 0.2;
   private double maxPlayerDiff = 0.1;
   private boolean cancelFalseHit = true;
   private double minDist = 3.0;

   public Angle(AAC plugin) {
      super(plugin);
      this.maxDiff = this.plugin.getConfig().getDouble("angle.max_diff", this.maxDiff);
      this.maxPlayerDiff = this.plugin.getConfig().getDouble("angle.max_player_diff", this.maxPlayerDiff);
      this.cancelFalseHit = this.plugin.getConfig().getBoolean("angle.cancel_false_hit", this.cancelFalseHit);
      this.minDist = this.plugin.getConfig().getDouble("angle.min_dist", this.minDist);
   }

   public static double getLookDotProduct(Location attackerLoc, Location targetLoc) {
      attackerLoc.setY(1.0);
      targetLoc.setY(1.0);
      Vector toTarget = targetLoc.toVector().subtract(attackerLoc.toVector());
      Location horizontalLook = attackerLoc.clone();
      horizontalLook.setPitch(0.0F);
      Vector lookDirection = horizontalLook.getDirection();
      return toTarget.normalize().dot(lookDirection);
   }

   @Override
   public boolean shouldProcessDamage(EntityDamageByEntityEvent event) {
      return event.getCause() != DamageCause.THORNS && event.getDamager().getType() == EntityType.PLAYER;
   }

   @Override
   public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
      Player attacker = (Player)event.getDamager();
      Location attackerLoc = attacker.getLocation();
      Location targetLoc = event.getEntity().getLocation();
      attackerLoc.setY(1.0);
      targetLoc.setY(1.0);
      double horizontalDistance = attackerLoc.distance(targetLoc);
      if (!(horizontalDistance < this.minDist)) {
         double dotProduct = getLookDotProduct(attackerLoc, targetLoc);
         if (event.getEntity().getType() == EntityType.PLAYER) {
            this.plugin
               .logger
               .logPlayerDebug(
                  attacker,
                  "(Angle) EntityDamageByEntityEvent dot[n:" + (1.0 - this.maxPlayerDiff) + ",m" + (1.0 + this.maxPlayerDiff) + ",r:" + dotProduct + "]"
               );
            if (!NumberUtil.approximatelyEqual(dotProduct, 1.0, this.maxPlayerDiff * 4.0 / horizontalDistance)) {
               if (this.recordViolation(
                     attacker.getUniqueId(), 1, HackType.ANGLE, attacker.getName() + " failed Angle: tried to attack an entity out of his line of sight"
                  )
                  && this.cancelFalseHit) {
                  event.setCancelled(true);
               }
            } else {
               this.decreaseViolationLevel(attacker.getUniqueId(), 1);
            }
         } else {
            this.plugin
               .logger
               .logPlayerDebug(
                  attacker, "(Angle) EntityDamageByEntityEvent dot[n:" + (1.0 - this.maxDiff) + ",m" + (1.0 + this.maxDiff) + ",r:" + dotProduct + "]"
               );
            if (!NumberUtil.approximatelyEqual(dotProduct, 1.0, this.maxDiff)) {
               if (this.recordViolation(
                     attacker.getUniqueId(), 1, HackType.ANGLE, attacker.getName() + " failed Angle: tried to attack an entity out of his line of sight"
                  )
                  && this.cancelFalseHit) {
                  event.setCancelled(true);
               }
            } else {
               this.decreaseViolationLevel(attacker.getUniqueId(), 1);
            }
         }
      }
   }
}
