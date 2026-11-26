package me.konsolas.aac.detectors.combat;

import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.detectors.Detector;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent.RegainReason;

public final class Regen extends Detector {
   private long minRegenDelay = 3600L;
   private long minSatiatedDelay = 3850L;
   private boolean cancelRegen = true;

   public Regen(AAC plugin) {
      super(plugin);
      this.cancelRegen = this.plugin.getConfig().getBoolean("regen.cancel_regen", this.cancelRegen);
      this.minRegenDelay = this.plugin.getConfig().getLong("regen.min_regen_delay", this.minRegenDelay);
      this.minSatiatedDelay = this.plugin.getConfig().getLong("regen.min_satiated_delay", this.minSatiatedDelay);
   }

   @EventHandler
   public void onEntityRegainHealth(EntityRegainHealthEvent event) {
      if (event.getEntity().getType() == EntityType.PLAYER && !this.plugin.checkManager.isBypassed((Player)event.getEntity())) {
         Player player = (Player)event.getEntity();
         long lastRegainTime = this.plugin.playerStateTracker.getLastHealthRegainTime(player);
         RegainReason lastRegainReason = this.plugin.playerStateTracker.getLastHealthRegainReason(player);
         long elapsedMs = System.currentTimeMillis() - lastRegainTime;
         if (lastRegainReason == RegainReason.SATIATED && event.getRegainReason() == RegainReason.SATIATED) {
            if (elapsedMs < this.minSatiatedDelay) {
               if (this.recordViolation(
                     player.getUniqueId(), 1, HackType.REGEN, player.getName() + " failed Regen: regenerated health too quickly (" + elapsedMs + "ms)"
                  )
                  && this.cancelRegen) {
                  event.setCancelled(true);
               }
            } else if (player.getFoodLevel() < 20) {
               if (elapsedMs < this.minRegenDelay
                  && this.recordViolation(
                     player.getUniqueId(), 1, HackType.REGEN, player.getName() + " failed Regen: regenerated health too quickly (" + elapsedMs + "ms)"
                  )
                  && this.cancelRegen) {
                  event.setCancelled(true);
               }
            } else {
               this.decreaseViolationLevel(player.getUniqueId(), 1);
            }
         }
      }
   }
}
