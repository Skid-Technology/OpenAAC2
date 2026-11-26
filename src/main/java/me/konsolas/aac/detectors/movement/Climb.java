package me.konsolas.aac.detectors.movement;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.detectors.DamageListener;
import me.konsolas.aac.detectors.Detector;
import me.konsolas.aac.detectors.MoveListener;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerMoveEvent;

public final class Climb extends Detector implements MoveListener, DamageListener {
   private double maxAscentSpeed = 0.15;
   private double maxStartSpeed = 0.6;
   private boolean teleport = true;
   private final Map<UUID, Double> climbStartHeights = new HashMap<>();

   public Climb(AAC plugin) {
      super(plugin);
      this.maxAscentSpeed = this.plugin.getConfig().getDouble("climb.max_ascent_speed", this.maxAscentSpeed);
      this.maxStartSpeed = this.plugin.getConfig().getDouble("climb.max_start_speed", this.maxStartSpeed);
      this.teleport = this.plugin.getConfig().getBoolean("climb.teleport", this.teleport);
   }

   @Override
   public boolean shouldProcessMove(PlayerMoveEvent event) {
      if (!event.getPlayer().isFlying() && event.getPlayer().getVehicle() == null) {
         if (!this.isClimbing(event.getPlayer())) {
            this.climbStartHeights.remove(event.getPlayer().getUniqueId());
         }

         return true;
      } else {
         return false;
      }
   }

   @Override
   public boolean shouldProcessDamage(EntityDamageByEntityEvent event) {
      return true;
   }

   @Override
   public void onPlayerMove(PlayerMoveEvent event, boolean fromOnGround, boolean toOnGround) {
      if (fromOnGround && toOnGround) {
         double fromY = event.getFrom().getY();
         double deltaY = event.getTo().getY() - fromY;
         if (deltaY > 0.0) {
            Player player = event.getPlayer();
            UUID playerId = player.getUniqueId();
            if (deltaY > this.maxStartSpeed) {
               if (this.recordViolation(
                     playerId, 2, HackType.CLIMB, player.getName() + " failed Climb: initiated a ladder climb too quickly"
                  )
                  && this.teleport) {
                  event.setTo(event.getFrom());
               }
            } else if (!this.climbStartHeights.containsKey(playerId)
               || !(player.getLocation().getY() > this.climbStartHeights.get(playerId) + this.maxStartSpeed)) {
               this.decreaseViolationLevel(playerId, 1);
            } else if (deltaY > this.maxAscentSpeed
               && this.recordViolation(
                  playerId, 2, HackType.CLIMB, player.getName() + " failed Climb: climbed a ladder too quickly"
               )
               && this.teleport) {
               event.setTo(event.getFrom());
            }

            if (!this.climbStartHeights.containsKey(playerId)) {
               this.climbStartHeights.put(playerId, player.getLocation().getY());
            }
         }
      }
   }

   @Override
   public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
      this.climbStartHeights.remove(event.getEntity().getUniqueId());
   }

   public boolean isClimbing(Player player) {
      return this.isClimbableMaterial(player.getLocation().getBlock().getType());
   }

   public boolean isClimbableMaterial(Material material) {
      return material == Material.VINE || material == Material.LADDER;
   }
}
