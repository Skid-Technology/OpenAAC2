package me.konsolas.aac.detectors.combat;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.PacketType.Play.Client;
import com.comphenix.protocol.events.ListenerPriority;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketEvent;
import com.comphenix.protocol.wrappers.EnumWrappers.EntityUseAction;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.detectors.Detector;
import me.konsolas.aac.internal.packetwrapper.WrapperPlayClientUseEntity;
import me.konsolas.aac.util.ForcefieldDecoyManager;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

public final class Forcefield extends Detector {
   private static boolean sendDamageAnimation = true;
   private final Map<UUID, ForcefieldDecoyManager> playerDecoys = new HashMap<>();
   private final ConcurrentMap<UUID, Integer> weightedDecoyHitCounts = new ConcurrentHashMap<>();
   private final ConcurrentMap<UUID, Integer> decoyHitCounts = new ConcurrentHashMap<>();
   private final ConcurrentMap<UUID, Long> lastDamageAnimationTimes = new ConcurrentHashMap<>();

   public Forcefield(AAC plugin) {
      super(plugin);
      ForceFieldPacketListener listener = new ForceFieldPacketListener(
         this.plugin, ListenerPriority.LOWEST, WrapperPlayClientUseEntity.TYPE, Client.ARM_ANIMATION
      );
      this.packetListeners.add(listener);
      ProtocolLibrary.getProtocolManager().addPacketListener(listener);
      this.scheduledTaskIds.add(Bukkit.getServer().getScheduler().scheduleSyncRepeatingTask(this.plugin, new ForceFieldSampleTask(), 35L, 36L));
      this.scheduledTaskIds.add(Bukkit.getServer().getScheduler().scheduleSyncRepeatingTask(this.plugin, new ForceFieldDecoyUpdateTask(), 30L, 602L));
      ForcefieldDecoyManager.loadConfig(this.plugin);
      sendDamageAnimation = this.plugin.getConfig().getBoolean("forcefield.magic.send_damaged_animation");
   }

   public ForcefieldDecoyManager removeDecoys(UUID playerId) {
      return this.playerDecoys.containsKey(playerId) ? this.playerDecoys.remove(playerId) : null;
   }

   @Override
   public void destroy() {
      super.destroy();

      for (Player player : Bukkit.getServer().getOnlinePlayers()) {
         ForcefieldDecoyManager decoys = this.removeDecoys(player.getUniqueId());
         if (decoys != null) {
            decoys.destroy();
         }
      }
   }

   private void spawnDecoys(Player player) {
      ForcefieldDecoyManager decoys = new ForcefieldDecoyManager(this.plugin, player, this);
      this.playerDecoys.put(player.getUniqueId(), decoys);
      decoys.spawn();
   }

   @EventHandler
   @Override
   public void onPlayerQuit(PlayerQuitEvent event) {
      super.onPlayerQuit(event);
      ForcefieldDecoyManager decoys = this.removeDecoys(event.getPlayer().getUniqueId());
      if (decoys != null) {
         decoys.destroy();
      }
   }

   @EventHandler
   @Override
   public void onPlayerKick(PlayerKickEvent event) {
      super.onPlayerKick(event);
      ForcefieldDecoyManager decoys = this.removeDecoys(event.getPlayer().getUniqueId());
      if (decoys != null) {
         decoys.destroy();
      }
   }

   private final class ForceFieldPacketListener extends PacketAdapter {
      private ForceFieldPacketListener(Plugin plugin, ListenerPriority listenerPriority, PacketType... packetTypes) {
         super(plugin, listenerPriority, packetTypes);
      }

      @Override
      public void onPacketReceiving(PacketEvent event) {
         if (event.getPacketType() == WrapperPlayClientUseEntity.TYPE) {
            WrapperPlayClientUseEntity packet = new WrapperPlayClientUseEntity(event.getPacket());
            int targetId = packet.getTargetID();
            Player player = event.getPlayer();
            UUID playerId = player.getUniqueId();
            if (Forcefield.this.playerDecoys.containsKey(playerId) && packet.getAction().equals(EntityUseAction.ATTACK)) {
               ForcefieldDecoyManager decoys = Forcefield.this.playerDecoys.get(playerId);
               if (decoys.isSideDecoyId(targetId)) {
                  Forcefield.this.weightedDecoyHitCounts.putIfAbsent(playerId, 0);
                  Forcefield.this.weightedDecoyHitCounts.put(playerId, Forcefield.this.weightedDecoyHitCounts.get(playerId) + 1);
                  Forcefield.this.decoyHitCounts.putIfAbsent(playerId, 0);
                  Forcefield.this.decoyHitCounts.put(playerId, Forcefield.this.decoyHitCounts.get(playerId) + 1);
                  event.setCancelled(true);
               } else if (decoys.isHeadDecoyId(targetId)) {
                  Forcefield.this.weightedDecoyHitCounts.putIfAbsent(playerId, 0);
                  Forcefield.this.weightedDecoyHitCounts.put(playerId, Forcefield.this.weightedDecoyHitCounts.get(playerId) + 2);
                  Forcefield.this.decoyHitCounts.putIfAbsent(playerId, 0);
                  Forcefield.this.decoyHitCounts.put(playerId, Forcefield.this.decoyHitCounts.get(playerId) + 1);
                  event.setCancelled(true);
                  if (Forcefield.sendDamageAnimation) {
                     if (Forcefield.this.lastDamageAnimationTimes.containsKey(playerId)) {
                        if (System.currentTimeMillis() - 500L > Forcefield.this.lastDamageAnimationTimes.get(playerId)) {
                           ForcefieldDecoyManager.createDamageStatusPacket(targetId).sendPacket(player);
                           Forcefield.this.lastDamageAnimationTimes.put(playerId, System.currentTimeMillis());
                        }
                     } else {
                        Forcefield.this.lastDamageAnimationTimes.put(playerId, System.currentTimeMillis());
                     }
                  }
               }
            }
         }
      }
   }

   private final class ForceFieldSampleTask implements Runnable {
      @Override
      public void run() {
         for (Player player : Bukkit.getServer().getOnlinePlayers()) {
            if (!Forcefield.this.plugin.checkManager.isBypassed(player) && !player.getGameMode().equals(GameMode.SPECTATOR)) {
               UUID playerId = player.getUniqueId();
               if (Forcefield.this.weightedDecoyHitCounts.containsKey(playerId)) {
                  int weightedHits = Forcefield.this.weightedDecoyHitCounts.get(playerId);
                  if (weightedHits > 4) {
                     Forcefield.this.recordViolation(
                        playerId,
                        (weightedHits - 2) * 2,
                        HackType.FORCEFIELD,
                        player.getName() + " failed Forcefield: hit " + Forcefield.this.decoyHitCounts.get(playerId) + " players when tested"
                     );
                  }
               }

               Forcefield.this.weightedDecoyHitCounts.put(playerId, 0);
               Forcefield.this.decoyHitCounts.put(playerId, 0);
               Forcefield.this.decreaseViolationLevel(playerId, 2);
            }
         }
      }
   }

   private final class ForceFieldDecoyUpdateTask implements Runnable {
      @Override
      public void run() {
         for (Player player : Bukkit.getServer().getOnlinePlayers()) {
            if (!Forcefield.this.plugin.checkManager.isBypassed(player) && !player.getGameMode().equals(GameMode.SPECTATOR)) {
               Forcefield.this.spawnDecoys(player);
            }
         }
      }
   }
}
