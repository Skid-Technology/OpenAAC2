package me.konsolas.aac.detectors.combat;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.PacketType.Play.Client;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketEvent;
import com.comphenix.protocol.wrappers.EnumWrappers.EntityUseAction;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.detectors.Detector;
import me.konsolas.aac.internal.packetwrapper.WrapperPlayClientUseEntity;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

public final class FightSpeed extends Detector {
   private int maxHitsPerSecond = 12;
   private int maxInteractPerSecond = 25;
   private boolean consistentCheck = true;
   private final Map<UUID, Integer> attackCounts = new HashMap<>();
   private final Map<UUID, Integer> interactCounts = new HashMap<>();
   private final Map<UUID, Integer> armSwingCounts = new HashMap<>();
   private final Map<UUID, Integer> previousArmSwingCounts = new HashMap<>();
   private final Map<UUID, Integer> secondPreviousArmSwingCounts = new HashMap<>();

   public FightSpeed(AAC plugin) {
      super(plugin);
      this.maxHitsPerSecond = this.plugin.getConfig().getInt("fightspeed.max_hits_per_second", this.maxHitsPerSecond);
      this.maxInteractPerSecond = this.plugin.getConfig().getInt("fightspeed.max_interact_per_second", this.maxInteractPerSecond);
      this.consistentCheck = this.plugin.getConfig().getBoolean("fightspeed.consistent_check", this.consistentCheck);
      FightSpeedPacketListener listener = new FightSpeedPacketListener(this.plugin, Client.USE_ENTITY, Client.ARM_ANIMATION);
      this.packetListeners.add(listener);
      ProtocolLibrary.getProtocolManager().addPacketListener(listener);
      Bukkit.getServer().getScheduler().scheduleSyncRepeatingTask(this.plugin, new FightSpeedViolationDecayTask(), 10L, 59L);
   }

   @Override
   public void updateTick(long tick) {
      super.updateTick(tick);
      if (tick % 20L == 0L) {
         for (Entry<UUID, Integer> entry : this.attackCounts.entrySet()) {
            UUID playerId = entry.getKey();
            int attacks = entry.getValue();
            Player player = Bukkit.getPlayer(playerId);
            if (attacks > this.maxHitsPerSecond) {
               if (attacks != 20 && attacks != 21 && attacks != 19) {
                  this.recordViolation(
                     playerId,
                     attacks - this.maxHitsPerSecond + 3,
                     HackType.FIGHTSPEED,
                     player.getName() + " failed FightSpeed: reached a CPS of " + attacks
                  );
               } else {
                  this.recordViolation(
                     playerId,
                     (attacks - this.maxHitsPerSecond + 3) * 2,
                     HackType.FIGHTSPEED,
                     player.getName() + " failed FightSpeed: reached a CPS of " + attacks
                  );
               }
            }

            this.attackCounts.put(playerId, 0);
         }

         for (Entry<UUID, Integer> entry : this.interactCounts.entrySet()) {
            UUID playerId = entry.getKey();
            int interactions = entry.getValue();
            Player player = Bukkit.getPlayer(playerId);
            if (interactions > this.maxInteractPerSecond) {
               this.recordViolation(
                  playerId,
                  interactions - this.maxHitsPerSecond + 3,
                  HackType.FIGHTSPEED,
                  player.getName() + " failed FightSpeed: interacting " + interactions + " times per second"
               );
            }

            this.interactCounts.put(playerId, 0);
         }

         for (Entry<UUID, Integer> entry : this.armSwingCounts.entrySet()) {
            UUID playerId = entry.getKey();
            int swings = entry.getValue();
            Player player = Bukkit.getPlayer(playerId);
            if (this.previousArmSwingCounts.get(playerId) != null && this.secondPreviousArmSwingCounts.get(playerId) != null) {
               int previousSwings = this.previousArmSwingCounts.get(playerId);
               int secondPreviousSwings = this.secondPreviousArmSwingCounts.get(playerId);
               if (swings < 9) {
                  this.secondPreviousArmSwingCounts.put(playerId, this.previousArmSwingCounts.get(playerId));
                  this.previousArmSwingCounts.put(playerId, swings);
                  this.armSwingCounts.put(playerId, 0);
                  continue;
               }

               if (this.consistentCheck && previousSwings == swings && swings == secondPreviousSwings) {
                  if (previousSwings != 10 && previousSwings != 20) {
                     this.recordViolation(
                        playerId, 3, HackType.FIGHTSPEED, player.getName() + " failed FightSpeed: constantly clicking at a CPS of " + swings
                     );
                  } else {
                     this.recordViolation(
                        playerId, 7, HackType.FIGHTSPEED, player.getName() + " failed FightSpeed: constantly clicking at a CPS of " + swings
                     );
                  }
               }
            }

            this.secondPreviousArmSwingCounts.put(playerId, this.previousArmSwingCounts.get(playerId));
            this.previousArmSwingCounts.put(playerId, swings);
            this.armSwingCounts.put(playerId, 0);
         }
      }
   }

   @Override
   public void onPlayerJoin(PlayerJoinEvent event) {
      super.onPlayerJoin(event);
      this.attackCounts.put(event.getPlayer().getUniqueId(), 0);
   }

   @EventHandler(priority = EventPriority.MONITOR)
   @Override
   public void onPlayerQuit(PlayerQuitEvent event) {
      super.onPlayerQuit(event);
      this.attackCounts.remove(event.getPlayer().getUniqueId());
   }

   @EventHandler(priority = EventPriority.MONITOR)
   @Override
   public void onPlayerKick(PlayerKickEvent event) {
      super.onPlayerKick(event);
      this.attackCounts.remove(event.getPlayer().getUniqueId());
   }

   private final class FightSpeedPacketListener extends PacketAdapter {
      private FightSpeedPacketListener(Plugin plugin, PacketType... packetTypes) {
         super(plugin, packetTypes);
      }

      @Override
      public void onPacketReceiving(PacketEvent event) {
         Player player = event.getPlayer();
         if (!FightSpeed.this.plugin.checkManager.isBypassed(player)) {
            UUID playerId = player.getUniqueId();
            if (event.getPacketType() == Client.USE_ENTITY) {
               if (new WrapperPlayClientUseEntity(event.getPacket()).getAction() == EntityUseAction.ATTACK) {
                  FightSpeed.this.attackCounts.put(playerId, FightSpeed.this.attackCounts.getOrDefault(playerId, 0) + 1);
               } else {
                  FightSpeed.this.interactCounts.put(playerId, FightSpeed.this.interactCounts.getOrDefault(playerId, 0) + 1);
               }
            } else if (FightSpeed.this.plugin.combatTracker.isInCombat(player)) {
               FightSpeed.this.armSwingCounts.put(playerId, FightSpeed.this.armSwingCounts.getOrDefault(playerId, 0) + 1);
            }
         }
      }
   }

   private final class FightSpeedViolationDecayTask implements Runnable {
      @Override
      public void run() {
         for (Player player : FightSpeed.this.plugin.getServer().getOnlinePlayers()) {
            FightSpeed.this.decreaseViolationLevel(player.getUniqueId(), 1);
         }
      }
   }
}
