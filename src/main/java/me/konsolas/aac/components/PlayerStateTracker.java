package me.konsolas.aac.components;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import me.konsolas.aac.AAC;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent.RegainReason;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerAnimationType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerVelocityEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.util.Vector;

public class PlayerStateTracker implements Listener {
   private final AAC plugin;
   private final Set<UUID> recentlyLanded = new HashSet<>();
   private final Set<UUID> recentlyAirborne = new HashSet<>();
   private final Map<UUID, Long> lastArmSwingTimes = new HashMap<>();
   private final Map<UUID, Long> lastHealthRegainTimes = new HashMap<>();
   private final Map<UUID, RegainReason> lastHealthRegainReasons = new HashMap<>();
   private final Map<UUID, Long> lastInteractionTimes = new HashMap<>();
   private final ConcurrentMap<UUID, Vector> activeVelocities = new ConcurrentHashMap<>();
   private final ConcurrentMap<UUID, Long> lastVelocityTimes = new ConcurrentHashMap<>();
   private final Map<UUID, Location> lastMoveLocations = new HashMap<>();

   public PlayerStateTracker(AAC plugin) {
      this.plugin = plugin;
   }

   public void updateGroundState(PlayerMoveEvent event, boolean fromOnGround, boolean toOnGround) {
      UUID playerId = event.getPlayer().getUniqueId();
      if (fromOnGround && !toOnGround) {
         this.recentlyAirborne.add(playerId);
         Bukkit.getServer().getScheduler().scheduleSyncDelayedTask(this.plugin, new ClearTakeoffGraceTask(playerId), 3L);
      } else if (!fromOnGround && toOnGround) {
         this.recentlyLanded.add(playerId);
         Bukkit.getServer().getScheduler().scheduleSyncDelayedTask(this.plugin, new ClearLandingGraceTask(playerId), 3L);
      }

      if (toOnGround) {
         this.activeVelocities.remove(playerId);
      } else {
         Vector velocity = event.getPlayer().getVelocity();
         if (velocity.getY() == 0.0 && velocity.getX() == 0.0 && velocity.getZ() == 0.0) {
            this.activeVelocities.remove(playerId);
         }
      }

      this.lastMoveLocations.put(playerId, event.getFrom());
   }

   @EventHandler
   public synchronized void onPlayerVelocity(PlayerVelocityEvent event) {
      this.activeVelocities.put(event.getPlayer().getUniqueId(), event.getVelocity());
      this.lastVelocityTimes.put(event.getPlayer().getUniqueId(), System.currentTimeMillis());
   }

   @EventHandler
   public void onPlayerAnimation(PlayerAnimationEvent event) {
      if (event.getAnimationType() == PlayerAnimationType.ARM_SWING) {
         this.lastArmSwingTimes.put(event.getPlayer().getUniqueId(), System.currentTimeMillis());
      }
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void onEntityRegainHealth(EntityRegainHealthEvent event) {
      if (event.getEntity().getType() == EntityType.PLAYER) {
         this.lastHealthRegainTimes.put(event.getEntity().getUniqueId(), System.currentTimeMillis());
         this.lastHealthRegainReasons.put(event.getEntity().getUniqueId(), event.getRegainReason());
      }
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void onPlayerInteract(PlayerInteractEvent event) {
      this.lastInteractionTimes.put(event.getPlayer().getUniqueId(), System.currentTimeMillis());
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void onWorldUnload(WorldUnloadEvent event) {
      Set<UUID> toRemove = new HashSet<>();

      for (Map.Entry<UUID, Location> entry : this.lastMoveLocations.entrySet()) {
         if (entry.getValue().getWorld().equals(event.getWorld())) {
            toRemove.add(entry.getKey());
         }
      }

      for (UUID playerId : toRemove) {
         this.lastMoveLocations.remove(playerId);
      }
   }

   public void clearTakeoffGrace(Player player) {
      this.recentlyAirborne.remove(player.getUniqueId());
   }

   public boolean hasLandingGrace(Player player) {
      return this.recentlyLanded.contains(player.getUniqueId());
   }

   public boolean hasTakeoffGrace(Player player) {
      return this.recentlyAirborne.contains(player.getUniqueId());
   }

   public synchronized boolean hasActiveVelocity(Player player) {
      return this.activeVelocities.containsKey(player.getUniqueId());
   }

   public synchronized Vector getActiveVelocity(Player player) {
      return this.activeVelocities.get(player.getUniqueId());
   }

   public synchronized long getLastVelocityTime(Player player) {
      Long timestamp = this.lastVelocityTimes.get(player.getUniqueId());
      return timestamp != null ? timestamp : 0L;
   }

   public long getLastArmSwingTime(Player player) {
      try {
         return this.lastArmSwingTimes.get(player.getUniqueId());
      } catch (NullPointerException ex) {
         return 0L;
      }
   }

   public long getLastHealthRegainTime(Player player) {
      try {
         return this.lastHealthRegainTimes.get(player.getUniqueId());
      } catch (NullPointerException ex) {
         return 0L;
      }
   }

   public RegainReason getLastHealthRegainReason(Player player) {
      try {
         return this.lastHealthRegainReasons.get(player.getUniqueId());
      } catch (NullPointerException ex) {
         return RegainReason.CUSTOM;
      }
   }

   public long getLastInteractionTime(Player player) {
      try {
         return this.lastInteractionTimes.get(player.getUniqueId());
      } catch (NullPointerException ex) {
         return 0L;
      }
   }

   private final class ClearTakeoffGraceTask implements Runnable {
      private final UUID playerId;

      private ClearTakeoffGraceTask(UUID playerId) {
         this.playerId = playerId;
      }

      @Override
      public void run() {
         PlayerStateTracker.this.recentlyAirborne.remove(this.playerId);
      }
   }

   private final class ClearLandingGraceTask implements Runnable {
      private final UUID playerId;

      private ClearLandingGraceTask(UUID playerId) {
         this.playerId = playerId;
      }

      @Override
      public void run() {
         PlayerStateTracker.this.recentlyLanded.remove(this.playerId);
      }
   }
}
