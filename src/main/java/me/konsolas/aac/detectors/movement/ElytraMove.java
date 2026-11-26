package me.konsolas.aac.detectors.movement;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.detectors.Detector;
import me.konsolas.aac.detectors.MoveListener;
import me.konsolas.aac.util.general.ElytraUtil;
import me.konsolas.aac.util.general.NumberUtil;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.util.Vector;

public class ElytraMove extends Detector implements MoveListener {
   private double tolerance = 0.05;
   private boolean teleport = true;
   private final Map<UUID, Vector> lastMovementVectors = new HashMap<>();
   private final Set<UUID> glideGracePlayers = new HashSet<>();

   public ElytraMove(AAC plugin) {
      super(plugin);
      this.tolerance = this.plugin.getConfig().getDouble("elytramove.tolerance", this.tolerance);
      this.teleport = this.plugin.getConfig().getBoolean("elytramove.teleport", this.teleport);
      this.scheduledTaskIds
         .add(this.plugin.getServer().getScheduler().scheduleSyncRepeatingTask(this.plugin, new ViolationDecayTask(), 50L, 79L));
   }

   @Override
   public void onPlayerMove(PlayerMoveEvent event, boolean fromOnGround, boolean toOnGround) {
      if (!fromOnGround && !toOnGround) {
         Player player = event.getPlayer();
         UUID playerId = player.getUniqueId();

         try {
            Vector actualDelta = new Vector(
               event.getTo().getX() - event.getFrom().getX(),
               event.getTo().getY() - event.getFrom().getY(),
               event.getTo().getZ() - event.getFrom().getZ()
            );
            Vector predictedDelta = this.lastMovementVectors.get(playerId);
            if (!this.lastMovementVectors.containsKey(playerId) && (Math.abs(actualDelta.getX()) > 0.4 || Math.abs(actualDelta.getZ()) > 0.4)) {
               if (this.recordViolation(
                     playerId,
                     1,
                     HackType.ELYTRAMOVE,
                     String.format(
                        player.getName() + " failed ElytraMove: Initiated flight too quickly",
                        actualDelta.getX(),
                        actualDelta.getY(),
                        actualDelta.getZ(),
                        predictedDelta.getX(),
                        predictedDelta.getY(),
                        predictedDelta.getZ()
                     )
                  )
                  && this.teleport
                  && player.getLocation().subtract(0.0, 1.0, 0.0).getBlock().isEmpty()) {
                  this.plugin.setbackManager.beginSetback(this, player);
                  player.teleport(player.getLocation().subtract(0.0, 1.0, 0.0));
                  event.setTo(event.getFrom());
               }

               return;
            }

            this.lastMovementVectors.put(playerId, actualDelta);
            if (predictedDelta == null) {
               return;
            }

            predictedDelta = predictedDelta.clone();
            Vector lookVector = this.getLookVector(player.getLocation().getPitch(), player.getLocation().getYaw());
            float pitchRadians = player.getLocation().getPitch() * (float) (Math.PI / 180.0);
            double lookHorizontal = Math.sqrt(lookVector.getX() * lookVector.getX() + lookVector.getZ() * lookVector.getZ());
            double motionHorizontal = Math.sqrt(predictedDelta.getX() * predictedDelta.getX() + predictedDelta.getZ() * predictedDelta.getZ());
            double lookLength = lookVector.length();
            float cosPitch = (float) Math.cos(pitchRadians);
            cosPitch = (float) ((double) cosPitch * cosPitch * Math.min(1.0, lookLength / 0.4));
            predictedDelta.setY(predictedDelta.getY() + -0.08 + cosPitch * 0.06);
            if (predictedDelta.getY() < 0.0 && lookHorizontal > 0.0) {
               double lift = predictedDelta.getY() * -0.1 * cosPitch;
               predictedDelta.setY(predictedDelta.getY() + lift);
               predictedDelta.setX(predictedDelta.getX() + lookVector.getX() * lift / lookHorizontal);
               predictedDelta.setZ(predictedDelta.getZ() + lookVector.getZ() * lift / lookHorizontal);
            }

            if (pitchRadians < 0.0) {
               double climb = motionHorizontal * -Math.sin(pitchRadians) * 0.04;
               predictedDelta.setY(predictedDelta.getY() + climb * 3.2);
               predictedDelta.setX(predictedDelta.getX() - lookVector.getX() * climb / lookHorizontal);
               predictedDelta.setZ(predictedDelta.getZ() - lookVector.getZ() * climb / lookHorizontal);
            }

            if (lookHorizontal > 0.0) {
               predictedDelta.setX(predictedDelta.getX() + (lookVector.getX() / lookHorizontal * motionHorizontal - predictedDelta.getX()) * 0.1);
               predictedDelta.setZ(predictedDelta.getZ() + (lookVector.getZ() / lookHorizontal * motionHorizontal - predictedDelta.getZ()) * 0.1);
            }

            predictedDelta.setX(predictedDelta.getX() * 0.99);
            predictedDelta.setY(predictedDelta.getY() * 0.98);
            predictedDelta.setZ(predictedDelta.getZ() * 0.99);
            if (!NumberUtil.approximatelyEqual(predictedDelta.getX(), actualDelta.getX(), this.tolerance)
               || !NumberUtil.approximatelyEqual(predictedDelta.getY(), actualDelta.getY(), this.tolerance / 1.5)
               || !NumberUtil.approximatelyEqual(predictedDelta.getZ(), actualDelta.getZ(), this.tolerance)) {
               if (actualDelta.getX() < predictedDelta.getX()
                  && Math.abs(actualDelta.getZ()) < Math.abs(predictedDelta.getZ())
                  && NumberUtil.approximatelyEqual(predictedDelta.getY(), actualDelta.getY(), this.tolerance / 1.5)) {
                  return;
               }

               if (!this.glideGracePlayers.contains(playerId) && Math.abs(actualDelta.getX()) < 0.5 && Math.abs(actualDelta.getZ()) < 0.5) {
                  if (this.recordViolation(
                        playerId,
                        1,
                        HackType.ELYTRAMOVE,
                        String.format(
                           player.getName() + " failed ElytraMove: moved incorrectly (%.4f, %.4f, %.4f), expected (%.4f, %.4f, %.4f)",
                           actualDelta.getX(),
                           actualDelta.getY(),
                           actualDelta.getZ(),
                           predictedDelta.getX(),
                           predictedDelta.getY(),
                           predictedDelta.getZ()
                        )
                     )
                     && this.teleport) {
                     if (player.getLocation().subtract(0.0, 1.0, 0.0).getBlock().isEmpty()) {
                        this.plugin.setbackManager.beginSetback(this, player);
                        player.teleport(player.getLocation().subtract(0.0, 1.0, 0.0));
                        this.lastMovementVectors.remove(playerId);
                     } else {
                        event.setTo(event.getFrom());
                     }
                  }
               } else {
                  this.glideGracePlayers.remove(playerId);
               }
            }
         } catch (NullPointerException ignored) {
         }
      }
   }

   private Vector getLookVector(float pitch, float yaw) {
      double cosYaw = Math.cos(-yaw * (float) (Math.PI / 180.0) - Math.PI);
      double sinYaw = Math.sin(-yaw * (float) (Math.PI / 180.0) - Math.PI);
      double negCosPitch = -Math.cos(-pitch * (float) (Math.PI / 180.0));
      double sinPitch = Math.sin(-pitch * (float) (Math.PI / 180.0));
      return new Vector(sinYaw * negCosPitch, sinPitch, cosYaw * negCosPitch);
   }

   @Override
   public boolean shouldProcessMove(PlayerMoveEvent event) {
      Player player = event.getPlayer();
      if (!ElytraUtil.isGliding(player)) {
         this.glideGracePlayers.add(player.getUniqueId());
         this.lastMovementVectors.remove(player.getUniqueId());
         return false;
      } else {
         return !player.isFlying() && player.getGameMode() != GameMode.SPECTATOR && !player.isDead();
      }
   }

   private class ViolationDecayTask implements Runnable {
      @Override
      public void run() {
         for (Player player : Bukkit.getServer().getOnlinePlayers()) {
            ElytraMove.this.decreaseViolationLevel(player.getUniqueId(), 1);
         }

         ElytraMove.this.glideGracePlayers.clear();
      }
   }
}
