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
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.detectors.Detector;
import me.konsolas.aac.detectors.MoveListener;
import me.konsolas.aac.internal.packetwrapper.WrapperPlayServerPosition;
import me.konsolas.aac.internal.packetwrapper.WrapperPlayServerPosition.PlayerTeleportFlag;
import me.konsolas.aac.util.BlockCache;
import me.konsolas.aac.util.general.ElytraUtil;
import me.konsolas.aac.util.ground.GroundUtil;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.plugin.Plugin;

public final class Phase extends Detector implements MoveListener {
   private final Set<UUID> exemptPlayers = new HashSet<>();
   private final Map<UUID, Location> lastValidLocations = new HashMap<>();
   private final ConcurrentMap<UUID, Long> frozenPlayers = new ConcurrentHashMap<>();
   private final Set<UUID> pendingUnfreezeSetbacks = new HashSet<>();
   private final Map<UUID, Block> enclosedBlocks = new HashMap<>();
   private int freezeTime = 500;
   private double maxDist = 3.0;
   private boolean checkVclip = true;

   public Phase(AAC plugin) {
      super(plugin);
      this.freezeTime = this.plugin.getConfig().getInt("phase.freeze_time", this.freezeTime);
      this.maxDist = this.plugin.getConfig().getDouble("phase.max_dist", this.maxDist);
      this.checkVclip = this.plugin.getConfig().getBoolean("phase.check_vclip", this.checkVclip);
      PacketListener packetListener = new PacketListener(this.plugin, Client.POSITION, Client.POSITION_LOOK, Client.LOOK, Server.POSITION);
      this.packetListeners.add(packetListener);
      ProtocolLibrary.getProtocolManager().addPacketListener(packetListener);
      this.scheduledTaskIds
         .add(Bukkit.getServer().getScheduler().scheduleSyncRepeatingTask(this.plugin, new ViolationDecayTask(), 69L, 47L));
   }

   @Override
   public boolean shouldProcessMove(PlayerMoveEvent event) {
      Player player = event.getPlayer();
      return player.getVehicle() == null
         && player.getGameMode() != GameMode.SPECTATOR
         && player.getGameMode() != GameMode.CREATIVE
         && !this.exemptPlayers.contains(player.getUniqueId())
         && !ElytraUtil.isGliding(player);
   }

   @Override
   public void onPlayerMove(PlayerMoveEvent event, boolean fromOnGround, boolean toOnGround) {
      Player player = event.getPlayer();
      UUID playerId = player.getUniqueId();
      if (this.pendingUnfreezeSetbacks.contains(playerId)) {
         event.setTo(this.lastValidLocations.get(playerId));
         this.pendingUnfreezeSetbacks.remove(playerId);
      } else if (this.frozenPlayers.containsKey(playerId)) {
         event.setTo(this.lastValidLocations.get(playerId));
      } else {
         if (this.enclosedBlocks.containsKey(playerId)) {
            Block enclosedBlock = this.enclosedBlocks.get(playerId);
            if (isEnclosedInSolidBlocks(enclosedBlock.getLocation())) {
               if (!player.getLocation().getBlock().equals(enclosedBlock)
                  && this.recordViolation(
                     playerId,
                     1,
                     HackType.PHASE,
                     player.getName()
                        + " failed Phase: Moved out of "
                        + enclosedBlock.getType()
                        + " at "
                        + enclosedBlock.getLocation().toVector().toString()
                  )) {
                  event.setTo(enclosedBlock.getLocation().add(0.5, 0.0, 0.5));
                  return;
               }
            } else {
               this.enclosedBlocks.remove(playerId);
            }
         }

         if (!this.lastValidLocations.containsKey(playerId)) {
            this.lastValidLocations.put(playerId, event.getFrom());
         }

         double deltaY = event.getTo().getY() - event.getFrom().getY();
         double horizontalDistance = Math.sqrt(
            Math.pow(event.getTo().getX() - event.getFrom().getX(), 2.0)
               + Math.pow(event.getTo().getZ() - event.getFrom().getZ(), 2.0)
         );
         if (this.checkVclip && horizontalDistance < 0.9) {
            if (deltaY < -1.0) {
               Location cursor = event.getFrom().clone();
               int minY = (int) cursor.getY() - 10 > event.getTo().getY() ? (int) cursor.getY() - 10 : (int) event.getTo().getY();

               for (Block block = cursor.subtract(0.0, 1.0, 0.0).getBlock();
                  cursor.getY() > minY;
                  block = cursor.subtract(0.0, 1.0, 0.0).getBlock()) {
                  if (GroundUtil.isSolidFullBlock(block)
                     && this.recordViolation(
                        playerId,
                        1,
                        HackType.PHASE,
                        player.getName()
                           + " failed Phase: clipped down through "
                           + block.getType()
                           + " at "
                           + block.getLocation().toVector().toString()
                     )) {
                     this.frozenPlayers.put(playerId, System.currentTimeMillis());
                     this.enclosedBlocks.remove(playerId);
                     event.setTo(this.lastValidLocations.get(playerId));
                     return;
                  }
               }
            } else if (deltaY > 1.0) {
               Location cursor = event.getFrom().clone();
               int maxY = (int) cursor.getY() + 10 < event.getTo().getY() ? (int) cursor.getY() + 10 : (int) event.getTo().getY();

               while (cursor.getY() < maxY) {
                  Block block = cursor.add(0.0, 1.0, 0.0).getBlock();
                  if (GroundUtil.isSolidFullBlock(block)
                     && this.recordViolation(
                        playerId,
                        1,
                        HackType.PHASE,
                        player.getName()
                           + " failed Phase: clipped up through "
                           + block.getType()
                           + " at "
                           + block.getLocation().toVector().toString()
                     )) {
                     this.frozenPlayers.put(playerId, System.currentTimeMillis());
                     this.enclosedBlocks.remove(playerId);
                     event.setTo(this.lastValidLocations.get(playerId));
                     return;
                  }
               }
            }
         }

         boolean fromPassable = isLocationPassable(event.getFrom());
         if (isLocationPassable(event.getTo())) {
            Location lastValid = this.lastValidLocations.get(playerId);
            if (!isLocationClearOfStandableBlocks(event.getTo()) || !toOnGround) {
               Location destination = event.getTo().clone();

               double distanceSquared;
               try {
                  distanceSquared = lastValid.distanceSquared(destination);
               } catch (IllegalArgumentException ex) {
                  this.lastValidLocations.put(playerId, destination);
                  return;
               }

               if (distanceSquared > this.maxDist * this.maxDist && !lastValid.equals(event.getFrom())) {
                  this.lastValidLocations.put(playerId, destination);
               }
            } else if (!lastValid.equals(event.getFrom())) {
               this.lastValidLocations.put(playerId, event.getTo().clone());
            }
         } else {
            boolean fromEnclosed = isEnclosedInSolidBlocks(event.getFrom());
            if (fromPassable) {
               if (this.recordViolation(
                  playerId,
                  1,
                  HackType.PHASE,
                  player.getName()
                     + " failed Phase: moved into "
                     + event.getTo().getBlock().getType()
                     + " at "
                     + event.getTo().getBlock().getLocation().toVector().toString()
               )) {
                  this.enclosedBlocks.remove(playerId);
                  event.setTo(this.lastValidLocations.get(playerId));
                  this.frozenPlayers.put(playerId, System.currentTimeMillis());
               }
            } else if (fromEnclosed) {
               this.enclosedBlocks.put(playerId, player.getLocation().getBlock());
            }
         }
      }
   }

   public static boolean isLocationPassable(Location location) {
      BlockCache cache = new BlockCache(location);
      return !GroundUtil.isSolidFullBlock(cache.getOffsetBlock(0.0, 0.0, 0.3))
         && !GroundUtil.isSolidFullBlock(cache.getOffsetBlock(0.3, 0.0, 0.0))
         && !GroundUtil.isSolidFullBlock(cache.getOffsetBlock(0.0, 0.0, -0.3))
         && !GroundUtil.isSolidFullBlock(cache.getOffsetBlock(-0.3, 0.0, 0.0))
         && !GroundUtil.isSolidFullBlock(cache.getOffsetBlock(-0.3, 0.0, -0.3))
         && !GroundUtil.isSolidFullBlock(cache.getOffsetBlock(-0.3, 0.0, 0.3))
         && !GroundUtil.isSolidFullBlock(cache.getOffsetBlock(0.3, 0.0, -0.3))
         && !GroundUtil.isSolidFullBlock(cache.getOffsetBlock(0.3, 0.0, 0.3))
         && !GroundUtil.isSolidFullBlock(cache.getOffsetBlock(0.0, 1.68, 0.3))
         && !GroundUtil.isSolidFullBlock(cache.getOffsetBlock(0.3, 1.68, 0.0))
         && !GroundUtil.isSolidFullBlock(cache.getOffsetBlock(0.0, 1.68, -0.3))
         && !GroundUtil.isSolidFullBlock(cache.getOffsetBlock(-0.3, 1.68, 0.0))
         && !GroundUtil.isSolidFullBlock(cache.getOffsetBlock(-0.3, 1.68, -0.3))
         && !GroundUtil.isSolidFullBlock(cache.getOffsetBlock(-0.3, 1.68, 0.3))
         && !GroundUtil.isSolidFullBlock(cache.getOffsetBlock(0.3, 1.68, -0.3))
         && !GroundUtil.isSolidFullBlock(cache.getOffsetBlock(0.3, 1.68, 0.3))
         && !GroundUtil.isSolidFullBlock(cache.getOffsetBlock(0.0, 0.9, 0.3))
         && !GroundUtil.isSolidFullBlock(cache.getOffsetBlock(0.3, 0.9, 0.0))
         && !GroundUtil.isSolidFullBlock(cache.getOffsetBlock(0.0, 0.9, -0.3))
         && !GroundUtil.isSolidFullBlock(cache.getOffsetBlock(-0.3, 0.9, 0.0))
         && !GroundUtil.isSolidFullBlock(cache.getOffsetBlock(-0.3, 0.9, -0.3))
         && !GroundUtil.isSolidFullBlock(cache.getOffsetBlock(-0.3, 0.9, 0.3))
         && !GroundUtil.isSolidFullBlock(cache.getOffsetBlock(0.3, 0.9, -0.3))
         && !GroundUtil.isSolidFullBlock(cache.getOffsetBlock(0.3, 0.9, 0.3));
   }

   public static boolean isLocationClearOfStandableBlocks(Location location) {
      BlockCache cache = new BlockCache(location);
      return !GroundUtil.isStandableBlock(cache.getOffsetBlock(0.0, 0.0, 0.3))
         && !GroundUtil.isStandableBlock(cache.getOffsetBlock(0.3, 0.0, 0.0))
         && !GroundUtil.isStandableBlock(cache.getOffsetBlock(0.0, 0.0, -0.3))
         && !GroundUtil.isStandableBlock(cache.getOffsetBlock(-0.3, 0.0, 0.0))
         && !GroundUtil.isStandableBlock(cache.getOffsetBlock(-0.3, 0.0, -0.3))
         && !GroundUtil.isStandableBlock(cache.getOffsetBlock(-0.3, 0.0, 0.3))
         && !GroundUtil.isStandableBlock(cache.getOffsetBlock(0.3, 0.0, -0.3))
         && !GroundUtil.isStandableBlock(cache.getOffsetBlock(0.3, 0.0, 0.3))
         && !GroundUtil.isStandableBlock(cache.getOffsetBlock(0.0, 1.68, 0.3))
         && !GroundUtil.isStandableBlock(cache.getOffsetBlock(0.3, 1.68, 0.0))
         && !GroundUtil.isStandableBlock(cache.getOffsetBlock(0.0, 1.68, -0.3))
         && !GroundUtil.isStandableBlock(cache.getOffsetBlock(-0.3, 1.68, 0.0))
         && !GroundUtil.isStandableBlock(cache.getOffsetBlock(-0.3, 1.68, -0.3))
         && !GroundUtil.isStandableBlock(cache.getOffsetBlock(-0.3, 1.68, 0.3))
         && !GroundUtil.isStandableBlock(cache.getOffsetBlock(0.3, 1.68, -0.3))
         && !GroundUtil.isStandableBlock(cache.getOffsetBlock(0.3, 1.68, 0.3))
         && !GroundUtil.isStandableBlock(cache.getOffsetBlock(0.0, 0.9, 0.3))
         && !GroundUtil.isStandableBlock(cache.getOffsetBlock(0.3, 0.9, 0.0))
         && !GroundUtil.isStandableBlock(cache.getOffsetBlock(0.0, 0.9, -0.3))
         && !GroundUtil.isStandableBlock(cache.getOffsetBlock(-0.3, 0.9, 0.0))
         && !GroundUtil.isStandableBlock(cache.getOffsetBlock(-0.3, 0.9, -0.3))
         && !GroundUtil.isStandableBlock(cache.getOffsetBlock(-0.3, 0.9, 0.3))
         && !GroundUtil.isStandableBlock(cache.getOffsetBlock(0.3, 0.9, -0.3))
         && !GroundUtil.isStandableBlock(cache.getOffsetBlock(0.3, 0.9, 0.3));
   }

   public static boolean isEnclosedInSolidBlocks(Location location) {
      BlockCache cache = new BlockCache(location);
      return GroundUtil.isSolidFullBlock(cache.getOffsetBlock(0.0, 0.0, 0.4))
         && GroundUtil.isSolidFullBlock(cache.getOffsetBlock(0.4, 0.0, 0.0))
         && GroundUtil.isSolidFullBlock(cache.getOffsetBlock(0.0, 0.0, -0.4))
         && GroundUtil.isSolidFullBlock(cache.getOffsetBlock(-0.4, 0.0, 0.0))
         && GroundUtil.isSolidFullBlock(cache.getOffsetBlock(-0.4, 0.0, -0.4))
         && GroundUtil.isSolidFullBlock(cache.getOffsetBlock(-0.4, 0.0, 0.4))
         && GroundUtil.isSolidFullBlock(cache.getOffsetBlock(0.4, 0.0, -0.4))
         && GroundUtil.isSolidFullBlock(cache.getOffsetBlock(0.4, 0.0, 0.4))
         && GroundUtil.isSolidFullBlock(cache.getOffsetBlock(0.0, 2.01, 0.4))
         && GroundUtil.isSolidFullBlock(cache.getOffsetBlock(0.4, 2.01, 0.0))
         && GroundUtil.isSolidFullBlock(cache.getOffsetBlock(0.0, 2.01, -0.4))
         && GroundUtil.isSolidFullBlock(cache.getOffsetBlock(-0.4, 2.01, 0.0))
         && GroundUtil.isSolidFullBlock(cache.getOffsetBlock(-0.4, 2.01, -0.4))
         && GroundUtil.isSolidFullBlock(cache.getOffsetBlock(-0.4, 2.01, 0.4))
         && GroundUtil.isSolidFullBlock(cache.getOffsetBlock(0.4, 2.01, -0.4))
         && GroundUtil.isSolidFullBlock(cache.getOffsetBlock(0.4, 2.01, 0.4));
   }

   @EventHandler
   public void onPlayerTeleport(PlayerTeleportEvent event) {
      if (!event.getCause().equals(TeleportCause.UNKNOWN)) {
         this.resetPlayerLocation(event.getPlayer(), event.getTo());
      }
   }

   @EventHandler
   public void onPlayerRespawn(PlayerRespawnEvent event) {
      this.resetPlayerLocation(event.getPlayer(), event.getRespawnLocation());
   }

   private void resetPlayerLocation(Player player, Location location) {
      UUID playerId = player.getUniqueId();
      this.frozenPlayers.remove(playerId);
      this.lastValidLocations.put(playerId, location);
      this.enclosedBlocks.remove(playerId);
   }

   public void clearCaches() {
      this.exemptPlayers.clear();
      this.lastValidLocations.clear();
      this.frozenPlayers.clear();
      this.enclosedBlocks.clear();
   }

   private class PacketListener extends PacketAdapter {
      PacketListener(Plugin plugin, PacketType... packetTypes) {
         super(plugin, packetTypes);
      }

      @Override
      public void onPacketReceiving(PacketEvent event) {
         UUID playerId = event.getPlayer().getUniqueId();
         if (Phase.this.frozenPlayers.containsKey(playerId) && Phase.this.lastValidLocations.get(playerId) != null) {
            event.setCancelled(true);
            long frozenAt = Phase.this.frozenPlayers.get(playerId);
            if (System.currentTimeMillis() > frozenAt + Phase.this.freezeTime) {
               Phase.this.frozenPlayers.remove(playerId);
               Phase.this.pendingUnfreezeSetbacks.add(playerId);
            }
         }
      }

      @Override
      public void onPacketSending(PacketEvent event) {
         Player player = event.getPlayer();
         UUID playerId = player.getUniqueId();
         if (Phase.this.frozenPlayers.containsKey(playerId)) {
            WrapperPlayServerPosition packet = new WrapperPlayServerPosition(event.getPacket());
            Set<PlayerTeleportFlag> flags = packet.getFlags();
            Location current = player.getLocation();
            double x = flags.contains(PlayerTeleportFlag.X) ? current.getX() + packet.getX() : packet.getX();
            double y = flags.contains(PlayerTeleportFlag.Y) ? current.getY() + packet.getY() : packet.getY();
            double z = flags.contains(PlayerTeleportFlag.Z) ? current.getZ() + packet.getZ() : packet.getZ();
            float pitch = flags.contains(PlayerTeleportFlag.Y_ROT) ? current.getPitch() + packet.getPitch() : current.getPitch();
            float yaw = flags.contains(PlayerTeleportFlag.X_ROT) ? current.getYaw() + packet.getYaw() : current.getYaw();
            Location target = new Location(player.getWorld(), x, y, z, yaw, pitch);
            Phase.this.lastValidLocations.put(playerId, target);
         }
      }
   }

   private class ViolationDecayTask implements Runnable {
      @Override
      public void run() {
         for (Player player : Bukkit.getServer().getOnlinePlayers()) {
            Phase.this.decreaseViolationLevel(player.getUniqueId(), 1);
         }
      }
   }
}
