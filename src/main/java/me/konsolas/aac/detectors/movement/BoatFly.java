package me.konsolas.aac.detectors.movement;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.detectors.Detector;
import me.konsolas.aac.detectors.MoveListener;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Boat;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;

public class BoatFly extends Detector implements MoveListener {
   private double minDownwardDelta = 0.12;
   private boolean teleport = true;
   private int frictionTicks = 7;
   private final Map<UUID, Integer> airborneTicks = new HashMap<>();

   public BoatFly(AAC plugin) {
      super(plugin);
      this.minDownwardDelta = this.plugin.getConfig().getDouble("boatfly.min_downward_delta", this.minDownwardDelta);
      this.teleport = this.plugin.getConfig().getBoolean("boatfly.teleport", this.teleport);
      this.frictionTicks = this.plugin.getConfig().getInt("boatfly.friction_ticks", this.frictionTicks);
      this.scheduledTaskIds.add(Bukkit.getServer().getScheduler().scheduleSyncRepeatingTask(this.plugin, new ViolationDecayTask(), 19L, 51L));
   }

   @Override
   public void onPlayerMove(PlayerMoveEvent event, boolean fromOnGround, boolean toOnGround) {
      Player player = event.getPlayer();
      UUID playerId = player.getUniqueId();
      double deltaY = event.getTo().getY() - event.getFrom().getY();
      Boat boat = (Boat) player.getVehicle();
      if (!(deltaY > -this.minDownwardDelta) || !this.isBoatAirborne(boat)) {
         this.airborneTicks.put(playerId, 0);
      } else if (deltaY > 0.0) {
         if (this.recordViolation(
               playerId,
               3,
               HackType.BOATFLY,
               player.getName() + " failed BoatFly: ascended incorrectly on a boat (dy:" + deltaY + ")"
            )
            && this.teleport) {
            this.plugin.setbackManager.beginSetback(this, player);
            player.teleport(this.plugin.setbackManager.getSafeLocation(player), TeleportCause.UNKNOWN);
         }
      } else {
         if (this.airborneTicks.containsKey(playerId)) {
            this.airborneTicks.put(playerId, this.airborneTicks.get(playerId) + 1);
         } else {
            this.airborneTicks.put(playerId, 0);
         }

         if (this.airborneTicks.get(playerId) >= this.frictionTicks
            && this.recordViolation(
               playerId,
               3,
               HackType.BOATFLY,
               player.getName() + " failed BoatFly: moved incorrectly on a boat (dy:" + deltaY + ")"
            )
            && this.teleport) {
            this.plugin.setbackManager.beginSetback(this, player);
            player.teleport(player.getLocation().subtract(0.0, 0.6, 0.0), TeleportCause.UNKNOWN);
         }
      }
   }

   @Override
   public boolean shouldProcessMove(PlayerMoveEvent event) {
      return event.getPlayer().getVehicle() != null && event.getPlayer().getVehicle() instanceof Boat;
   }

   private boolean isBoatAirborne(Boat boat) {
      Material blockType = boat.getLocation().getBlock().getType();
      return blockType != Material.STATIONARY_WATER && blockType != Material.WATER && !boat.isOnGround();
   }

   private class ViolationDecayTask implements Runnable {
      @Override
      public void run() {
         for (Player player : Bukkit.getServer().getOnlinePlayers()) {
            BoatFly.this.decreaseViolationLevel(player.getUniqueId(), 1);
         }
      }
   }
}
