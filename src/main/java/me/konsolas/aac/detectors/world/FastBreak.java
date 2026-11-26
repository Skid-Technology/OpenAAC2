package me.konsolas.aac.detectors.world;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.detectors.Detector;
import me.konsolas.aac.util.blocks.BlockUtil;
import org.bukkit.GameMode;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;

public final class FastBreak extends Detector {
   private int letTicks = 2;
   private boolean cancelBreak = true;
   private boolean checkDelay = true;
   private final Map<UUID, Long> digStartTimes = new HashMap<>();
   private final Map<UUID, Block> targetBlocks = new HashMap<>();
   private final Map<UUID, Long> lastBreakTimes = new HashMap<>();

   public FastBreak(AAC plugin) {
      super(plugin);
      this.letTicks = this.plugin.getConfig().getInt("fastbreak.let_ticks", this.letTicks);
      this.cancelBreak = this.plugin.getConfig().getBoolean("fastbreak.cancel_break", this.cancelBreak);
      this.checkDelay = this.plugin.getConfig().getBoolean("fastbreak.check_delay", this.checkDelay);
   }

   @EventHandler
   public void onPlayerInteract(PlayerInteractEvent event) {
      if (event.getAction() == Action.LEFT_CLICK_BLOCK) {
         UUID playerId = event.getPlayer().getUniqueId();
         if (event.getClickedBlock().equals(this.targetBlocks.get(playerId))) {
            long now = System.currentTimeMillis();
            long digStart = this.digStartTimes.get(playerId);
            if (now - digStart / 50L >= BlockUtil.calculateBreakTimeTicks(event.getClickedBlock().getType(), event.getPlayer())) {
               this.digStartTimes.put(playerId, System.currentTimeMillis());
            }
         } else {
            this.targetBlocks.put(playerId, event.getClickedBlock());
            this.digStartTimes.put(playerId, System.currentTimeMillis());
         }

         if (this.checkDelay && this.lastBreakTimes.containsKey(playerId) && BlockUtil.getHasteLevel(event.getPlayer()) == 0) {
            long lastBreakTime = this.lastBreakTimes.get(playerId);
            long now = System.currentTimeMillis();
            if (now - lastBreakTime < 100L
               && event.getClickedBlock() != null
               && BlockUtil.calculateBreakTimeTicks(event.getClickedBlock().getType(), event.getPlayer()) >= 1L
               && this.recordViolation(
                  playerId,
                  2,
                  HackType.FASTBREAK,
                  event.getPlayer().getName() + " failed FastBreak: interacted too quickly after breaking a block"
               )
               && this.cancelBreak) {
               event.setCancelled(true);
            }
         }
      }
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void onBlockBreak(BlockBreakEvent event) {
      if (event.getPlayer().getGameMode() != GameMode.CREATIVE && !this.plugin.checkManager.isBypassed(event.getPlayer())) {
         UUID playerId = event.getPlayer().getUniqueId();
         if (!event.getBlock().equals(this.targetBlocks.get(playerId))
            && this.recordViolation(playerId, 1, HackType.FASTBREAK, event.getPlayer().getName() + " failed FastBreak: broke the wrong block")
            && this.cancelBreak) {
            event.setCancelled(true);
         }

         if (this.digStartTimes.containsKey(playerId)) {
            long now = System.currentTimeMillis();
            long digStart = this.digStartTimes.get(playerId);
            long actualTicks = (now - digStart) / 50L;
            long expectedTicks = BlockUtil.calculateBreakTimeTicks(event.getBlock().getType(), event.getPlayer());
            if (expectedTicks == 0L) {
               return;
            }

            if (actualTicks + this.letTicks < expectedTicks) {
               if (this.recordViolation(
                     playerId,
                     1,
                     HackType.FASTBREAK,
                     event.getPlayer().getName()
                        + " failed FastBreak: tried to break blocks too quickly ("
                        + actualTicks
                        + ", expected "
                        + expectedTicks
                        + ")"
                  )
                  && this.cancelBreak) {
                  event.setCancelled(true);
               }
            } else {
               this.decreaseViolationLevel(playerId, 1);
            }
         }

         this.lastBreakTimes.put(playerId, System.currentTimeMillis());
      }
   }
}
