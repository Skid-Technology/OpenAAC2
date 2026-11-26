package me.konsolas.aac.detectors.world;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.detectors.Detector;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;

public final class FastPlace extends Detector {
   private long minDelay = 200L;
   private boolean cancelPlace = true;
   private final Map<UUID, Long> lastPlaceTimes = new HashMap<>();

   public FastPlace(AAC plugin) {
      super(plugin);
      this.minDelay = this.plugin.getConfig().getLong("fastplace.min_delay", this.minDelay);
      this.cancelPlace = this.plugin.getConfig().getBoolean("fastplace.cancel_place", this.cancelPlace);
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void onBlockPlace(BlockPlaceEvent event) {
      if (event.getPlayer().getInventory().getItemInMainHand().getType() != Material.FLINT_AND_STEEL
         && event.getPlayer().getInventory().getItemInOffHand().getType() != Material.FLINT_AND_STEEL
         && event.getPlayer().getGameMode() != GameMode.CREATIVE
         && !this.plugin.checkManager.isBypassed(event.getPlayer())) {
         ItemStack boneMeal = new ItemStack(Material.INK_SACK, 1, (short)15);
         if (!event.getPlayer().getInventory().getItemInMainHand().isSimilar(boneMeal)
            && !event.getPlayer().getInventory().getItemInOffHand().isSimilar(boneMeal)) {
            UUID playerId = event.getPlayer().getUniqueId();
            if (this.lastPlaceTimes.containsKey(playerId)) {
               long now = System.currentTimeMillis();
               long lastPlaceTime = this.lastPlaceTimes.get(playerId);
               if (now - lastPlaceTime < this.minDelay) {
                  if (this.recordViolation(
                        playerId,
                        1,
                        HackType.FASTBREAK,
                        event.getPlayer().getName() + " failed FastPlace: tried to place blocks too quickly (" + (now - lastPlaceTime) + " ms)"
                     )
                     && this.cancelPlace) {
                     event.setCancelled(true);
                  }
               } else {
                  this.decreaseViolationLevel(playerId, 1);
               }
            }

            this.lastPlaceTimes.put(playerId, System.currentTimeMillis());
         }
      }
   }
}
