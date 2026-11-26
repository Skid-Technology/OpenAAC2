package me.konsolas.aac.heuristics.combat;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.PacketType.Play.Client;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketEvent;
import com.comphenix.protocol.events.PacketListener;
import com.comphenix.protocol.wrappers.EnumWrappers.EntityUseAction;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import me.konsolas.aac.AAC;
import me.konsolas.aac.heuristics.base.Heuristic;
import me.konsolas.aac.internal.packetwrapper.WrapperPlayClientUseEntity;
import net.jodah.expiringmap.ExpirationPolicy;
import net.jodah.expiringmap.ExpiringMap;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

public class AimbotHeuristic extends Heuristic {
   private final Map<UUID, AimHistory> aimHistory = new HashMap<>();
   private final PacketListener packetListener;
   private final int scoreDecayTaskId;
   private final ExpiringMap<UUID, Boolean> recentAttackPackets;
   private final Map<UUID, Float> previousPacketYaw = new HashMap<>();
   private final Map<UUID, Float> postAttackYaw = new HashMap<>();

   public AimbotHeuristic(AAC plugin) {
      super(plugin);
      this.recentAttackPackets = ExpiringMap.builder()
         .expiration(12L, TimeUnit.MILLISECONDS)
         .expirationPolicy(ExpirationPolicy.CREATED)
         .build();

      for (Player player : Bukkit.getServer().getOnlinePlayers()) {
         this.aimHistory.put(player.getUniqueId(), new AimHistory(player));
      }

      this.packetListener = new AimPacketListener(this.plugin, Client.FLYING, Client.POSITION, Client.POSITION_LOOK, Client.USE_ENTITY, Client.LOOK);
      ProtocolLibrary.getProtocolManager().addPacketListener(this.packetListener);
      this.scoreDecayTaskId = Bukkit.getServer().getScheduler().scheduleSyncRepeatingTask(this.plugin, new AimScoreDecayTask(), 50L, 73L);
   }

   @EventHandler(priority = EventPriority.LOWEST)
   public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
      try {
         if (event.getDamager().getType() == EntityType.PLAYER && !this.plugin.checkManager.isBypassed((Player) event.getDamager())) {
            AimHistory history = this.aimHistory.get(event.getDamager().getUniqueId());
            Player attacker = (Player) event.getDamager();
            double currentYaw = attacker.getEyeLocation().getYaw();
            double currentPitch = attacker.getEyeLocation().getPitch();
            double yawDelta = Math.abs(history.lastYaw - currentYaw);
            double pitchDelta = history.lastPitch - currentPitch;
            long attackInterval = System.currentTimeMillis() - history.lastAttackTime;
            if (attackInterval < 650L) {
               if (pitchDelta >= 13.0) {
                  if (attackInterval <= 510L) {
                     this.setRawScore(attacker, this.getRawScore(attacker) + 70);
                  }

                  this.setRawScore(attacker, this.getRawScore(attacker) + 101);
               } else if (pitchDelta >= 10.0) {
                  if (attackInterval <= 510L) {
                     this.setRawScore(attacker, this.getRawScore(attacker) + 55);
                  }

                  this.setRawScore(attacker, this.getRawScore(attacker) + 74);
               }

               try {
                  if (history.lastTarget != null && history.lastTarget.equals(event.getEntity())) {
                     double targetMoved = history.lastTargetLocation.distance(event.getEntity().getLocation());
                     if (targetMoved <= 0.05 && attacker.getLocation().distanceSquared(event.getEntity().getLocation()) <= 1.0) {
                        this.setRawScore(attacker, this.getRawScore(attacker) - 27);
                        return;
                     }
                  }
               } catch (Exception ex) {
                  history.lastTarget = null;
                  return;
               }

               if (yawDelta > 100.0 && yawDelta < 270.0) {
                  this.setRawScore(attacker, this.getRawScore(attacker) + 109);
                  if (attackInterval <= 510L) {
                     this.setRawScore(attacker, this.getRawScore(attacker) + 79);
                  }

                  if (yawDelta > 150.0) {
                     this.setRawScore(attacker, this.getRawScore(attacker) + 89);
                  }
               } else {
                  this.setRawScore(attacker, this.getRawScore(attacker) - 60);
               }
            }

            history.lastYaw = attacker.getLocation().getYaw();
            history.lastPitch = attacker.getLocation().getPitch();
            history.lastAttackTime = System.currentTimeMillis();
            history.lastTargetLocation = event.getEntity().getLocation();
            history.lastTarget = event.getEntity();
         }
      } catch (NullPointerException ignored) {
      }
   }

   @Override
   public void destroy() {
      super.destroy();
      ProtocolLibrary.getProtocolManager().removePacketListener(this.packetListener);
      Bukkit.getServer().getScheduler().cancelTask(this.scoreDecayTaskId);
   }

   @Override
   public int getProbability(Player player) {
      double probability = Math.pow(this.getRawScore(player), 0.9) / 400.0;
      return (int) Math.round(probability * 100.0 > 99.0 ? 99.0 : probability * 100.0);
   }

   @EventHandler(priority = EventPriority.MONITOR)
   @Override
   public void onPlayerJoin(PlayerJoinEvent event) {
      super.onPlayerJoin(event);
      this.aimHistory.put(event.getPlayer().getUniqueId(), new AimHistory(event.getPlayer()));
   }

   @EventHandler(priority = EventPriority.MONITOR)
   @Override
   public void onPlayerQuit(PlayerQuitEvent event) {
      super.onPlayerQuit(event);
      this.aimHistory.remove(event.getPlayer().getUniqueId());
   }

   @EventHandler(priority = EventPriority.MONITOR)
   @Override
   public void onPlayerKick(PlayerKickEvent event) {
      super.onPlayerKick(event);
      this.aimHistory.remove(event.getPlayer().getUniqueId());
   }

   private static final class AimHistory {
      private double lastYaw;
      private double lastPitch;
      private long lastAttackTime;
      private Location lastTargetLocation;
      private Entity lastTarget;

      private AimHistory(Player player) {
         this.lastYaw = player.getLocation().getYaw();
         this.lastPitch = player.getLocation().getPitch();
         this.lastAttackTime = System.currentTimeMillis();
         this.lastTargetLocation = null;
         this.lastTarget = null;
      }
   }

   private final class AimPacketListener extends PacketAdapter {
      private AimPacketListener(Plugin plugin, PacketType... types) {
         super(plugin, types);
      }

      @Override
      public void onPacketReceiving(PacketEvent event) {
         UUID playerId = event.getPlayer().getUniqueId();
         PacketType packetType = event.getPacketType();
         if (packetType == Client.USE_ENTITY) {
            WrapperPlayClientUseEntity wrapper = new WrapperPlayClientUseEntity(event.getPacket());
            if (wrapper.getAction() == EntityUseAction.ATTACK) {
               AimbotHeuristic.this.recentAttackPackets.put(playerId, false);
            }
         } else if (AimbotHeuristic.this.recentAttackPackets.containsKey(playerId)) {
            if (packetType != Client.POSITION && packetType != Client.FLYING) {
               AimbotHeuristic.this.postAttackYaw.put(playerId, event.getPacket().getFloat().read(0));
               AimbotHeuristic.this.recentAttackPackets.remove(playerId);
            } else {
               AimbotHeuristic.this.recentAttackPackets.remove(playerId);
            }
         } else if (AimbotHeuristic.this.postAttackYaw.containsKey(playerId)) {
            if (packetType != Client.POSITION && packetType != Client.FLYING) {
               Float previousYaw = AimbotHeuristic.this.previousPacketYaw.get(playerId);
               if (previousYaw != null) {
                  float currentYaw = event.getPacket().getFloat().read(0);
                  int diffFromPrevious = (int) Math.abs((double) currentYaw - previousYaw);
                  int diffFromPostAttack = (int) Math.abs((double) currentYaw - AimbotHeuristic.this.postAttackYaw.get(playerId));
                  if (diffFromPrevious < diffFromPostAttack - 5) {
                     AimbotHeuristic.this.setRawScore(event.getPlayer(), AimbotHeuristic.this.getRawScore(event.getPlayer()) + 91);
                  }
               }
            } else {
               AimbotHeuristic.this.setRawScore(event.getPlayer(), AimbotHeuristic.this.getRawScore(event.getPlayer()) + 49);
            }

            AimbotHeuristic.this.postAttackYaw.remove(playerId);
         } else if (packetType == Client.LOOK || packetType == Client.POSITION_LOOK) {
            float yaw = event.getPacket().getFloat().read(0);
            AimbotHeuristic.this.previousPacketYaw.put(playerId, yaw);
         }
      }
   }

   private final class AimScoreDecayTask implements Runnable {
      @Override
      public void run() {
         for (Player player : Bukkit.getServer().getOnlinePlayers()) {
            AimbotHeuristic.this.setRawScore(player, (int) (AimbotHeuristic.this.getRawScore(player) * 0.99));
         }
      }
   }
}
