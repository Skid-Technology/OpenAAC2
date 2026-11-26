package me.konsolas.aac.detectors.movement;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.detectors.Detector;
import me.konsolas.aac.detectors.MoveListener;
import me.konsolas.aac.util.BlockCache;
import me.konsolas.aac.util.general.ElytraUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerMoveEvent;

public final class Jesus extends Detector implements MoveListener {
   private final Map<UUID, Location> lastSampledLocations = new HashMap<>();
   private final Map<UUID, Integer> floatingTicks = new HashMap<>();
   private final Set<UUID> touchedLiquidPlayers = new HashSet<>();
   private boolean teleport = true;

   public Jesus(AAC plugin) {
      super(plugin);
      this.teleport = this.plugin.getConfig().getBoolean("jesus.teleport", this.teleport);
      this.scheduledTaskIds.add(Bukkit.getServer().getScheduler().scheduleSyncRepeatingTask(this.plugin, new SampleTask(), 20L, 100L));
   }

   public static boolean isOverLiquid(Player player) {
      BlockCache cache = new BlockCache(player.getLocation());
      return isSolidOrNonLiquid(cache.getNegativeOffsetBlock(0.0, 0.5, 0.3))
            || isSolidOrNonLiquid(cache.getNegativeOffsetBlock(0.3, 0.6, 0.0))
            || isSolidOrNonLiquid(cache.getNegativeOffsetBlock(0.0, 0.6, -0.3))
            || isSolidOrNonLiquid(cache.getNegativeOffsetBlock(-0.3, 0.6, 0.0))
            || isSolidOrNonLiquid(cache.getNegativeOffsetBlock(-0.3, 0.6, -0.3))
            || isSolidOrNonLiquid(cache.getNegativeOffsetBlock(-0.3, 0.6, 0.3))
            || isSolidOrNonLiquid(cache.getNegativeOffsetBlock(0.3, 0.6, -0.3))
            || isSolidOrNonLiquid(cache.getNegativeOffsetBlock(0.3, 0.6, 0.3))
            || isSolidOrNonLiquid(cache.getNegativeOffsetBlock(0.0, 0.0, 0.3))
            || isSolidOrNonLiquid(cache.getNegativeOffsetBlock(0.3, 0.0, 0.0))
            || isSolidOrNonLiquid(cache.getNegativeOffsetBlock(0.0, 0.0, -0.3))
            || isSolidOrNonLiquid(cache.getNegativeOffsetBlock(-0.3, 0.0, 0.0))
            || isSolidOrNonLiquid(cache.getNegativeOffsetBlock(-0.3, 0.0, -0.3))
            || isSolidOrNonLiquid(cache.getNegativeOffsetBlock(-0.3, 0.0, 0.3))
            || isSolidOrNonLiquid(cache.getNegativeOffsetBlock(0.3, 0.0, -0.3))
         ? false
         : cache.getNegativeOffsetBlock(0.0, 0.5, 0.0).isLiquid()
            || cache.getNegativeOffsetBlock(0.0, 1.5, 0.0).isLiquid()
            || cache.getOriginBlock().isLiquid();
   }

   private static boolean isSolidOrNonLiquid(Block block) {
      return !block.isLiquid() && !block.isEmpty();
   }

   @Override
   public boolean shouldProcessMove(PlayerMoveEvent event) {
      Player player = event.getPlayer();
      if (!player.isFlying() && player.getVehicle() == null) {
         for (Entity nearby : player.getNearbyEntities(2.0, 2.0, 2.0)) {
            if (nearby.getType() == EntityType.BOAT || nearby.getType() == EntityType.MINECART) {
               return false;
            }
         }

         return !ElytraUtil.isGliding(player);
      } else {
         return false;
      }
   }

   @Override
   public void onPlayerMove(PlayerMoveEvent event, boolean fromOnGround, boolean toOnGround) {
      Player player = event.getPlayer();
      UUID playerId = player.getUniqueId();
      if (isOverLiquid(player)
         && player.getLocation().add(0.0, 0.5, 0.0).getBlock().isEmpty()
         && (
            player.getLocation().subtract(0.0, 1.5, 0.0).getBlock().isLiquid()
               || player.getLocation().subtract(0.0, 0.5, 0.0).getBlock().isLiquid()
         )
         && !this.plugin.combatTracker.wasRecentlyDamaged(player)) {
         if (player.getLocation().subtract(0.0, 0.2, 0.0).getBlock().isLiquid()) {
            if (event.getTo().getY() == event.getFrom().getY()
               && this.floatingTicks.containsKey(playerId)
               && this.recordViolation(playerId, 1, HackType.JESUS, player.getName() + " failed Jesus: didn't sink in water")
               && this.teleport) {
               event.setTo(event.getFrom());
            }

            if (!this.floatingTicks.containsKey(playerId)) {
               this.floatingTicks.put(playerId, 0);
            }

            this.touchedLiquidPlayers.add(playerId);
         }

         if (this.touchedLiquidPlayers.contains(playerId)) {
            if (!this.floatingTicks.containsKey(playerId)) {
               this.floatingTicks.put(playerId, 0);
            }

            this.floatingTicks.put(playerId, this.floatingTicks.get(playerId) + 1);
            if (this.floatingTicks.get(playerId) > 20
               && this.recordViolation(playerId, 1, HackType.JESUS, player.getName() + " failed Jesus: tried to float above water")
               && this.teleport) {
               event.setTo(event.getFrom().subtract(0.0, 0.1, 0.0));
            }
         }
      } else {
         this.floatingTicks.remove(playerId);
      }
   }

   private class SampleTask implements Runnable {
      @Override
      public void run() {
         for (Player player : Bukkit.getServer().getOnlinePlayers()) {
            Jesus.this.lastSampledLocations.put(player.getUniqueId(), player.getLocation());
            Jesus.this.decreaseViolationLevel(player.getUniqueId(), 1);
         }
      }
   }
}
