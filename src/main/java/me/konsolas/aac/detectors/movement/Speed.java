package me.konsolas.aac.detectors.movement;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.PacketType.Play.Client;
import com.comphenix.protocol.PacketType.Play.Server;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketEvent;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;
import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.detectors.Detector;
import me.konsolas.aac.detectors.MoveListener;
import me.konsolas.aac.internal.packetwrapper.WrapperPlayServerEntityVelocity;
import me.konsolas.aac.util.BlockCache;
import me.konsolas.aac.util.TPS;
import me.konsolas.aac.util.general.ElytraUtil;
import me.konsolas.aac.util.general.ItemUseUtil;
import me.konsolas.aac.util.general.NumberUtil;
import me.konsolas.aac.util.ground.GroundUtil;
import net.jodah.expiringmap.ExpirationPolicy;
import net.jodah.expiringmap.ExpiringMap;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.event.vehicle.VehicleEnterEvent;
import org.bukkit.event.vehicle.VehicleExitEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

public final class Speed extends Detector implements MoveListener {
   private final BlockingQueue<SpeedMovementSample> movementQueue = new ArrayBlockingQueue<>(1200);
   private final AsyncProcessor primaryAnalysisThread = new AsyncProcessor();
   private AsyncProcessor recoveryAnalysisThread = null;
   private final Map<UUID, Integer> diveTicks = new HashMap<>();
   private final Set<UUID> completedDivePlayers = new HashSet<>();
   private final Set<UUID> movementExemptions = new HashSet<>();
   private final ConcurrentMap<UUID, Integer> moveCounts = new ConcurrentHashMap<>();
   private final ConcurrentMap<UUID, Integer> customMoveCounts = new ConcurrentHashMap<>();
   private final Map<UUID, Integer> sneakToggleCounts = new HashMap<>();
   private final Map<UUID, Integer> itemUseCounts = new HashMap<>();
   private final Map<UUID, Integer> airbornePhaseCounts = new HashMap<>();
   private final Map<UUID, Double> lastVerticalDisplacements = new HashMap<>();
   private final Map<UUID, Integer> landingGraceTicks = new HashMap<>();
   private final ExpiringMap<UUID, Double> setbackViolationLevels;
   private final ExpiringMap<UUID, Location> setbackLocations;
   private final ConcurrentMap<UUID, Double> horizontalVelocity = new ConcurrentHashMap<>();
   private final ConcurrentMap<UUID, Long> lastVelocityTimes = new ConcurrentHashMap<>();
   private final Set<UUID> recentSpeedViolators = new HashSet<>();
   private double sprintingSpeed = 0.7;
   private double sneakingSpeed = 0.3;
   private double surfaceSpeed = 0.2;
   private double underwaterSpeed = 0.15;
   private double cobwebSpeed = 0.1;
   private double itemUseSpeed = 0.25;
   private double soulSandSpeed = 0.35;
   private double iceSpeed = 0.7;
   private double jumpMultiplier = 1.5;
   private boolean useMoveCounting = true;
   private int maxMovesPerSecond = 22;
   private double speedPotionMultiplier = 0.2;
   private double slownessPotionMultiplier = 0.05;
   private int maxSneakToggles = 15;
   private int maxItemUseToggles = 15;
   private int divePeriodTicks = 20;
   private double diveSpeed = 0.5;
   private int setbackViolationThreshold = 6;
   private int clearViolationDelaySeconds = 20;
   private double setbackViolationMultiplier = 3.0;
   private boolean customMoveCountingEnabled = true;
   private double customMaxMovesPerSecond = 20.5;
   private int customMoveCountingWindowTicks = 100;
   private boolean customImmediateSetback = false;
   private boolean includeMovementFlags = true;
   private double velocityMultiplier = 2.0;

   public Speed(AAC plugin) {
      super(plugin);
      this.sprintingSpeed = this.plugin.getConfig().getDouble("speed.sprinting_speed", this.sprintingSpeed);
      this.sneakingSpeed = this.plugin.getConfig().getDouble("speed.sneaking_speed", this.sneakingSpeed);
      this.surfaceSpeed = this.plugin.getConfig().getDouble("speed.surface_speed", this.surfaceSpeed);
      this.underwaterSpeed = this.plugin.getConfig().getDouble("speed.underwater_speed", this.underwaterSpeed);
      this.cobwebSpeed = this.plugin.getConfig().getDouble("speed.cobweb_speed", this.cobwebSpeed);
      this.soulSandSpeed = this.plugin.getConfig().getDouble("speed.soul_sand_speed", this.soulSandSpeed);
      this.itemUseSpeed = this.plugin.getConfig().getDouble("speed.item_speed", this.itemUseSpeed);
      this.iceSpeed = this.plugin.getConfig().getDouble("speed.ice_speed", this.iceSpeed);
      this.divePeriodTicks = this.plugin.getConfig().getInt("speed.dive_period", this.divePeriodTicks);
      this.jumpMultiplier = this.plugin.getConfig().getDouble("speed.jump_multiplier", this.jumpMultiplier);
      this.useMoveCounting = this.plugin.getConfig().getBoolean("speed.use_move_counting", this.useMoveCounting);
      this.maxMovesPerSecond = this.plugin.getConfig().getInt("speed.max_moves", this.maxMovesPerSecond);
      this.speedPotionMultiplier = this.plugin.getConfig().getDouble("speed.speed_multiplier", this.speedPotionMultiplier);
      this.slownessPotionMultiplier = this.plugin.getConfig().getDouble("speed.slow_multiplier", this.slownessPotionMultiplier);
      this.maxSneakToggles = this.plugin.getConfig().getInt("speed.max_sneak_toggles", this.maxSneakToggles);
      this.maxItemUseToggles = this.plugin.getConfig().getInt("speed.max_use_toggles", this.maxItemUseToggles);
      this.diveSpeed = this.plugin.getConfig().getDouble("speed.dive_speed", this.diveSpeed);
      this.setbackViolationThreshold = this.plugin.getConfig().getInt("speed.vls_to_band", this.setbackViolationThreshold);
      this.clearViolationDelaySeconds = this.plugin.getConfig().getInt("speed.clear_vl_delay", this.clearViolationDelaySeconds);
      this.setbackViolationMultiplier = this.plugin.getConfig().getDouble("speed.band_multiplier", this.setbackViolationMultiplier);
      this.customMoveCountingEnabled = this.plugin.getConfig().getBoolean("speed.custom.enabled", this.customMoveCountingEnabled);
      this.customMaxMovesPerSecond = this.plugin.getConfig().getDouble("speed.custom.max_moves", this.customMaxMovesPerSecond);
      this.customMoveCountingWindowTicks = this.plugin.getConfig().getInt("speed.custom.time", this.customMoveCountingWindowTicks);
      this.customImmediateSetback = this.plugin.getConfig().getBoolean("speed.custom.bypass_band", this.customImmediateSetback);
      this.includeMovementFlags = this.plugin.getConfig().getBoolean("speed.use_flags", this.includeMovementFlags);
      this.velocityMultiplier = this.plugin.getConfig().getDouble("speed.vel_multiplier", this.velocityMultiplier);
      this.scheduledTaskIds
         .add(Bukkit.getServer().getScheduler().scheduleSyncRepeatingTask(this.plugin, new ViolationDecayTask(), 20L, 23L));
      if (this.useMoveCounting) {
         this.scheduledTaskIds
            .add(Bukkit.getServer().getScheduler().scheduleSyncRepeatingTask(this.plugin, new ResetMoveCountTask(), 10L, 50L));
      }

      if (this.customMoveCountingEnabled) {
         this.scheduledTaskIds
            .add(
               Bukkit.getServer()
                  .getScheduler()
                  .scheduleSyncRepeatingTask(this.plugin, new ResetTimerCountTask(), 10L, this.customMoveCountingWindowTicks)
            );
      }

      this.scheduledTaskIds
         .add(Bukkit.getServer().getScheduler().scheduleSyncRepeatingTask(this.plugin, new ResetInteractionCountsTask(), 6L, 20L));
      this.setbackViolationLevels = ExpiringMap.builder()
         .expirationPolicy(ExpirationPolicy.ACCESSED)
         .expiration(this.clearViolationDelaySeconds, TimeUnit.SECONDS)
         .build();
      this.setbackLocations = ExpiringMap.builder()
         .expirationPolicy(ExpirationPolicy.ACCESSED)
         .expiration(2L, TimeUnit.SECONDS)
         .build();
      PacketListener packetListener = new PacketListener(this.plugin, Client.BLOCK_PLACE, Server.ENTITY_VELOCITY);
      this.packetListeners.add(packetListener);
      ProtocolLibrary.getProtocolManager().addPacketListener(packetListener);
      this.primaryAnalysisThread.start();
   }

   @Override
   public void updateTick(long tick) {
      if (tick % 79L == 0L) {
         this.recentSpeedViolators.clear();
      }
   }

   public static boolean hasLowCeiling(Player player) {
      return player.getLocation().add(0.0, 2.1, 0.5).getBlock().getType().isSolid()
         || player.getLocation().add(0.5, 2.1, 0.0).getBlock().getType().isSolid()
         || player.getLocation().add(0.0, 2.1, -0.5).getBlock().getType().isSolid()
         || player.getLocation().add(-0.5, 2.1, 0.0).getBlock().getType().isSolid()
         || player.getLocation().add(-0.5, 2.1, -0.5).getBlock().getType().isSolid()
         || player.getLocation().add(-0.5, 2.1, 0.5).getBlock().getType().isSolid()
         || player.getLocation().add(0.5, 2.1, -0.5).getBlock().getType().isSolid()
         || player.getLocation().add(0.5, 2.1, 0.5).getBlock().getType().isSolid();
   }

   public static boolean isNearPartialHeightBlock(Player player) {
      Block origin = player.getLocation().getBlock();

      for (BlockFace face : BlockFace.values()) {
         Material type = origin.getRelative(face).getType();
         if (GroundUtil.isStepOrStairs(type) || type == Material.TRAP_DOOR || type == Material.IRON_TRAPDOOR) {
            return true;
         }
      }

      return false;
   }

   @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
   public void onJoin(PlayerJoinEvent event) {
      Player player = event.getPlayer();
      UUID playerId = player.getUniqueId();
      this.violationLevels.put(playerId, 0);
      this.setbackLocations.put(playerId, player.getLocation());
   }

   @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
   public void onPlayerTeleport(PlayerTeleportEvent event) {
      UUID playerId = event.getPlayer().getUniqueId();
      this.movementExemptions.add(playerId);
      Bukkit.getServer().getScheduler().scheduleSyncDelayedTask(this.plugin, new ExpireMovementExemptionTask(playerId), 10L);
   }

   @EventHandler(ignoreCancelled = true)
   public void onPlayerRespawn(PlayerRespawnEvent event) {
      UUID playerId = event.getPlayer().getUniqueId();
      this.movementExemptions.add(playerId);
      Bukkit.getServer().getScheduler().scheduleSyncDelayedTask(this.plugin, new ExpireMovementExemptionTask(playerId), 20L);
   }

   @EventHandler
   public void onPlayerToggleSneak(PlayerToggleSneakEvent event) {
      Player player = event.getPlayer();
      if (!this.plugin.checkManager.isBypassed(player)) {
         UUID playerId = player.getUniqueId();
         if (!this.sneakToggleCounts.containsKey(playerId)) {
            this.sneakToggleCounts.put(playerId, 1);
         } else {
            this.sneakToggleCounts.put(playerId, this.sneakToggleCounts.get(playerId) + 1);
            if (this.sneakToggleCounts.get(playerId) > this.maxSneakToggles) {
               if (this.hasFlySetbackCooldown(player)) {
                  return;
               }

               if (this.recordViolation(
                  playerId,
                  1,
                  HackType.SPEED,
                  player.getName()
                     + " failed Speed: tried to toggle sneak too quickly ("
                     + this.sneakToggleCounts.get(playerId)
                     + " toggles/second)"
               )) {
                  this.ensureSetbackLocation(player);
                  if (this.setbackViolationLevels.containsKey(playerId)) {
                     if (this.setbackViolationLevels.get(playerId) > this.setbackViolationThreshold) {
                        player.teleport(this.setbackLocations.get(playerId), TeleportCause.SPECTATE);
                     }

                     this.setbackViolationLevels.put(playerId, this.setbackViolationLevels.get(playerId) + 1.0);
                  } else {
                     this.setbackViolationLevels.put(playerId, 1.3);
                  }
               }

               return;
            }
         }

         this.plugin
            .logger
            .logPlayerDebug(
               player,
               "(Speed) PlayerToggleSneakEvent sneaks[m:" + this.maxSneakToggles + ",r:" + this.sneakToggleCounts.get(playerId) + "]"
            );
      }
   }

   @EventHandler
   public void onPlayerToggleFlight(PlayerToggleFlightEvent event) {
      if (!event.isFlying()) {
         UUID playerId = event.getPlayer().getUniqueId();
         this.movementExemptions.add(playerId);
         Bukkit.getServer().getScheduler().scheduleSyncDelayedTask(this.plugin, new ExpireMovementExemptionTask(playerId), 50L);
      }
   }

   @Override
   public boolean shouldProcessMove(PlayerMoveEvent event) {
      Player player = event.getPlayer();
      UUID playerId = player.getUniqueId();
      if (this.movementExemptions.contains(playerId)) {
         return false;
      }

      if (!player.isDead()
         && !player.isFlying()
         && !player.getGameMode().equals(GameMode.SPECTATOR)
         && player.getVehicle() == null) {
         return !this.hasFlySetbackCooldown(player);
      }

      this.diveTicks.put(playerId, 20);
      return false;
   }

   @Override
   public void onPlayerMove(PlayerMoveEvent event, boolean fromOnGround, boolean toOnGround) {
      Player player = event.getPlayer();
      UUID playerId = player.getUniqueId();
      if (this.customMoveCountingEnabled) {
         this.customMoveCounts.putIfAbsent(playerId, 0);
         this.customMoveCounts.put(playerId, this.customMoveCounts.get(playerId) + 1);
         if (this.customMoveCounts.get(playerId)
            > this.customMaxMovesPerSecond * (20.0 / TPS.getTps()) * (this.customMoveCountingWindowTicks / 20.0)) {
            if (this.includeMovementFlags) {
               this.plugin
                  .logger
                  .logPlayerDebug(
                     player,
                     "(Speed) use_move_counting customMoveEvents[m:"
                        + this.maxMovesPerSecond * (20.0 / TPS.getTps())
                        + ",r:"
                        + this.customMoveCounts.get(playerId)
                        + "]"
                  );
            }

            if (this.hasFlySetbackCooldown(player)) {
               return;
            }

            if (this.recordViolation(
               playerId,
               1,
               HackType.SPEED,
               player.getName()
                  + " failed Speed: tried to speed up time ("
                  + this.customMoveCounts.get(playerId) / (this.customMoveCountingWindowTicks / 20.0)
                  + " moves/second)"
            )) {
               if (this.hasFlySetbackCooldown(player)) {
                  return;
               }

               this.ensureSetbackLocation(player);
               if (this.customImmediateSetback) {
                  event.setTo(this.setbackLocations.get(playerId));
               } else if (this.setbackViolationLevels.containsKey(playerId)) {
                  if (this.setbackViolationLevels.get(playerId) > this.setbackViolationThreshold) {
                     event.setTo(event.getFrom());
                  }

                  this.setbackViolationLevels.put(playerId, this.setbackViolationLevels.get(playerId) + 1.0);
               } else {
                  this.setbackViolationLevels.put(playerId, 1.0);
               }
            }

            return;
         }
      }

      if (this.useMoveCounting) {
         this.moveCounts.putIfAbsent(playerId, 0);
         this.moveCounts.put(playerId, this.moveCounts.get(playerId) + 1);
         if (this.moveCounts.get(playerId) > this.maxMovesPerSecond * (20.0 / TPS.getTps()) * 2.5) {
            if (this.includeMovementFlags) {
               this.plugin
                  .logger
                  .logPlayerDebug(
                     player,
                     "(Speed) use_move_counting moveEvents[m:"
                        + this.maxMovesPerSecond * (20.0 / TPS.getTps())
                        + ",r:"
                        + this.moveCounts.get(playerId)
                        + "]"
                  );
            }

            if (this.hasFlySetbackCooldown(player)) {
               return;
            }

            if (this.recordViolation(
               playerId,
               1,
               HackType.SPEED,
               player.getName() + " failed Speed: tried to speed up time (" + this.moveCounts.get(playerId) / 2.5 + " moves/second)"
            )) {
               if (this.hasFlySetbackCooldown(player)) {
                  return;
               }

               this.ensureSetbackLocation(player);
               if (this.setbackViolationLevels.containsKey(playerId)) {
                  if (this.setbackViolationLevels.get(playerId) > this.setbackViolationThreshold) {
                     event.setTo(this.setbackLocations.get(playerId));
                  }

                  this.setbackViolationLevels.put(playerId, this.setbackViolationLevels.get(playerId) + 1.0);
               } else {
                  this.setbackViolationLevels.put(playerId, 1.0);
               }
            }

            return;
         }
      }

      int speedAmplifier = -1;
      int slownessAmplifier = -1;
      if (player.hasPotionEffect(PotionEffectType.SPEED) || player.hasPotionEffect(PotionEffectType.SLOW)) {
         for (PotionEffect effect : player.getActivePotionEffects()) {
            if (effect.getType().equals(PotionEffectType.SPEED)) {
               speedAmplifier = effect.getAmplifier();
            } else if (effect.getType().equals(PotionEffectType.SLOW)) {
               slownessAmplifier = effect.getAmplifier();
            }
         }
      }

      boolean onSoulSand = player.getLocation().getBlock().getType() == Material.SOUL_SAND
         || player.getLocation().subtract(0.0, 1.0, 0.0).getBlock().getType() == Material.SOUL_SAND;
      boolean touchingLiquid = Jesus.isOverLiquid(player) || player.getLocation().getBlock().isLiquid();
      boolean nearPartialHeightBlock = isNearPartialHeightBlock(player);
      boolean submerged = this.isSubmerged(player);
      Block currentBlock = player.getLocation().getBlock();
      boolean lowCeiling = hasLowCeiling(player);
      boolean inCobweb = this.isInCobweb(player);
      boolean nearIce = isNearIce(player.getLocation());

      try {
         if (this.movementQueue.size() > 1024) {
            this.plugin.getLogger().warning("Speed AsyncProcessor may not be emptying the queue quickly enough");
            this.plugin.getLogger().warning("Queue size is " + this.movementQueue.size());
            if (this.recoveryAnalysisThread == null) {
               this.plugin.getLogger().severe("(Speed) Attempting to recover by starting new consumer.");
               this.recoveryAnalysisThread = new AsyncProcessor();
               this.recoveryAnalysisThread.start();
            } else {
               this.plugin.getLogger().severe("(Speed) No more consumers avaliable.");
            }

            this.plugin.getLogger().warning("Resetting queue...");
            this.movementQueue.clear();
         }

         this.movementQueue.add(
            new SpeedMovementSample(
               event,
               fromOnGround,
               toOnGround,
               speedAmplifier,
               slownessAmplifier,
               player.getVelocity(),
               onSoulSand,
               touchingLiquid,
               nearPartialHeightBlock,
               submerged,
               currentBlock,
               lowCeiling,
               inCobweb,
               nearIce
            )
         );
      } catch (IllegalStateException ex) {
         this.plugin.getLogger().severe("(Speed) Failed to queue movement. Fatal Speed error.");
         this.plugin.getLogger().severe("(Speed) No more consumers avaliable");
         this.plugin.getLogger().severe("(Speed) Speed check has been disabled.");
         this.plugin.checkManager.disableCheck(HackType.SPEED, false);
      }
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void onVehicleEnter(VehicleEnterEvent event) {
      if (event.getEntered().getType() == EntityType.PLAYER) {
         this.diveTicks.put(event.getEntered().getUniqueId(), 2);
      }
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void onVehicleExit(VehicleExitEvent event) {
      if (event.getExited().getType() == EntityType.PLAYER) {
         this.diveTicks.put(event.getExited().getUniqueId(), 2);
      }
   }

   @EventHandler
   public void onWorldUnload(WorldUnloadEvent event) {
      Set<UUID> toRemove = new HashSet<>();

      for (Entry<UUID, Location> entry : this.setbackLocations.entrySet()) {
         if (entry.getValue().getWorld().equals(event.getWorld())) {
            toRemove.add(entry.getKey());
         }
      }

      for (UUID playerId : toRemove) {
         this.setbackLocations.remove(playerId);
      }
   }

   private boolean isInCobweb(Player player) {
      return player.getLocation().getBlock().getType().equals(Material.WEB)
         || player.getLocation().add(0.0, 1.0, 0.0).getBlock().getType().equals(Material.WEB);
   }

   private boolean isSubmerged(Player player) {
      return player.getLocation().add(0.0, 1.0, 0.0).getBlock().isLiquid();
   }

   private boolean hasFlySetbackCooldown(Player player) {
      return this.plugin.checkManager.getCheck(HackType.FLY) != null
         && ((Fly) this.plugin.checkManager.getCheck(HackType.FLY)).hasSetbackCooldown(player);
   }

   public void clearCaches() {
      this.setbackViolationLevels.clear();
      this.setbackLocations.clear();
      this.movementQueue.clear();
      this.horizontalVelocity.clear();
      this.lastVelocityTimes.clear();
   }

   @Override
   public void destroy() {
      super.destroy();
      this.primaryAnalysisThread.stopAnalysis();
   }

   private void accumulateSetbackViolation(Player player, double actualDistance, double expectedDistance) {
      UUID playerId = player.getUniqueId();
      if (this.setbackViolationLevels.containsKey(playerId)) {
         this.setbackViolationLevels
            .put(playerId, this.setbackViolationLevels.get(playerId) + (actualDistance - expectedDistance) * this.setbackViolationMultiplier);
      } else {
         this.setbackViolationLevels.put(playerId, (actualDistance - expectedDistance) * this.setbackViolationMultiplier);
      }

      if (this.setbackViolationLevels.get(playerId) > this.setbackViolationThreshold) {
         this.plugin.getServer().getScheduler().scheduleSyncDelayedTask(this.plugin, new SetbackTask(player));
      }
   }

   public static boolean isNearIce(Location location) {
      BlockCache cache = new BlockCache(location);
      return isIce(cache.getNegativeOffsetBlock(0.0, 0.6, 0.3))
         || isIce(cache.getNegativeOffsetBlock(0.3, 0.6, 0.0))
         || isIce(cache.getNegativeOffsetBlock(0.0, 0.6, -0.3))
         || isIce(cache.getNegativeOffsetBlock(-0.3, 0.6, 0.0))
         || isIce(cache.getNegativeOffsetBlock(-0.3, 0.6, -0.3))
         || isIce(cache.getNegativeOffsetBlock(-0.3, 0.6, 0.3))
         || isIce(cache.getNegativeOffsetBlock(0.3, 0.6, -0.3))
         || isIce(cache.getNegativeOffsetBlock(0.3, 0.6, 0.3))
         || isIce(cache.getNegativeOffsetBlock(0.0, 1.5, 0.3))
         || isIce(cache.getNegativeOffsetBlock(0.3, 1.5, 0.0))
         || isIce(cache.getNegativeOffsetBlock(0.0, 1.5, -0.3))
         || isIce(cache.getNegativeOffsetBlock(-0.3, 1.5, 0.0))
         || isIce(cache.getNegativeOffsetBlock(-0.3, 1.5, -0.3))
         || isIce(cache.getNegativeOffsetBlock(-0.3, 1.5, 0.3))
         || isIce(cache.getNegativeOffsetBlock(0.3, 1.5, -0.3))
         || isIce(cache.getNegativeOffsetBlock(0.3, 1.5, 0.3));
   }

   private static boolean isIce(Block block) {
      return block.getType() == Material.ICE || block.getType() == Material.PACKED_ICE;
   }

   public Location getSetbackLocation(Player player) {
      this.ensureSetbackLocation(player);
      return this.setbackLocations.get(player.getUniqueId());
   }

   private void ensureSetbackLocation(Player player) {
      UUID playerId = player.getUniqueId();
      if (!this.setbackLocations.containsKey(playerId)) {
         Location safeLocation = this.plugin.setbackManager.getSafeLocation(player);
         double dx = Math.abs(player.getLocation().getX() - safeLocation.getX());
         double dz = Math.abs(player.getLocation().getZ() - safeLocation.getZ());
         if (Math.sqrt(Math.pow(dx, 2.0) + Math.pow(dz, 2.0)) < 7.0 && player.getLocation().getY() >= safeLocation.getY()) {
            this.setbackLocations.put(playerId, safeLocation);
         } else {
            this.setbackLocations.put(playerId, player.getLocation());
         }
      }
   }

   private static final class SpeedMovementSample {
      final PlayerMoveEvent moveEvent;
      final boolean fromGround;
      final boolean toGround;
      final int speedAmplifier;
      final int slownessAmplifier;
      final Vector velocity;
      final boolean onSoulSand;
      final boolean touchingLiquid;
      final boolean nearPartialHeightBlock;
      final boolean submerged;
      final Block currentBlock;
      final boolean lowCeiling;
      final boolean inCobweb;
      boolean nearIce;

      SpeedMovementSample(
         PlayerMoveEvent moveEvent,
         boolean fromGround,
         boolean toGround,
         int speedAmplifier,
         int slownessAmplifier,
         Vector velocity,
         boolean onSoulSand,
         boolean touchingLiquid,
         boolean nearPartialHeightBlock,
         boolean submerged,
         Block currentBlock,
         boolean lowCeiling,
         boolean inCobweb,
         boolean nearIce
      ) {
         this.moveEvent = moveEvent;
         this.fromGround = fromGround;
         this.toGround = toGround;
         this.speedAmplifier = speedAmplifier;
         this.slownessAmplifier = slownessAmplifier;
         this.velocity = velocity;
         this.onSoulSand = onSoulSand;
         this.touchingLiquid = touchingLiquid;
         this.nearPartialHeightBlock = nearPartialHeightBlock;
         this.submerged = submerged;
         this.currentBlock = currentBlock;
         this.lowCeiling = lowCeiling;
         this.inCobweb = inCobweb;
      }
   }

   private final class AsyncProcessor extends Thread {
      @Override
      public void run() {
         try {
            while (true) {
               SpeedMovementSample sample = Speed.this.movementQueue.take();
               PlayerMoveEvent event = sample.moveEvent;
               if (!NumberUtil.approximatelyEqual(event.getFrom().getX(), event.getTo().getX(), 0.13)
                  || !NumberUtil.approximatelyEqual(event.getFrom().getZ(), event.getTo().getZ(), 0.13)) {
                  try {
                     Player player = event.getPlayer();
                     UUID playerId = player.getUniqueId();
                     double horizontalVelocityMag = Math.sqrt(Math.pow(sample.velocity.getX(), 2.0) + Math.pow(sample.velocity.getZ(), 2.0));
                     double horizontalDistance = Math.sqrt(
                        Math.pow(event.getTo().getX() - event.getFrom().getX(), 2.0)
                           + Math.pow(event.getTo().getZ() - event.getFrom().getZ(), 2.0)
                     );
                     boolean recentlyDamaged = Speed.this.plugin.combatTracker.wasRecentlyDamaged(player);
                     StringBuilder flags = new StringBuilder();
                     Speed.this.airbornePhaseCounts.remove(playerId);
                     double expectedDistance = Speed.this.sprintingSpeed;
                     if (!NumberUtil.approximatelyEqual(event.getTo().getY() - event.getFrom().getY(), -0.04, 0.062)
                        && sample.currentBlock != null
                        && sample.currentBlock.getType() == Material.WEB
                        && player.getLocation().getY() % 1.0 != 0.0
                        && Speed.this.recordViolation(
                           playerId,
                           1,
                           HackType.SPEED,
                           player.getName() + " failed Speed: moved wrongly in a web (" + (event.getTo().getY() - event.getFrom().getY()) + ")"
                        )) {
                        if (Speed.this.setbackViolationLevels.containsKey(playerId)) {
                           if (Speed.this.setbackViolationLevels.get(playerId) > Speed.this.setbackViolationThreshold) {
                              Speed.this.plugin
                                 .getServer()
                                 .getScheduler()
                                 .scheduleSyncDelayedTask(Speed.this.plugin, new MovementSetbackTask(event));
                           }

                           Speed.this.setbackViolationLevels.put(playerId, Speed.this.setbackViolationLevels.get(playerId) + 1.0);
                        } else {
                           Speed.this.setbackViolationLevels.put(playerId, 1.3);
                        }
                     }

                     if (Speed.this.landingGraceTicks.containsKey(playerId)) {
                        int remaining = Speed.this.landingGraceTicks.get(playerId) - 1;
                        Speed.this.landingGraceTicks.put(playerId, remaining);
                        if (remaining <= 0) {
                           Speed.this.landingGraceTicks.remove(playerId);
                        }

                        expectedDistance *= 1.3;
                     }

                     if (Speed.this.includeMovementFlags && player.isSprinting()) {
                        flags.append("sprinting ");
                     }

                     if (player.isSneaking()) {
                        expectedDistance = Speed.this.sneakingSpeed;
                        if (Speed.this.includeMovementFlags) {
                           flags.append("sneaking ");
                        }
                     }

                     if (ItemUseUtil.isUsingItem(player)) {
                        expectedDistance = Speed.this.itemUseSpeed;
                        if (Speed.this.includeMovementFlags) {
                           flags.append("item ");
                        }
                     }

                     if (sample.nearIce) {
                        expectedDistance = Speed.this.iceSpeed;
                        if (Speed.this.includeMovementFlags) {
                           flags.append("ice ");
                        }
                     }

                     if (sample.onSoulSand) {
                        expectedDistance = Speed.this.soulSandSpeed;
                        if (Speed.this.includeMovementFlags) {
                           flags.append("soulsand ");
                        }
                     }

                     boolean touchingLiquid = sample.touchingLiquid;
                     boolean hasSurfaceDepthStrider = false;
                     if (touchingLiquid && sample.currentBlock != null && !sample.nearPartialHeightBlock && !recentlyDamaged) {
                        if (Speed.this.includeMovementFlags) {
                           flags.append("watersurface ");
                        }

                        if (player.getInventory().getBoots().getEnchantmentLevel(Enchantment.DEPTH_STRIDER) > 0) {
                           hasSurfaceDepthStrider = true;
                           switch (player.getInventory().getBoots().getEnchantmentLevel(Enchantment.DEPTH_STRIDER)) {
                              case 1:
                                 expectedDistance *= 0.5;
                                 if (Speed.this.includeMovementFlags) {
                                    flags.append("depthstrider1 ");
                                 }
                                 break;
                              case 2:
                                 expectedDistance *= 0.8;
                                 if (Speed.this.includeMovementFlags) {
                                    flags.append("depthstrider2 ");
                                 }
                                 break;
                              default:
                                 if (Speed.this.includeMovementFlags) {
                                    flags.append("depthstrider3 ");
                                 }
                           }
                        } else {
                           expectedDistance = Speed.this.surfaceSpeed;
                        }
                     } else if (Speed.this.diveTicks.containsKey(playerId)) {
                        Speed.this.diveTicks.remove(playerId);
                     }

                     if (sample.submerged && !hasSurfaceDepthStrider && !sample.nearPartialHeightBlock) {
                        if (Speed.this.includeMovementFlags) {
                           flags.append("underwater ");
                        }

                        if (player.getInventory().getBoots().getEnchantmentLevel(Enchantment.DEPTH_STRIDER) > 0) {
                           switch (player.getInventory().getBoots().getEnchantmentLevel(Enchantment.DEPTH_STRIDER)) {
                              case 1:
                                 expectedDistance *= 0.6;
                                 if (Speed.this.includeMovementFlags) {
                                    flags.append("depthstrider1 ");
                                 }
                                 break;
                              case 2:
                                 expectedDistance *= 0.8;
                                 if (Speed.this.includeMovementFlags) {
                                    flags.append("depthstrider2 ");
                                 }
                                 break;
                              default:
                                 if (Speed.this.includeMovementFlags) {
                                    flags.append("depthstrider3 ");
                                 }
                           }
                        } else {
                           expectedDistance = Speed.this.underwaterSpeed;
                        }
                     }

                     if (Speed.this.diveTicks.containsKey(playerId)) {
                        if (Speed.this.diveTicks.get(playerId) >= Speed.this.divePeriodTicks) {
                           Speed.this.plugin.logger.logPlayerDebug(player, "(Speed) Finished dive");
                           Speed.this.diveTicks.remove(playerId);
                           Speed.this.completedDivePlayers.add(playerId);
                        } else {
                           Speed.this.diveTicks.put(playerId, Speed.this.diveTicks.get(playerId) + 1);
                           expectedDistance = Speed.this.diveSpeed;
                           if (Speed.this.includeMovementFlags) {
                              flags.append("diving ");
                           }
                        }
                     } else {
                        if (touchingLiquid && !Speed.this.completedDivePlayers.contains(playerId)) {
                           Speed.this.diveTicks.put(playerId, 0);
                           Speed.this.plugin.logger.logPlayerDebug(player, "(Speed) Started dive");
                           expectedDistance = Speed.this.diveSpeed;
                           if (Speed.this.includeMovementFlags) {
                              flags.append("diving ");
                           }
                        }

                        if (touchingLiquid && Speed.this.completedDivePlayers.contains(playerId)) {
                           Speed.this.completedDivePlayers.remove(playerId);
                           if (Speed.this.includeMovementFlags) {
                              Speed.this.plugin.logger.logPlayerDebug(player, "(Speed) Left the water");
                           }
                        }
                     }

                     if (sample.inCobweb) {
                        expectedDistance = Speed.this.cobwebSpeed;
                        if (Speed.this.includeMovementFlags) {
                           flags.append("cobweb ");
                        }
                     }

                     if (sample.speedAmplifier >= 0) {
                        expectedDistance += expectedDistance * (sample.speedAmplifier + 1) * Speed.this.speedPotionMultiplier;
                        if (Speed.this.includeMovementFlags) {
                           flags.append("speed").append(sample.speedAmplifier + 1).append(" ");
                        }
                     }

                     if (sample.slownessAmplifier >= 0) {
                        expectedDistance -= expectedDistance * (sample.slownessAmplifier + 1) * Speed.this.slownessPotionMultiplier;
                        if (Speed.this.includeMovementFlags) {
                           flags.append("slow").append(sample.slownessAmplifier + 1).append(" ");
                        }
                     }

                     expectedDistance = expectedDistance * 5.0 * player.getWalkSpeed();
                     if (GroundUtil.isFenceOrWall(sample.currentBlock.getType())
                        || sample.lowCeiling
                        || sample.nearPartialHeightBlock
                        || sample.currentBlock.getType() == Material.SNOW) {
                        if (Speed.this.includeMovementFlags) {
                           flags.append("boost ");
                        }

                        expectedDistance *= Speed.this.jumpMultiplier;
                     }

                     if (sample.toGround
                        && sample.fromGround
                        && !Speed.this.plugin.playerStateTracker.hasActiveVelocity(player)
                        && Speed.this.lastVelocityTimes.get(playerId) + 200L < System.currentTimeMillis()) {
                        String flagText = flags.toString();
                        if (Speed.this.includeMovementFlags) {
                           Speed.this.plugin
                              .logger
                              .logPlayerDebug(
                                 player,
                                 "(Speed) PlayerMoveEvent distance[r:" + horizontalDistance + ",t:" + expectedDistance + ",f:" + flagText + "]"
                              );
                        }

                        if (horizontalDistance > expectedDistance) {
                           if (!Speed.this.recentSpeedViolators.contains(playerId) && !(horizontalDistance - expectedDistance > 0.8)) {
                              Speed.this.recentSpeedViolators.add(playerId);
                           } else if (Speed.this.recordViolation(
                                 playerId,
                                 2,
                                 HackType.SPEED,
                                 player.getName()
                                    + " failed Speed: tried to move too quickly ("
                                    + horizontalDistance
                                    + " blocks, expected "
                                    + expectedDistance
                                    + "), f:"
                                    + flagText
                              )
                              && !Speed.this.hasFlySetbackCooldown(player)) {
                              Speed.this.ensureSetbackLocation(player);
                              Speed.this.accumulateSetbackViolation(player, horizontalDistance, expectedDistance);
                           }
                        }
                     } else {
                        flags.append("hvel").append(horizontalVelocityMag).append(' ');
                        boolean hasActiveVelocity = Speed.this.plugin.playerStateTracker.hasActiveVelocity(player);
                        double deltaY = event.getTo().getY() - event.getFrom().getY();
                        Speed.this.lastVerticalDisplacements.put(playerId, deltaY);
                        boolean applyAirPhase = true;
                        double packetHorizontalVelocity = Speed.this.horizontalVelocity.get(playerId);
                        Long lastVelocityTime = Speed.this.lastVelocityTimes.get(playerId);
                        long velocityAgeMillis = lastVelocityTime != null ? System.currentTimeMillis() - lastVelocityTime : Long.MAX_VALUE;
                        if (sample.fromGround && !hasActiveVelocity && velocityAgeMillis > 100L) {
                           flags.append("takeoff ");
                           double takeoffSpeed = expectedDistance;
                           takeoffSpeed += takeoffSpeed * (Speed.this.speedPotionMultiplier * (sample.speedAmplifier + 1));
                           takeoffSpeed -= takeoffSpeed * (Speed.this.slownessPotionMultiplier * (sample.slownessAmplifier + 1));
                           takeoffSpeed += player.getWalkSpeed() * 2.0F;
                           expectedDistance = takeoffSpeed;
                           if (horizontalDistance <= expectedDistance) {
                              applyAirPhase = false;
                           }
                        } else if (sample.toGround && !hasActiveVelocity && velocityAgeMillis > 100L) {
                           flags.append("landing ");
                           expectedDistance *= 1.2;
                           if (horizontalDistance <= expectedDistance) {
                              applyAirPhase = false;
                           }

                           Speed.this.landingGraceTicks.put(playerId, 2);
                        } else if (hasActiveVelocity && !Speed.this.plugin.combatTracker.wasRecentlyDamaged(player)) {
                           flags.append("velocity ");
                           applyAirPhase = false;
                           expectedDistance = horizontalVelocityMag * Speed.this.velocityMultiplier > packetHorizontalVelocity
                              ? horizontalVelocityMag * Speed.this.velocityMultiplier
                              : packetHorizontalVelocity;
                           if (horizontalDistance <= expectedDistance) {
                              applyAirPhase = false;
                           }
                        } else if (Speed.this.plugin.combatTracker.wasRecentlyDamaged(player)) {
                           flags.append("damaged ");
                           applyAirPhase = false;
                           DamageCause damageCause = Speed.this.plugin.combatTracker.getLastDamageCause(player);
                           switch (damageCause) {
                              case ENTITY_ATTACK:
                              case PROJECTILE:
                                 flags.append("attacked");
                                 expectedDistance = Speed.this.sprintingSpeed * Speed.this.jumpMultiplier
                                    + Speed.this.horizontalVelocity.get(playerId) * Speed.this.velocityMultiplier;
                                 break;
                              case ENTITY_EXPLOSION:
                                 flags.append("blownup");
                                 expectedDistance = Speed.this.sprintingSpeed * Speed.this.jumpMultiplier
                                    + horizontalVelocityMag * 1.5 * Speed.this.velocityMultiplier;
                                 break;
                              default:
                                 expectedDistance = Speed.this.sprintingSpeed * Speed.this.jumpMultiplier * 2.2;
                           }
                        }

                        if (!hasActiveVelocity
                           && !Speed.this.plugin.combatTracker.wasRecentlyDamaged(player)
                           && GroundUtil.isNearBounceBlock(player)) {
                           expectedDistance = Speed.this.sprintingSpeed * Speed.this.jumpMultiplier;
                        }

                        if (applyAirPhase) {
                           if (Speed.this.airbornePhaseCounts.containsKey(playerId)) {
                              Speed.this.airbornePhaseCounts.put(playerId, Speed.this.airbornePhaseCounts.get(playerId) + 1);
                           } else {
                              Speed.this.airbornePhaseCounts.put(playerId, 0);
                           }

                           int airPhase = Speed.this.airbornePhaseCounts.get(playerId);
                           flags.append("phase").append(airPhase).append(' ');
                           double phaseMultiplier = NumberUtil.multiplyRepeatedly(2.2, 1.5, airPhase);
                           phaseMultiplier += phaseMultiplier * (Speed.this.speedPotionMultiplier * (sample.speedAmplifier + 1));
                           phaseMultiplier -= phaseMultiplier * (Speed.this.slownessPotionMultiplier * (sample.slownessAmplifier + 1));
                           phaseMultiplier += player.getWalkSpeed() * 2.0F;
                           phaseMultiplier += expectedDistance * 2.0;
                           expectedDistance = horizontalVelocityMag * phaseMultiplier;
                        }

                        double minAirSpeed = Speed.this.sprintingSpeed * Speed.this.jumpMultiplier;
                        if (expectedDistance < minAirSpeed) {
                           expectedDistance = minAirSpeed;
                        }

                        String flagText = flags.toString();
                        if (ElytraUtil.isGliding(player)) {
                           expectedDistance = Double.MAX_VALUE;
                        }

                        if (horizontalDistance > expectedDistance) {
                           if (!Speed.this.recentSpeedViolators.contains(playerId) && !(horizontalDistance - expectedDistance > 0.8)) {
                              Speed.this.recentSpeedViolators.add(playerId);
                           } else if (Speed.this.recordViolation(
                              playerId,
                              1,
                              HackType.SPEED,
                              player.getName()
                                 + " failed Speed: moved too quickly midair ("
                                 + horizontalDistance
                                 + " blocks, expected "
                                 + expectedDistance
                                 + "), f:"
                                 + flagText
                           )) {
                              if (Speed.this.hasFlySetbackCooldown(player)) {
                                 continue;
                              }

                              Speed.this.ensureSetbackLocation(player);
                              Speed.this.accumulateSetbackViolation(player, horizontalDistance, expectedDistance);
                           }
                        }

                        if (sample.toGround) {
                           Speed.this.airbornePhaseCounts.put(playerId, 0);
                        }
                     }
                  } catch (NullPointerException ignored) {
                  }
               }
            }
         } catch (InterruptedException ex) {
            Speed.this.plugin.getLogger().info("Speed AsyncProcessor is exiting due to an interrupt");
         } catch (Exception ex) {
            Speed.this.plugin.getLogger().warning("(Speed) (AsyncProcessor) WARNING: Automatically handled possible error");
            this.run();
         }
      }

      public void stopAnalysis() {
         this.interrupt();
      }
   }

   private class PacketListener extends PacketAdapter {
      PacketListener(Plugin plugin, PacketType... packetTypes) {
         super(plugin, packetTypes);
      }

      @Override
      public void onPacketReceiving(PacketEvent event) {
         if (event.getPacketType() == Client.BLOCK_PLACE) {
            Player player = event.getPlayer();
            if (Speed.this.plugin.checkManager.isBypassed(player)) {
               return;
            }

            UUID playerId = player.getUniqueId();
            if (!Speed.this.itemUseCounts.containsKey(playerId)) {
               Speed.this.itemUseCounts.put(playerId, 1);
            } else {
               Speed.this.itemUseCounts.put(playerId, Speed.this.itemUseCounts.get(playerId) + 1);
               if (Speed.this.itemUseCounts.get(playerId) > Speed.this.maxItemUseToggles) {
                  if (Speed.this.hasFlySetbackCooldown(player)) {
                     return;
                  }

                  if (Speed.this.recordViolation(
                     playerId,
                     1,
                     HackType.SPEED,
                     player.getName()
                        + " failed Speed: tried to toggle use too quickly ("
                        + Speed.this.itemUseCounts.get(playerId)
                        + " toggles/second)"
                  )) {
                     Speed.this.ensureSetbackLocation(player);
                     if (Speed.this.setbackViolationLevels.containsKey(playerId)) {
                        if (Speed.this.setbackViolationLevels.get(playerId) > Speed.this.setbackViolationThreshold) {
                           player.teleport(Speed.this.setbackLocations.get(playerId), TeleportCause.SPECTATE);
                        }

                        Speed.this.setbackViolationLevels.put(playerId, Speed.this.setbackViolationLevels.get(playerId) + 1.0);
                     } else {
                        Speed.this.setbackViolationLevels.put(playerId, 1.0);
                     }
                  }
               }
            }
         }
      }

      @Override
      public void onPacketSending(PacketEvent event) {
         WrapperPlayServerEntityVelocity packet = new WrapperPlayServerEntityVelocity(event.getPacket());
         Vector velocity = packet.getVelocity();
         double horizontalSpeed = Math.sqrt(Math.pow(velocity.getX(), 2.0) + Math.pow(velocity.getZ(), 2.0));
         if (packet.getEntityID() == event.getPlayer().getEntityId()) {
            UUID playerId = event.getPlayer().getUniqueId();
            Speed.this.horizontalVelocity.put(playerId, horizontalSpeed);
            Speed.this.lastVelocityTimes.put(playerId, System.currentTimeMillis());
         }
      }
   }

   private class ViolationDecayTask implements Runnable {
      @Override
      public void run() {
         for (Player player : Bukkit.getServer().getOnlinePlayers()) {
            Speed.this.decreaseViolationLevel(player.getUniqueId(), 1);
         }
      }
   }

   private class ResetMoveCountTask implements Runnable {
      @Override
      public void run() {
         for (Player player : Bukkit.getServer().getOnlinePlayers()) {
            Speed.this.moveCounts.put(player.getUniqueId(), 0);
         }
      }
   }

   private class ResetTimerCountTask implements Runnable {
      @Override
      public void run() {
         for (Player player : Bukkit.getServer().getOnlinePlayers()) {
            Speed.this.customMoveCounts.put(player.getUniqueId(), 0);
         }
      }
   }

   private class ResetInteractionCountsTask implements Runnable {
      @Override
      public void run() {
         for (Player player : Bukkit.getServer().getOnlinePlayers()) {
            UUID playerId = player.getUniqueId();
            Speed.this.sneakToggleCounts.put(playerId, 0);
            Speed.this.itemUseCounts.put(playerId, 0);
            Speed.this.decreaseViolationLevel(playerId, 1);
         }
      }
   }

   private class ExpireMovementExemptionTask implements Runnable {
      private final UUID playerId;

      ExpireMovementExemptionTask(UUID playerId) {
         this.playerId = playerId;
      }

      @Override
      public void run() {
         Speed.this.movementExemptions.remove(this.playerId);
      }
   }

   private class SetbackTask implements Runnable {
      private final Player player;

      SetbackTask(Player player) {
         this.player = player;
      }

      @Override
      public void run() {
         if (this.player.isOnline()
            && !this.player.isDead()
            && !this.player.isFlying()
            && Speed.this.getSetbackLocation(this.player) != null
            && !Speed.this.hasFlySetbackCooldown(this.player)) {
            Speed.this.plugin.setbackManager.beginSetback(Speed.this, this.player);
            this.player.teleport(Speed.this.getSetbackLocation(this.player), TeleportCause.UNKNOWN);
         }
      }
   }

   private class MovementSetbackTask implements Runnable {
      private final PlayerMoveEvent moveEvent;

      MovementSetbackTask(PlayerMoveEvent moveEvent) {
         this.moveEvent = moveEvent;
      }

      @Override
      public void run() {
         Player player = this.moveEvent.getPlayer();
         player.teleport(Speed.this.setbackLocations.get(player.getUniqueId()), TeleportCause.UNKNOWN);
      }
   }
}
