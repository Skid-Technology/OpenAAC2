package me.konsolas.aac.detectors.combat;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.detectors.Detector;
import me.konsolas.aac.detectors.MoveListener;
import me.konsolas.aac.util.BlockCache;
import me.konsolas.aac.util.EntityTargetCategories;
import me.konsolas.aac.util.KnockbackDistanceTracker;
import me.konsolas.aac.util.Ping;
import me.konsolas.aac.util.general.ItemUseUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerMoveEvent;

public final class Knockback extends Detector implements MoveListener {
   private int tickDelay = 7;
   private boolean addPing = true;
   private int maxPing = 500;
   private double minKnockbackDist = 0.1;
   private final ConcurrentHashMap<UUID, KnockbackDistanceTracker> activeTrackers = new ConcurrentHashMap<>();

   public Knockback(AAC plugin) {
      super(plugin);
      this.tickDelay = this.plugin.getConfig().getInt("knockback.tick_delay", this.tickDelay);
      this.addPing = this.plugin.getConfig().getBoolean("knockback.add_ping", this.addPing);
      this.maxPing = this.plugin.getConfig().getInt("knockback.max_ping", this.maxPing);
      this.minKnockbackDist = this.plugin.getConfig().getDouble("knockback.min_knockback_dist", this.minKnockbackDist);
   }

   @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
   public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
      if (event.getEntity().getType() == EntityType.PLAYER
         && event.getEntity().getVehicle() == null
         && !this.plugin.checkManager.isBypassed((Player)event.getEntity())
         && event.getCause() != DamageCause.THORNS) {
         Player victim = (Player)event.getEntity();
         if (!ItemUseUtil.isUsingItem(victim)
            || victim.getInventory().getItemInMainHand().getType() != Material.SHIELD
               && victim.getInventory().getItemInOffHand().getType() != Material.SHIELD) {
            UUID victimId = victim.getUniqueId();
            if (this.activeTrackers.containsKey(victimId)) {
               this.activeTrackers.get(victimId).cancelTask();
               this.activeTrackers.remove(victimId);
            }

            if (EntityTargetCategories.isKnockbackSource(event.getDamager().getType())) {
               if (!(event.getDamager().getLocation().distance(event.getEntity().getLocation()) < 1.2)) {
                  if (event.getDamager().getType() == EntityType.ARROW) {
                     Arrow arrow = (Arrow)event.getDamager();
                     if (arrow.getShooter() instanceof LivingEntity) {
                        LivingEntity shooter = (LivingEntity)arrow.getShooter();
                        if (event.getEntity().getEntityId() == shooter.getEntityId()) {
                           return;
                        }
                     }
                  }

                  BlockCache blocks = new BlockCache(victim.getLocation());
                  if (!this.isObstructingMaterial(blocks.getOffsetMaterial(0.6, 0.0, 0.0))
                     && !this.isObstructingMaterial(blocks.getOffsetMaterial(-0.6, 0.0, 0.0))
                     && !this.isObstructingMaterial(blocks.getOffsetMaterial(0.0, 0.0, 0.6))
                     && !this.isObstructingMaterial(blocks.getOffsetMaterial(0.0, 0.0, -0.6))
                     && !this.isObstructingMaterial(blocks.getOffsetMaterial(0.6, 0.0, 0.6))
                     && !this.isObstructingMaterial(blocks.getOffsetMaterial(-0.6, 0.0, 0.6))
                     && !this.isObstructingMaterial(blocks.getOffsetMaterial(0.6, 0.0, -0.6))
                     && !this.isObstructingMaterial(blocks.getOffsetMaterial(-0.6, 0.0, -0.6))
                     && !this.isObstructingMaterial(blocks.getOffsetMaterial(0.6, 1.1, 0.0))
                     && !this.isObstructingMaterial(blocks.getOffsetMaterial(-0.6, 1.1, 0.0))
                     && !this.isObstructingMaterial(blocks.getOffsetMaterial(0.0, 1.1, 0.6))
                     && !this.isObstructingMaterial(blocks.getOffsetMaterial(0.0, 1.1, -0.6))
                     && !this.isObstructingMaterial(blocks.getOffsetMaterial(0.6, 1.1, 0.6))
                     && !this.isObstructingMaterial(blocks.getOffsetMaterial(-0.6, 1.1, 0.6))
                     && !this.isObstructingMaterial(blocks.getOffsetMaterial(0.6, 1.1, -0.6))
                     && !this.isObstructingMaterial(blocks.getOffsetMaterial(-0.6, 1.1, -0.6))
                     && !this.isObstructingMaterial(blocks.getOffsetMaterial(0.6, 2.1, 0.0))
                     && !this.isObstructingMaterial(blocks.getOffsetMaterial(-0.6, 2.1, 0.0))
                     && !this.isObstructingMaterial(blocks.getOffsetMaterial(0.0, 2.1, 0.6))
                     && !this.isObstructingMaterial(blocks.getOffsetMaterial(0.0, 2.1, -0.6))
                     && !this.isObstructingMaterial(blocks.getOffsetMaterial(0.6, 2.1, 0.6))
                     && !this.isObstructingMaterial(blocks.getOffsetMaterial(-0.6, 2.1, 0.6))
                     && !this.isObstructingMaterial(blocks.getOffsetMaterial(0.6, 2.1, -0.6))
                     && !this.isObstructingMaterial(blocks.getOffsetMaterial(-0.6, 2.1, -0.6))
                     && !this.isObstructingMaterial(blocks.getOffsetMaterial(0.0, 1.1, 0.0))
                     && !this.isObstructingMaterial(blocks.getOffsetMaterial(0.0, 2.1, 0.0))
                     && !this.isObstructingMaterial(blocks.getOriginBlock().getType())) {
                     int evaluationDelay = this.tickDelay;
                     int ping = Ping.getPing(victim);
                     if (this.addPing) {
                        evaluationDelay += ping < this.maxPing ? ping / 100 : this.maxPing / 100;
                     }

                     KnockbackDistanceTracker tracker;
                     try {
                        tracker = new KnockbackDistanceTracker(event.getDamager(), event.getEntity(), false);
                     } catch (IllegalStateException ex) {
                        return;
                     }

                     this.activeTrackers.put(victimId, tracker);
                     tracker.setTaskId(
                        Bukkit.getServer().getScheduler().scheduleSyncDelayedTask(this.plugin, new KnockbackEvaluationTask(victim), evaluationDelay)
                     );
                  }
               }
            }
         }
      }
   }

   @Override
   public boolean shouldProcessMove(PlayerMoveEvent event) {
      return true;
   }

   @Override
   public void onPlayerMove(PlayerMoveEvent event, boolean fromOnGround, boolean toOnGround) {
      KnockbackDistanceTracker tracker = this.activeTrackers.get(event.getPlayer().getUniqueId());
      if (tracker != null) {
         tracker.updateLocation(event.getPlayer().getLocation());
      }
   }

   private boolean isObstructingMaterial(Material material) {
      return material == Material.WEB
         || material == Material.WATER
         || material == Material.STATIONARY_WATER
         || material == Material.LAVA
         || material == Material.STATIONARY_LAVA
         || material.isSolid()
         || material == Material.SKULL
         || material == Material.FLOWER_POT;
   }

   private final class KnockbackEvaluationTask implements Runnable {
      private final Player player;

      private KnockbackEvaluationTask(Player player) {
         this.player = player;
      }

      @Override
      public void run() {
         KnockbackDistanceTracker tracker = Knockback.this.activeTrackers.remove(this.player.getUniqueId());
         double knockbackDistance = tracker.getMaxDistance() - tracker.getInitialDistance();
         if (knockbackDistance == 0.0) {
            Knockback.this.recordViolation(
               this.player.getUniqueId(),
               2,
               HackType.KNOCKBACK,
               this.player.getName() + " failed Knockback: didn't move away from his attacker when hit"
            );
         } else if (knockbackDistance < Knockback.this.minKnockbackDist) {
            Knockback.this.recordViolation(
               this.player.getUniqueId(),
               2,
               HackType.KNOCKBACK,
               this.player.getName()
                  + " failed Knockback: didn't move far enough when hit ("
                  + knockbackDistance
                  + " blocks"
                  + (tracker.isExempt() ? ", inWater)" : ")")
            );
         } else {
            Knockback.this.decreaseViolationLevel(this.player.getUniqueId(), 1);
         }
      }
   }
}
