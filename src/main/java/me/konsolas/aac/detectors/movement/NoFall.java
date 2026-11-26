package me.konsolas.aac.detectors.movement;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.PacketType.Play.Client;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.events.PacketEvent;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.detectors.Detector;
import me.konsolas.aac.detectors.MoveListener;
import me.konsolas.aac.util.ground.GroundUtil;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.plugin.Plugin;

public final class NoFall extends Detector implements MoveListener {
   private double requiredVelocity = -0.2;
   private boolean dealDamage = true;
   private final Map<UUID, Double> highestAirY = new HashMap<>();
   private final Map<UUID, Double> pendingFallStartY = new HashMap<>();
   private final Set<UUID> stationaryGroundPlayers = new HashSet<>();
   private final Queue<PacketInfo> queuedPackets = new ConcurrentLinkedQueue<>();

   public NoFall(AAC plugin) {
      super(plugin);
      this.requiredVelocity = this.plugin.getConfig().getDouble("nofall.required_velocity", this.requiredVelocity);
      this.dealDamage = this.plugin.getConfig().getBoolean("nofall.deal_damage", this.dealDamage);
      PacketListener packetListener = new PacketListener(this.plugin, Client.POSITION, Client.POSITION_LOOK, Client.FLYING);
      this.packetListeners.add(packetListener);
      ProtocolLibrary.getProtocolManager().addPacketListener(packetListener);
   }

   @Override
   public boolean shouldProcessMove(PlayerMoveEvent event) {
      Player player = event.getPlayer();
      return player.getGameMode() != GameMode.CREATIVE
         && player.getGameMode() != GameMode.SPECTATOR
         && !player.getAllowFlight()
         && player.getVehicle() == null;
   }

   @Override
   public void updateTick(long tick) {
      while (!this.queuedPackets.isEmpty()) {
         PacketInfo packetInfo = this.queuedPackets.poll();
         Player player = packetInfo.player;
         UUID playerId = player.getUniqueId();
         boolean serverOnGround = GroundUtil.isOnGround(packetInfo.location);
         boolean clientOnGround = packetInfo.onGround;
         double velocityY = packetInfo.velocityY;
         double playerY = packetInfo.playerY;
         this.plugin.logger.logPlayerDebug(player, "(NoFall) Packet [onGround r:" + clientOnGround + "]");
         if (!serverOnGround && this.highestAirY.containsKey(playerId)) {
            double startY = this.highestAirY.get(playerId);
            if (startY - playerY > 3.0) {
               if (velocityY < this.requiredVelocity) {
                  if (clientOnGround
                     && this.recordViolation(
                        playerId,
                        1,
                        HackType.NOFALL,
                        player.getName() + " failed NoFall: Claimed to be on the ground midair"
                     )
                     && this.dealDamage) {
                     this.pendingFallStartY.put(playerId, startY);
                  }
               } else if (clientOnGround) {
                  this.pendingFallStartY.put(playerId, startY);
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
      double toY = event.getTo().getY();
      if (toOnGround && deltaY >= 0.0 && this.pendingFallStartY.containsKey(playerId)) {
         this.plugin.logger.logPlayerDebug(player, "(NoFall) " + player.getName() + " landed");
         float fallDamage = this.calculateFallDamage(this.pendingFallStartY.get(playerId), toY);
         if (fallDamage >= 1.0) {
            player.setFallDistance(fallDamage + 3.0F);
            PacketContainer flyingPacket = ProtocolLibrary.getProtocolManager().createPacket(Client.FLYING);
            flyingPacket.getBooleans().write(0, true);
            Bukkit.getServer().getScheduler().scheduleSyncDelayedTask(this.plugin, new ReplayPacketTask(event, flyingPacket), 1L);
            this.plugin.logger.log("(NoFall) Dealing " + fallDamage + " damage to " + player.getName());
            this.pendingFallStartY.remove(playerId);
            this.highestAirY.remove(playerId);
         }
      }

      if (toOnGround && deltaY == 0.0) {
         this.stationaryGroundPlayers.add(playerId);
      } else {
         this.stationaryGroundPlayers.remove(playerId);
      }

      if (!fromOnGround) {
         if (this.highestAirY.containsKey(playerId)) {
            if (toY > this.highestAirY.get(playerId)) {
               this.highestAirY.put(playerId, toY);
               this.plugin
                  .logger
                  .logPlayerDebug(player, "(NoFall) " + player.getName() + " New highestY for " + player.getName() + " [u:" + toY + "]");
            }
         } else {
            this.highestAirY.put(playerId, toY);
            this.plugin
               .logger
               .logPlayerDebug(player, "(NoFall) " + player.getName() + " created highestY for " + player.getName() + " [u:" + toY + "]");
         }
      } else {
         this.highestAirY.remove(playerId);
      }
   }

   @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
   public void onBlockBreak(BlockBreakEvent event) {
      UUID playerId = event.getPlayer().getUniqueId();
      this.highestAirY.put(playerId, event.getPlayer().getLocation().getY());
      this.pendingFallStartY.remove(playerId);
   }

   private float calculateFallDamage(double startY, double endY) {
      return (float) (startY - endY - 3.0);
   }

   public boolean hasPendingFallDamage(Player player) {
      return this.pendingFallStartY.containsKey(player.getUniqueId());
   }

   private static final class PacketInfo {
      final Location location;
      final boolean onGround;
      final double playerY;
      final double velocityY;
      final Player player;

      PacketInfo(Location location, boolean onGround, double playerY, double velocityY, Player player) {
         this.location = location;
         this.onGround = onGround;
         this.playerY = playerY;
         this.velocityY = velocityY;
         this.player = player;
      }
   }

   private class PacketListener extends PacketAdapter {
      PacketListener(Plugin plugin, PacketType... packetTypes) {
         super(plugin, packetTypes);
      }

      @Override
      public void onPacketReceiving(PacketEvent event) {
         Player player = event.getPlayer();
         if (player.getGameMode() != GameMode.CREATIVE
            && player.getGameMode() != GameMode.SPECTATOR
            && !player.getAllowFlight()
            && player.getVehicle() == null) {
            PacketContainer packet = event.getPacket();
            Location location = player.getLocation();
            if (event.getPacketType() == Client.POSITION_LOOK || event.getPacketType() == Client.POSITION) {
               location = new Location(
                  player.getWorld(),
                  packet.getDoubles().read(0),
                  packet.getDoubles().read(1),
                  packet.getDoubles().read(2)
               );
            }

            NoFall.this.queuedPackets.add(
               new PacketInfo(
                  location,
                  packet.getBooleans().read(0),
                  player.getLocation().getY(),
                  player.getVelocity().getY(),
                  player
               )
            );
            if (NoFall.this.stationaryGroundPlayers.contains(player.getUniqueId())) {
               packet.getBooleans().write(0, true);
            }
         }
      }
   }

   private class ReplayPacketTask implements Runnable {
      private final PlayerMoveEvent moveEvent;
      private final PacketContainer packet;

      ReplayPacketTask(PlayerMoveEvent moveEvent, PacketContainer packet) {
         this.moveEvent = moveEvent;
         this.packet = packet;
      }

      @Override
      public void run() {
         try {
            ProtocolLibrary.getProtocolManager().recieveClientPacket(this.moveEvent.getPlayer(), this.packet, false);
         } catch (Exception ex) {
            NoFall.this.plugin.logger.log("(NoFall) Failed to deal fall damage to player: " + ex.getMessage());
         }
      }
   }
}
