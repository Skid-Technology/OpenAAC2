package me.konsolas.aac.components;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import me.konsolas.aac.AAC;
import me.konsolas.aac.detectors.Detector;
import me.konsolas.aac.detectors.MoveListener;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.potion.PotionEffectType;

public class SetbackManager implements Listener, MoveListener {
   private final AAC plugin;
   private final Map<UUID, Location> safeLocations = new ConcurrentHashMap<>();
   private final Map<UUID, PlayerMoveEvent> pendingMoveEvents = new ConcurrentHashMap<>();
   private final Map<UUID, Detector> setbackChecks = new ConcurrentHashMap<>();

   public SetbackManager(AAC plugin) {
      this.plugin = plugin;
   }

   public void beginSetback(Detector detector, Player player) {
      this.setbackChecks.put(player.getUniqueId(), detector);
   }

   public void endSetback(Player player) {
      this.setbackChecks.remove(player.getUniqueId());
   }

   @EventHandler(ignoreCancelled = false, priority = EventPriority.MONITOR)
   public void onPlayerTeleport(PlayerTeleportEvent event) {
      UUID playerId = event.getPlayer().getUniqueId();
      if (this.setbackChecks.containsKey(playerId) && event.getCause() == TeleportCause.UNKNOWN) {
         this.setbackChecks.remove(playerId);
      } else {
         if (event.getTo().equals(event.getFrom()) && event.getCause() == TeleportCause.UNKNOWN) {
            return;
         }

         this.safeLocations.put(playerId, event.getTo().clone());
      }
   }

   @EventHandler(ignoreCancelled = false, priority = EventPriority.MONITOR)
   public void onPlayerRespawn(PlayerRespawnEvent event) {
      this.safeLocations.put(event.getPlayer().getUniqueId(), event.getRespawnLocation().clone());
   }

   @EventHandler(ignoreCancelled = false, priority = EventPriority.MONITOR)
   public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
      this.safeLocations.remove(event.getPlayer().getUniqueId());
   }

   public Detector getSetbackCheck(Player player) {
      return this.setbackChecks.get(player.getUniqueId());
   }

   private void saveDestination(PlayerMoveEvent event) {
      this.safeLocations.put(event.getPlayer().getUniqueId(), event.getTo().clone());
   }

   private void saveOrigin(PlayerMoveEvent event) {
      UUID playerId = event.getPlayer().getUniqueId();
      if (this.pendingMoveEvents.containsKey(playerId)) {
         PlayerMoveEvent previousMove = this.pendingMoveEvents.get(playerId);
         double previousDeltaY = previousMove.getTo().getY() - previousMove.getFrom().getY();
         double currentDeltaY = event.getTo().getY() - event.getFrom().getY();
         if (previousDeltaY < 0.0 && currentDeltaY > 0.0) {
            this.safeLocations.put(playerId, event.getFrom().clone());
         }
      }
   }

   private void updateSafeLocation(PlayerMoveEvent event) {
      UUID playerId = event.getPlayer().getUniqueId();
      if (this.safeLocations.containsKey(playerId)) {
         if (event.getTo().getY() < this.safeLocations.get(playerId).getY()
            && Math.abs(event.getFrom().getY() - event.getTo().getY()) < 3.0) {
            this.safeLocations.put(playerId, event.getTo().clone());
            return;
         }

         this.pendingMoveEvents.put(playerId, event);
      } else {
         this.safeLocations.put(playerId, event.getPlayer().getLocation());
      }
   }

   public Location getSafeLocation(Player player) {
      Location location = this.safeLocations.get(player.getUniqueId());
      return location != null ? location : player.getLocation();
   }

   @Override
   public void onPlayerMove(PlayerMoveEvent event, boolean fromOnGround, boolean toOnGround) {
      if (fromOnGround && toOnGround) {
         this.saveDestination(event);
      } else {
         if (fromOnGround) {
            this.saveOrigin(event);
         } else if (toOnGround) {
            this.updateSafeLocation(event);
         }

         if (event.getPlayer().hasPotionEffect(PotionEffectType.LEVITATION)) {
            this.safeLocations.put(event.getPlayer().getUniqueId(), event.getPlayer().getLocation());
         }
      }
   }

   @Override
   public boolean shouldProcessMove(PlayerMoveEvent event) {
      if (event.getPlayer().isFlying()) {
         this.safeLocations.put(event.getPlayer().getUniqueId(), event.getPlayer().getLocation());
      }

      return true;
   }

   @EventHandler
   public void onWorldUnload(WorldUnloadEvent event) {
      Set<UUID> toRemove = new HashSet<>();

      for (Map.Entry<UUID, Location> entry : this.safeLocations.entrySet()) {
         if (entry.getValue().getWorld().equals(event.getWorld())) {
            toRemove.add(entry.getKey());
         }
      }

      for (UUID playerId : toRemove) {
         this.safeLocations.remove(playerId);
      }
   }
}
