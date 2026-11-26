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
import me.konsolas.aac.util.BlockCache;
import me.konsolas.aac.util.general.ElytraUtil;
import me.konsolas.aac.util.general.NumberUtil;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class NormalMovements extends Detector implements MoveListener {
   private static final double BASE_JUMP_HEIGHT = 0.42;
   private final Map<UUID, Integer> floatTicks = new HashMap<>();
   private final Map<UUID, Double> previousDeltaYByPlayer = new HashMap<>();
   private final Set<UUID> graceExemptPlayers = new HashSet<>();
   private boolean fJump = true;
   private boolean fStep = true;
   private boolean fFloat = true;
   private boolean fDy = true;
   private boolean teleport = true;

   public NormalMovements(AAC plugin) {
      super(plugin);
      this.fJump = this.plugin.getConfig().getBoolean("normalmovements.f_jump", this.fJump);
      this.fStep = this.plugin.getConfig().getBoolean("normalmovements.f_step", this.fStep);
      this.fFloat = this.plugin.getConfig().getBoolean("normalmovements.f_float", this.fFloat);
      this.fDy = this.plugin.getConfig().getBoolean("normalmovements.f_dy", this.fDy);
      this.teleport = this.plugin.getConfig().getBoolean("normalmovements.teleport", this.teleport);
      this.scheduledTaskIds
         .add(Bukkit.getServer().getScheduler().scheduleSyncRepeatingTask(this.plugin, new ViolationDecayTask(), 1L, 27L));
      this.scheduledTaskIds
         .add(Bukkit.getServer().getScheduler().scheduleSyncRepeatingTask(this.plugin, new ResetExemptionsTask(), 22L, 19L));
   }

   @EventHandler
   public void onPlayerToggleFlight(PlayerToggleFlightEvent event) {
      UUID playerId = event.getPlayer().getUniqueId();
      this.floatTicks.remove(playerId);
      this.previousDeltaYByPlayer.remove(playerId);
   }

   @Override
   public void onPlayerMove(PlayerMoveEvent event, boolean fromOnGround, boolean toOnGround) {
      Player player = event.getPlayer();
      UUID playerId = player.getUniqueId();
      int jumpBoostLevel = 0;

      for (PotionEffect effect : player.getActivePotionEffects()) {
         if (effect.getType().equals(PotionEffectType.JUMP)) {
            jumpBoostLevel = effect.getAmplifier() + 1;
         }
      }

      double deltaY = event.getTo().getY() - event.getFrom().getY();
      boolean nearSpecialBlock = isNearSpecialBlock(player);

      if (this.fStep && fromOnGround && toOnGround) {
         if (jumpBoostLevel <= 1) {
            if (deltaY > 0.5625) {
               if (!this.graceExemptPlayers.contains(playerId)) {
                  this.graceExemptPlayers.add(playerId);
               } else if (this.recordViolation(
                  playerId,
                  1,
                  HackType.NORMALMOVEMENTS,
                  player.getName() + " failed NormalMovements: moved unexpectedly f:step:0 (dY:" + deltaY + ")"
               )) {
                  this.applySetback(event, MovementViolationType.FLY);
               }
            }
         } else if (deltaY > jumpBoostLevel / 10.0 + BASE_JUMP_HEIGHT) {
            if (!this.graceExemptPlayers.contains(playerId)) {
               this.graceExemptPlayers.add(playerId);
            } else if (this.recordViolation(
               playerId,
               1,
               HackType.NORMALMOVEMENTS,
               player.getName() + " failed NormalMovements: moved unexpectedly f:step:0 (dY:" + deltaY + ")"
            )) {
               this.applySetback(event, MovementViolationType.FLY);
            }
         }
      }

      if (this.fFloat) {
         if (!fromOnGround && !toOnGround && NumberUtil.approximatelyEqual(0.0, deltaY, 0.1) && !nearSpecialBlock) {
            if (!this.floatTicks.containsKey(playerId)) {
               this.floatTicks.put(playerId, 0);
            }

            int currentFloatTicks = this.floatTicks.get(playerId);
            this.floatTicks.put(playerId, currentFloatTicks + 1);
            if (currentFloatTicks > 2) {
               if (!this.graceExemptPlayers.contains(playerId)) {
                  this.graceExemptPlayers.add(playerId);
               } else if (this.recordViolation(
                  playerId,
                  1,
                  HackType.NORMALMOVEMENTS,
                  player.getName() + " failed NormalMovements: moved unexpectedly f:float:" + currentFloatTicks + " (dY:" + deltaY + ")"
               )) {
                  if (currentFloatTicks < 4) {
                     this.applySetback(event, MovementViolationType.SPEED);
                  } else {
                     this.applySetback(event, MovementViolationType.GLIDE);
                  }
               }
            }
         } else {
            this.floatTicks.remove(playerId);
         }
      }

      if (this.fDy && this.previousDeltaYByPlayer.containsKey(playerId) && !nearSpecialBlock) {
         double previousDeltaY = this.previousDeltaYByPlayer.get(playerId);
         if (!fromOnGround && !toOnGround && deltaY == previousDeltaY) {
            if (!this.graceExemptPlayers.contains(playerId)) {
               this.graceExemptPlayers.add(playerId);
            } else if (this.recordViolation(
               playerId,
               1,
               HackType.NORMALMOVEMENTS,
               player.getName() + " failed NormalMovements: moved unexpectedly f:dy:= (dY:" + deltaY + ")"
            )) {
               this.applySetback(event, MovementViolationType.GLIDE);
            }
         }

         if (player.getVelocity().getY() > -0.4 && previousDeltaY > -0.2 && deltaY < -0.6) {
            if (!this.graceExemptPlayers.contains(playerId)) {
               this.graceExemptPlayers.add(playerId);
            } else if (this.recordViolation(
               playerId,
               1,
               HackType.NORMALMOVEMENTS,
               player.getName() + " failed NormalMovements: moved unexpectedly f:dy:- (dY:" + deltaY + ")"
            )) {
               this.applySetback(event, MovementViolationType.GLIDE);
            }
         }
      }

      this.previousDeltaYByPlayer.put(playerId, deltaY);
   }

   @Override
   public boolean shouldProcessMove(PlayerMoveEvent event) {
      Player player = event.getPlayer();
      if (!player.isFlying()
         && player.getGameMode() != GameMode.CREATIVE
         && player.getGameMode() != GameMode.SPECTATOR
         && player.getVehicle() == null) {
         for (Entity nearby : player.getNearbyEntities(2.0, 2.0, 2.0)) {
            if (nearby.getType() == EntityType.BOAT || nearby.getType() == EntityType.MINECART) {
               return false;
            }
         }

         return !ElytraUtil.isGliding(player)
            && !this.plugin.combatTracker.wasRecentlyDamaged(player)
            && !this.plugin.playerStateTracker.hasActiveVelocity(player)
            && player.getVelocity().getY() < 0.5
            && Math.abs(player.getVelocity().getX()) < 0.5
            && Math.abs(player.getVelocity().getZ()) < 0.5;
      } else {
         return false;
      }
   }

   private void applySetback(PlayerMoveEvent event, MovementViolationType violationType) {
      if (this.teleport) {
         Player player = event.getPlayer();
         switch (violationType) {
            case FLY:
               this.plugin.setbackManager.beginSetback(this, player);
               player.teleport(this.plugin.setbackManager.getSafeLocation(player), TeleportCause.UNKNOWN);
               break;
            case SPEED:
               Speed speedCheck = (Speed) this.plugin.checkManager.getCheck(HackType.SPEED);
               if (speedCheck != null) {
                  event.setTo(speedCheck.getSetbackLocation(player));
               } else {
                  event.setTo(event.getFrom());
               }
               break;
            case GLIDE:
               Glide.applyVerticalSetback(player, event, this, this.plugin);
               break;
         }
      }
   }

   public void clearCaches() {
      this.floatTicks.clear();
      this.previousDeltaYByPlayer.clear();
   }

   public static boolean isAdjacentToLiquid(Player player) {
      Block origin = player.getLocation().getBlock();

      for (BlockFace face : BlockFace.values()) {
         if (origin.getRelative(face).isLiquid()) {
            return true;
         }
      }

      return false;
   }

   public static boolean isStandingOnSlime(Player player) {
      return player.getLocation().subtract(0.0, 1.0, 0.0).getBlock().getType() == Material.SLIME_BLOCK;
   }

   public static boolean isNearSpecialBlock(Player player) {
      Set<Block> blocks = new HashSet<>();
      BlockCache cache = new BlockCache(player.getLocation());
      blocks.add(cache.getNegativeOffsetBlock(0.0, 0.1, 0.3));
      blocks.add(cache.getNegativeOffsetBlock(0.3, 0.1, 0.0));
      blocks.add(cache.getNegativeOffsetBlock(0.0, 0.1, -0.3));
      blocks.add(cache.getNegativeOffsetBlock(-0.3, 0.1, 0.0));
      blocks.add(cache.getNegativeOffsetBlock(-0.3, 0.1, -0.3));
      blocks.add(cache.getNegativeOffsetBlock(-0.3, 0.1, 0.3));
      blocks.add(cache.getNegativeOffsetBlock(0.3, 0.1, -0.3));
      blocks.add(cache.getNegativeOffsetBlock(0.3, 0.1, 0.3));
      blocks.add(cache.getNegativeOffsetBlock(0.0, 0.1, 0.0));

      for (Block block : blocks) {
         if (isSpecialBlock(block)) {
            return true;
         }

         Block above = block.getRelative(BlockFace.UP);
         if (above.getType() == Material.WEB || above.getRelative(BlockFace.UP).getType() == Material.WEB) {
            return true;
         }
      }

      return false;
   }

   private static boolean isSpecialBlock(Block block) {
      Material type = block.getType();
      return type == Material.PISTON_BASE
         || type == Material.PISTON_EXTENSION
         || type == Material.PISTON_MOVING_PIECE
         || type == Material.PISTON_STICKY_BASE
         || type == Material.WEB
         || type == Material.SNOW;
   }

   private enum MovementViolationType {
      SPEED,
      FLY,
      GLIDE
   }

   private class ViolationDecayTask implements Runnable {
      @Override
      public void run() {
         for (UUID playerId : NormalMovements.this.violationLevels.keySet()) {
            NormalMovements.this.decreaseViolationLevel(playerId, 1);
         }
      }
   }

   private class ResetExemptionsTask implements Runnable {
      @Override
      public void run() {
         NormalMovements.this.graceExemptPlayers.clear();
      }
   }
}
