package me.konsolas.aac.detectors.world;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketEvent;
import com.comphenix.protocol.wrappers.EnumWrappers.EntityUseAction;
import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.detectors.Detector;
import me.konsolas.aac.internal.packetwrapper.WrapperPlayClientUseEntity;
import me.konsolas.aac.util.Ping;
import me.konsolas.aac.util.general.NumberUtil;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.plugin.Plugin;

public final class NoSwing extends Detector {
   public NoSwing(AAC plugin) {
      super(plugin);
      NoSwingPacketListener listener = new NoSwingPacketListener(this.plugin, WrapperPlayClientUseEntity.TYPE);
      this.packetListeners.add(listener);
      ProtocolLibrary.getProtocolManager().addPacketListener(listener);
   }

   @EventHandler
   public void onBlockBreak(BlockBreakEvent event) {
      if (event.getPlayer().getGameMode() != GameMode.CREATIVE && !this.plugin.checkManager.isBypassed(event.getPlayer())) {
         long breakTime = System.currentTimeMillis();
         Player player = event.getPlayer();
         this.plugin.getServer().getScheduler().scheduleSyncDelayedTask(this.plugin, new BlockSwingValidationTask(player, breakTime), 5L);
      }
   }

   private final class NoSwingPacketListener extends PacketAdapter {
      private NoSwingPacketListener(Plugin plugin, PacketType... packetTypes) {
         super(plugin, packetTypes);
      }

      @Override
      public void onPacketReceiving(PacketEvent event) {
         if (!NoSwing.this.plugin.checkManager.isBypassed(event.getPlayer())) {
            if (event.getPacketType() != WrapperPlayClientUseEntity.TYPE
               || new WrapperPlayClientUseEntity(event.getPacket()).getAction() == EntityUseAction.ATTACK) {
               long attackTime = System.currentTimeMillis();
               Player player = event.getPlayer();
               Bukkit.getServer().getScheduler().scheduleSyncDelayedTask(this.plugin, new AttackSwingValidationTask(player, attackTime), 5L);
            }
         }
      }
   }

   private final class AttackSwingValidationTask implements Runnable {
      private final Player player;
      private final long attackTime;

      private AttackSwingValidationTask(Player player, long attackTime) {
         this.player = player;
         this.attackTime = attackTime;
      }

      @Override
      public void run() {
         NoSwing.this.plugin
            .logger
            .logPlayerDebug(
               this.player,
               "(NoSwing) PlayClientUseEntity lastAnimated[e:"
                  + this.attackTime
                  + ",r:"
                  + NoSwing.this.plugin.playerStateTracker.getLastArmSwingTime(this.player)
                  + "]"
            );

         try {
            if (!NumberUtil.approximatelyEqual(
               this.attackTime, NoSwing.this.plugin.playerStateTracker.getLastArmSwingTime(this.player), 300 + Ping.getPing(this.player)
            )) {
               NoSwing.this.recordViolation(
                  this.player.getUniqueId(), 1, HackType.NOSWING, this.player.getName() + " failed NoSwing: didn't swing arm (attack)"
               );
            } else {
               NoSwing.this.decreaseViolationLevel(this.player.getUniqueId(), 2);
            }
         } catch (NullPointerException ignored) {
         }
      }
   }

   private final class BlockSwingValidationTask implements Runnable {
      private final Player player;
      private final long breakTime;

      private BlockSwingValidationTask(Player player, long breakTime) {
         this.player = player;
         this.breakTime = breakTime;
      }

      @Override
      public void run() {
         NoSwing.this.plugin
            .logger
            .logPlayerDebug(
               this.player,
               "(NoSwing) BlockBreakEvent lastAnimated[e:"
                  + this.breakTime
                  + ",r:"
                  + NoSwing.this.plugin.playerStateTracker.getLastArmSwingTime(this.player)
                  + "]"
            );

         try {
            if (!NumberUtil.approximatelyEqual(
               this.breakTime, NoSwing.this.plugin.playerStateTracker.getLastArmSwingTime(this.player), 299 + Ping.getPing(this.player)
            )) {
               NoSwing.this.recordViolation(
                  this.player.getUniqueId(), 1, HackType.NOSWING, this.player.getName() + " failed NoSwing: didn't swing arm (block break)"
               );
            } else {
               NoSwing.this.decreaseViolationLevel(this.player.getUniqueId(), 2);
            }
         } catch (NullPointerException ignored) {
         }
      }
   }
}
