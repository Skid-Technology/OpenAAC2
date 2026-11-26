package me.konsolas.aac.detectors.movement;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.UUID;
import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.detectors.Detector;
import me.konsolas.aac.detectors.MoveListener;
import me.konsolas.aac.util.BlockCache;
import me.konsolas.aac.util.general.ElytraUtil;
import me.konsolas.aac.util.ground.GroundUtil;
import me.konsolas.aac.util.movement.VerticalMotionModel;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

public final class Glide extends Detector implements MoveListener {
   private double tolerance = 0.1;
   private boolean teleport = true;
   private double specialTolerance = 0.8;
   private int minVl = 5;
   private final Set<UUID> graceExemptPlayers = new HashSet<>();
   private final Map<UUID, Long> lastMoveTicks = new HashMap<>();
   private final Map<UUID, Double> previousDeltaYByPlayer = new HashMap<>();
   private final Map<UUID, Double> slimeImpactSpeedByPlayer = new HashMap<>();
   private final Map<UUID, Integer> slimeBounceTicksByPlayer = new HashMap<>();
   private final Set<UUID> deferredGroundPlayers = new HashSet<>();
   private final Set<UUID> levitatingPlayers = new HashSet<>();

   public Glide(AAC plugin) {
      super(plugin);
      this.tolerance = this.plugin.getConfig().getDouble("glide.tolerance", this.tolerance);
      this.teleport = this.plugin.getConfig().getBoolean("glide.teleport", this.teleport);
      this.specialTolerance = this.plugin.getConfig().getDouble("glide.special_tolerance", this.specialTolerance);
      this.minVl = this.plugin.getConfig().getInt("glide.min_vl", this.minVl);
      this.scheduledTaskIds
         .add(Bukkit.getServer().getScheduler().scheduleSyncRepeatingTask(this.plugin, new ResetExemptionsTask(), 32L, 23L));
   }

   @Override
   public boolean shouldProcessMove(PlayerMoveEvent event) {
      Player player = event.getPlayer();
      this.recordMoveTick(player);
      return player.getGameMode() != GameMode.SPECTATOR
         && !player.getAllowFlight()
         && !player.isDead()
         && player.getLocation().getY() > -70.0
         && !ElytraUtil.isGliding(player);
   }

   private void recordMoveTick(Player player) {
      if (!player.isOnline()) {
         this.lastMoveTicks.remove(player.getUniqueId());
      } else {
         this.lastMoveTicks.put(player.getUniqueId(), this.currentTick);
      }
   }

   @Override
   public void updateTick(long tick) {
      super.updateTick(tick);
      if (tick % 29L == 0L) {
         this.graceExemptPlayers.clear();
      }

      if (tick % 7L == 0L) {
         Iterator<Entry<UUID, Long>> iterator = this.lastMoveTicks.entrySet().iterator();

         while (iterator.hasNext()) {
            Entry<UUID, Long> entry = iterator.next();
            if (tick - entry.getValue() > 5L) {
               Player player = Bukkit.getPlayer(entry.getKey());
               if (player == null || !player.isOnline()) {
                  iterator.remove();
               } else if (!this.plugin.checkManager.isBypassed(player)) {
                  if (!GroundUtil.isOnGround(player.getLocation())) {
                     PlayerMoveEvent syntheticEvent = new PlayerMoveEvent(player, player.getLocation(), player.getLocation());
                     if (this.shouldProcessMove(syntheticEvent)) {
                        this.onPlayerMove(syntheticEvent, false, false);
                     }
                  }
               } else {
                  iterator.remove();
               }
            }
         }
      }
   }

   @Override
   public void onPlayerMove(PlayerMoveEvent event, boolean fromOnGround, boolean toOnGround) {
      Player player = event.getPlayer();
      UUID playerId = player.getUniqueId();
      double deltaY = event.getTo().getY() - event.getFrom().getY();
      double moveTolerance = this.tolerance;
      boolean hasActiveVelocity = this.plugin.playerStateTracker.hasActiveVelocity(player);
      double velocityY = this.plugin.playerStateTracker.getActiveVelocity(player) != null
         ? this.plugin.playerStateTracker.getActiveVelocity(player).getY()
         : 0.0;
      long velocityAgeTicks = (System.currentTimeMillis() - this.plugin.playerStateTracker.getLastVelocityTime(player)) / 50L;
      int jumpBoostLevel = 0;

      for (PotionEffect effect : player.getActivePotionEffects()) {
         if (effect.getType().equals(PotionEffectType.JUMP)) {
            jumpBoostLevel = effect.getAmplifier() + 1;
         }
      }

      boolean wasDeferredGround = this.deferredGroundPlayers.contains(playerId);
      this.deferredGroundPlayers.remove(playerId);
      if (deltaY == 0.0 && fromOnGround) {
         this.deferredGroundPlayers.add(playerId);
      }

      if (!fromOnGround && wasDeferredGround) {
         fromOnGround = true;
      }

      if (!this.previousDeltaYByPlayer.containsKey(playerId)) {
         this.previousDeltaYByPlayer.put(playerId, deltaY);
      } else {
         if (!toOnGround
            && VerticalMotionModel.predictNextDeltaY(this.previousDeltaYByPlayer.get(playerId)) < deltaY - moveTolerance / 2.0
            && deltaY < 0.0
            && GroundUtil.isNearGroundWide(event.getTo())) {
            toOnGround = true;
            this.deferredGroundPlayers.add(playerId);
         }

         int levitationLevel = 0;
         boolean wasLevitating = this.levitatingPlayers.contains(playerId);
         if (player.hasPotionEffect(PotionEffectType.LEVITATION)) {
            this.levitatingPlayers.add(playerId);

            for (PotionEffect effect : player.getActivePotionEffects()) {
               if (effect.getType().equals(PotionEffectType.LEVITATION)) {
                  levitationLevel = effect.getAmplifier() + 1;
               }
            }
         } else {
            this.levitatingPlayers.remove(playerId);
         }

         boolean lowCeiling = Speed.hasLowCeiling(player);
         boolean validMotion = VerticalMotionModel.isValidVerticalMotion(
            deltaY,
            fromOnGround,
            toOnGround,
            hasActiveVelocity,
            velocityY,
            velocityAgeTicks,
            this.previousDeltaYByPlayer.get(playerId),
            moveTolerance,
            jumpBoostLevel,
            levitationLevel
         );
         if (isEligibleForVerticalCheck(event, fromOnGround, toOnGround)
            && !lowCeiling
            && !isNearPistonOrWeb(player)
            && (levitationLevel == 0 || !wasLevitating)) {
            boolean fromSlime = event.getFrom().getBlock().getType() == Material.SLIME_BLOCK
               || event.getFrom().clone().subtract(0.0, 0.1, 0.0).getBlock().getType() == Material.SLIME_BLOCK;
            boolean toSlime = event.getTo().getBlock().getType() == Material.SLIME_BLOCK
               || event.getTo().clone().subtract(0.0, 0.1, 0.0).getBlock().getType() == Material.SLIME_BLOCK;
            if (fromSlime || toSlime) {
               validMotion = VerticalMotionModel.isWithinUpperBound(deltaY, 1.0, moveTolerance);
               if (!this.slimeImpactSpeedByPlayer.containsKey(playerId)) {
                  this.slimeImpactSpeedByPlayer.put(playerId, 1.0);
               }
            }

            if (this.slimeImpactSpeedByPlayer.containsKey(playerId)) {
               if (this.slimeBounceTicksByPlayer.containsKey(playerId) && this.slimeBounceTicksByPlayer.get(playerId) <= 2) {
                  double expectedBounce = VerticalMotionModel.predictSlimeBounceDeltaY(this.slimeImpactSpeedByPlayer.get(playerId));
                  validMotion = VerticalMotionModel.isWithinUpperBound(deltaY, expectedBounce, moveTolerance);
                  if (this.slimeBounceTicksByPlayer.get(playerId) == 10) {
                     this.slimeImpactSpeedByPlayer.remove(playerId);
                     this.slimeBounceTicksByPlayer.remove(playerId);
                  }
               } else {
                  this.slimeBounceTicksByPlayer.put(playerId, 0);
                  double expectedBounce = VerticalMotionModel.predictSlimeBounceDeltaY(this.slimeImpactSpeedByPlayer.get(playerId));
                  validMotion = VerticalMotionModel.isWithinUpperBound(deltaY, expectedBounce, moveTolerance);
               }

               if (this.slimeBounceTicksByPlayer.containsKey(playerId)) {
                  this.slimeBounceTicksByPlayer.put(playerId, this.slimeBounceTicksByPlayer.get(playerId) + 1);
               }
            }

            if (!fromSlime && toSlime && !fromOnGround && toOnGround) {
               double predictedNext = VerticalMotionModel.predictNextDeltaY(this.previousDeltaYByPlayer.get(playerId));
               this.slimeImpactSpeedByPlayer.put(playerId, predictedNext < 0.9 ? 0.9 : predictedNext);
            }

            if (this.previousDeltaYByPlayer.get(playerId) > 0.0 && deltaY < 0.0) {
               validMotion = true;
            }

            if (fromOnGround && toOnGround && deltaY > 0.0) {
               validMotion = true;
            }
         } else {
            validMotion = true;
         }

         if (toOnGround && Math.abs(deltaY) < 0.8) {
            validMotion = true;
         }

         if (!validMotion && !this.graceExemptPlayers.contains(playerId) && (deltaY < 0.0 && deltaY > 2.0 || hasActiveVelocity)) {
            this.graceExemptPlayers.add(playerId);
            validMotion = true;
         }

         if (this.previousDeltaYByPlayer.get(playerId) >= 0.0 && deltaY < 0.0 && deltaY > -0.6) {
            validMotion = true;
         }

         if (levitationLevel == 0 && wasLevitating && Math.abs(deltaY) < 1.0) {
            validMotion = true;
         }

         if (!validMotion) {
            if (this.recordViolation(
                  playerId,
                  3,
                  HackType.GLIDE,
                  player.getName() + " failed Glide: didn't fall correctly (change in y:" + deltaY + ")"
               )
               && this.teleport
               && (this.getViolationLevel(player) > this.minVl || Math.abs(deltaY) > 1.5)) {
               applyVerticalSetback(player, event, this, this.plugin);
               this.previousDeltaYByPlayer.put(playerId, player.getVelocity().getY());
            }
         } else {
            this.decreaseViolationLevel(playerId, 1);
         }

         if (validMotion) {
            this.previousDeltaYByPlayer.put(playerId, deltaY);
         }
      }
   }

   public static boolean isEligibleForVerticalCheck(PlayerMoveEvent event, boolean fromOnGround, boolean toOnGround) {
      Player player = event.getPlayer();
      return player.getVehicle() == null
         && !Speed.isNearPartialHeightBlock(player)
         && !Jesus.isOverLiquid(player)
         && !isAboveLiquid(player);
   }

   public static boolean isAboveLiquid(Player player) {
      BlockCache cache = new BlockCache(player.getLocation());
      return cache.getNegativeOffsetBlock(0.0, 0.5, 0.45).isLiquid()
         || cache.getNegativeOffsetBlock(0.45, 0.6, 0.0).isLiquid()
         || cache.getNegativeOffsetBlock(0.0, 0.6, -0.45).isLiquid()
         || cache.getNegativeOffsetBlock(-0.45, 0.6, 0.0).isLiquid()
         || cache.getNegativeOffsetBlock(-0.45, 0.6, -0.45).isLiquid()
         || cache.getNegativeOffsetBlock(-0.45, 0.6, 0.45).isLiquid()
         || cache.getNegativeOffsetBlock(0.45, 0.6, -0.45).isLiquid()
         || cache.getNegativeOffsetBlock(0.45, 0.6, 0.45).isLiquid();
   }

   public static boolean isNearPistonOrWeb(Player player) {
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
         if (isPistonOrWeb(block)) {
            return true;
         }

         Block above = block.getRelative(BlockFace.UP);
         if (above.getType() == Material.WEB || above.getRelative(BlockFace.UP).getType() == Material.WEB) {
            return true;
         }
      }

      return false;
   }

   private static boolean isPistonOrWeb(Block block) {
      Material type = block.getType();
      return type == Material.PISTON_BASE
         || type == Material.PISTON_EXTENSION
         || type == Material.PISTON_MOVING_PIECE
         || type == Material.PISTON_STICKY_BASE
         || type == Material.WEB;
   }

   @EventHandler
   public void onPlayerToggleFlight(PlayerToggleFlightEvent event) {
      this.previousDeltaYByPlayer.remove(event.getPlayer().getUniqueId());
   }

   public static void applyVerticalSetback(Player player, PlayerMoveEvent event, Detector detector, AAC plugin) {
      applyVerticalSetback(player, event, plugin, detector, player.getVelocity().getY());
   }

   private static void applyVerticalSetback(Player player, PlayerMoveEvent event, AAC plugin, Detector detector, double velocityY) {
      if (velocityY > -0.05) {
         velocityY = -0.05;
      }

      Location safeLocation = plugin.setbackManager.getSafeLocation(player);
      if (safeLocation != null) {
         double dx = Math.abs(event.getTo().getX() - safeLocation.getX());
         double dz = Math.abs(event.getTo().getZ() - safeLocation.getZ());
         double horizontalDistance = Math.sqrt(Math.pow(dx, 2.0) + Math.pow(dz, 2.0));
         if (horizontalDistance < 3.0 && event.getFrom().getY() > safeLocation.getY()) {
            plugin.setbackManager.beginSetback(detector, player);
            player.teleport(safeLocation, TeleportCause.UNKNOWN);
         }
      }

      Location firstTarget = event.getFrom();

      for (double step = 0.0; step > velocityY && Phase.isLocationPassable(player.getLocation().add(0.0, step, 0.0)); step -= 0.3) {
         firstTarget = player.getLocation().add(0.0, step, 0.0);
      }

      Location secondTarget = event.getFrom();

      for (double fineStep = 0.0; fineStep > velocityY && Phase.isLocationPassable(firstTarget.clone().add(0.0, fineStep, 0.0)); fineStep -= 0.1) {
         secondTarget = firstTarget.clone().add(0.0, fineStep, 0.0);
      }

      float previousFallDistance = player.getFallDistance();
      plugin.setbackManager.beginSetback(detector, player);
      player.teleport(firstTarget, TeleportCause.UNKNOWN);
      plugin.setbackManager.beginSetback(detector, player);
      player.setVelocity(new Vector(0.0, velocityY > 0.0 ? 0.0 : velocityY, 0.0));
      plugin.getServer()
         .getScheduler()
         .scheduleSyncDelayedTask(plugin, new VerticalSetbackTask(player, secondTarget, previousFallDistance, event, plugin, detector, velocityY));
      plugin.getServer().getScheduler().scheduleSyncDelayedTask(plugin, new ReleaseSetbackTask(plugin, player), 2L);
   }

   private class ResetExemptionsTask implements Runnable {
      @Override
      public void run() {
         Glide.this.graceExemptPlayers.clear();
      }
   }

   private static final class VerticalSetbackTask implements Runnable {
      private final Player player;
      private final Location targetLocation;
      private final float previousFallDistance;
      private final PlayerMoveEvent moveEvent;
      private final AAC plugin;
      private final Detector detector;
      private final double velocityY;

      VerticalSetbackTask(
         Player player,
         Location targetLocation,
         float previousFallDistance,
         PlayerMoveEvent moveEvent,
         AAC plugin,
         Detector detector,
         double velocityY
      ) {
         this.player = player;
         this.targetLocation = targetLocation;
         this.previousFallDistance = previousFallDistance;
         this.moveEvent = moveEvent;
         this.plugin = plugin;
         this.detector = detector;
         this.velocityY = velocityY;
      }

      @Override
      public void run() {
         this.player.teleport(this.targetLocation, TeleportCause.UNKNOWN);
         this.player.setFallDistance(this.previousFallDistance + (float) (this.moveEvent.getFrom().getY() - this.targetLocation.getY()));
         this.plugin.setbackManager.beginSetback(this.detector, this.player);
         this.player.setVelocity(new Vector(0.0, this.velocityY > 0.0 ? 0.0 : this.velocityY, 0.0));
      }
   }

   private static final class ReleaseSetbackTask implements Runnable {
      private final AAC plugin;
      private final Player player;

      ReleaseSetbackTask(AAC plugin, Player player) {
         this.plugin = plugin;
         this.player = player;
      }

      @Override
      public void run() {
         this.plugin.setbackManager.endSetback(this.player);
      }
   }
}
