package me.konsolas.aac.detectors.movement;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.PacketType.Play.Client;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.events.ListenerPriority;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketEvent;
import java.util.HashSet;
import java.util.Map.Entry;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.detectors.Detector;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;

public final class BadPackets extends Detector {
   private int maxMoves = 50;
   private int cancelThreshold = 10;
   private final ConcurrentMap<UUID, Integer> movePacketCounts = new ConcurrentHashMap<>();
   private final Set<UUID> violationCooldownPlayers = new HashSet<>();

   public BadPackets(AAC plugin) {
      super(plugin);
      this.maxMoves = this.plugin.getConfig().getInt("badpackets.max_moves", this.maxMoves);
      this.cancelThreshold = this.plugin.getConfig().getInt("badpackets.cancel_threshold", this.cancelThreshold);
      this.scheduledTaskIds.add(Bukkit.getServer().getScheduler().scheduleSyncRepeatingTask(this.plugin, new SampleTask(), 3L, 3L));
      PacketListener packetListener = new PacketListener(
         this.plugin, ListenerPriority.LOWEST, Client.FLYING, Client.POSITION, Client.POSITION_LOOK, Client.LOOK
      );
      this.packetListeners.add(packetListener);
      ProtocolLibrary.getProtocolManager().addPacketListener(packetListener);
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void onJoin(PlayerJoinEvent event) {
      UUID playerId = event.getPlayer().getUniqueId();
      this.violationLevels.put(playerId, 0);
      this.movePacketCounts.put(playerId, 0);
   }

   private class PacketListener extends PacketAdapter {
      PacketListener(Plugin plugin, ListenerPriority priority, PacketType... packetTypes) {
         super(plugin, priority, packetTypes);
      }

      @Override
      public void onPacketReceiving(PacketEvent event) {
         try {
            PacketType type = event.getPacketType();
            if (type == Client.FLYING || type == Client.POSITION || type == Client.POSITION_LOOK || type == Client.LOOK) {
               Player player = event.getPlayer();
               if (BadPackets.this.plugin.checkManager.isBypassed(player)) {
                  return;
               }

               UUID playerId = player.getUniqueId();
               BadPackets.this.movePacketCounts.putIfAbsent(playerId, 0);
               int count = BadPackets.this.movePacketCounts.get(playerId) + 1;
               BadPackets.this.movePacketCounts.put(playerId, count);
               if (count > BadPackets.this.cancelThreshold) {
                  BadPackets.this.plugin
                     .logger
                     .logPlayerDebug(
                        player,
                        "(BadPackets) PacketPlayInFlying cancelled packets[m:"
                           + BadPackets.this.cancelThreshold
                           + ",r:"
                           + BadPackets.this.movePacketCounts.get(playerId)
                           + "]"
                     );
                  event.setCancelled(true);
               }
            }
         } catch (NullPointerException ignored) {
         }
      }
   }

   private class SampleTask implements Runnable {
      @Override
      public void run() {
         for (Entry<UUID, Integer> entry : BadPackets.this.movePacketCounts.entrySet()) {
            UUID playerId = entry.getKey();
            if (BadPackets.this.movePacketCounts.containsKey(playerId)) {
               Player player = Bukkit.getPlayer(playerId);
               if (player == null) {
                  BadPackets.this.movePacketCounts.remove(playerId);
               } else {
                  int packetCount = entry.getValue();
                  if (packetCount > BadPackets.this.maxMoves && !BadPackets.this.plugin.checkManager.isBypassed(player)) {
                     if (!BadPackets.this.violationCooldownPlayers.contains(playerId)) {
                        BadPackets.this.recordViolation(
                           playerId,
                           (packetCount - BadPackets.this.maxMoves) / 10,
                           HackType.BADPACKETS,
                           player.getName() + " failed BadPackets: sent " + BadPackets.this.movePacketCounts.get(playerId) + " moves in 3 ticks."
                        );
                     } else {
                        BadPackets.this.recordViolation(
                           playerId,
                           (packetCount - BadPackets.this.maxMoves) / 50,
                           HackType.BADPACKETS,
                           player.getName() + " failed BadPackets: sent " + BadPackets.this.movePacketCounts.get(playerId) + " moves in 3 ticks."
                        );
                        BadPackets.this.violationCooldownPlayers.add(playerId);
                        Bukkit.getServer()
                           .getScheduler()
                           .scheduleSyncDelayedTask(BadPackets.this.plugin, new ExpireCooldownTask(playerId), 50L);
                     }
                  } else {
                     BadPackets.this.decreaseViolationLevel(playerId, 1);
                  }

                  BadPackets.this.movePacketCounts.put(playerId, 0);
               }
            }
         }
      }
   }

   private class ExpireCooldownTask implements Runnable {
      private final UUID playerId;

      ExpireCooldownTask(UUID playerId) {
         this.playerId = playerId;
      }

      @Override
      public void run() {
         BadPackets.this.violationCooldownPlayers.remove(this.playerId);
      }
   }
}
