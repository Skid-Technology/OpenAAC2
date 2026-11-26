package me.konsolas.aac.detectors.combat;

import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.detectors.DamageListener;
import me.konsolas.aac.detectors.Detector;
import me.konsolas.aac.util.ground.GroundUtil;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.potion.PotionEffectType;

public final class Criticals extends Detector implements DamageListener {
   private boolean cancelFalseHit = false;

   public Criticals(AAC plugin) {
      super(plugin);
      this.cancelFalseHit = this.plugin.getConfig().getBoolean("criticals.cancel_false_hit", this.cancelFalseHit);
   }

   @Override
   public boolean shouldProcessDamage(EntityDamageByEntityEvent event) {
      return event.getDamager().getType() == EntityType.PLAYER && !((Player)event.getDamager()).isFlying();
   }

   @Override
   public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
      Player attacker = (Player)event.getDamager();
      if (this.isCriticalHit(attacker)) {
         this.plugin
            .logger
            .logPlayerDebug(
               attacker,
               "(Criticals) EntityDamageByEntityEvent critical location[r:"
                  + attacker.getLocation()
                  + "] velocity[r:"
                  + attacker.getVelocity()
                  + "] blockOn[r:"
                  + attacker.getLocation().subtract(0.0, 1.0, 0.0).getBlock().getType()
                  + "]"
            );
         if ((
               attacker.getLocation().getY() % 1.0 == 0.0
                     && GroundUtil.isSolidFullBlock(attacker.getLocation().subtract(0.0, 1.0, 0.0).getBlock())
                  || attacker.getLocation().getY() % 0.5 == 0.0
                     && GroundUtil.isSlabOrLowBlock(attacker.getLocation().getBlock().getType())
                     && !this.plugin.checkManager.isBypassed(attacker)
            )
            && this.recordViolation(
               attacker.getUniqueId(), 2, HackType.CRITICALS, attacker.getName() + " failed Criticals: tried to perform a critical hit whilst on the ground"
            )
            && this.cancelFalseHit) {
            event.setCancelled(true);
         }
      } else {
         this.plugin
            .logger
            .logPlayerDebug(
               attacker,
               "(Criticals) EntityDamageByEntityEvent !critical location[r:"
                  + attacker.getLocation()
                  + "] velocity[r:"
                  + attacker.getVelocity()
                  + "] blockOn[r:"
                  + attacker.getLocation().subtract(0.0, 1.0, 0.0).getBlock().getType()
                  + "]"
            );
         if (attacker.getLocation().getY() % 1.0 == 0.0 && GroundUtil.isSolidFullBlock(attacker.getLocation().subtract(0.0, 1.0, 0.0).getBlock())) {
            this.decreaseViolationLevel(attacker.getUniqueId(), 1);
         }
      }
   }

   private boolean isCriticalHit(Player player) {
      return player.getFallDistance() > 0.0F
         && !player.isOnGround()
         && !player.isInsideVehicle()
         && !player.hasPotionEffect(PotionEffectType.BLINDNESS)
         && !GroundUtil.isClimbable(player)
         && !GroundUtil.isInLiquid(player);
   }
}
