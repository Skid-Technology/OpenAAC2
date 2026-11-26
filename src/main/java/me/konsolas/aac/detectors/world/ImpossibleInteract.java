package me.konsolas.aac.detectors.world;

import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.detectors.Detector;
import me.konsolas.aac.util.blocks.BlockUtil;
import me.konsolas.aac.util.ground.GroundUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.DoubleChest;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Minecart;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.util.BlockIterator;

public class ImpossibleInteract extends Detector {
   private boolean cancelLiquids = true;
   private boolean cancelGhosthand = true;

   public ImpossibleInteract(AAC plugin) {
      super(plugin);
      this.cancelLiquids = this.plugin.getConfig().getBoolean("impossibleinteract.cancel_liquids", this.cancelLiquids);
      this.cancelGhosthand = this.plugin.getConfig().getBoolean("impossibleinteract.cancel_ghosthand", this.cancelGhosthand);
   }

   @EventHandler
   public void onPlayerInteract(PlayerInteractEvent event) {
      if (event.getClickedBlock() != null && event.getClickedBlock().getType() != Material.AIR) {
         if (event.getAction() == Action.LEFT_CLICK_BLOCK || event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            if (this.plugin.checkManager.isBypassed(event.getPlayer())) {
               return;
            }

            if (this.cancelGhosthand) {
               if (BlockUtil.calculateBreakTimeTicks(event.getClickedBlock().getType(), event.getPlayer()) < 2L) {
                  return;
               }

               BlockIterator raycast;
               try {
                  raycast = new BlockIterator(event.getPlayer(), 7);
               } catch (IllegalStateException ex) {
                  return;
               }

               boolean clearLineOfSight = true;
               boolean reachedTarget = false;

               while (raycast.hasNext()) {
                  Block block = raycast.next();
                  if (block.equals(event.getClickedBlock())) {
                     reachedTarget = true;
                  }

                  if (GroundUtil.isSolidFullBlock(block) && !reachedTarget) {
                     clearLineOfSight = false;
                  }
               }

               if (!clearLineOfSight && reachedTarget) {
                  Bukkit.getServer().getScheduler().scheduleSyncDelayedTask(this.plugin, new InteractionOcclusionTask(event));
               }
            }
         }

         this.decreaseViolationLevel(event.getPlayer().getUniqueId(), 1);
      }
   }

   @EventHandler
   public void onBlockBreak(BlockBreakEvent event) {
      if (event.getBlock() != null && event.getBlock().getType() != Material.AIR && !this.plugin.checkManager.isBypassed(event.getPlayer())) {
         if (BlockUtil.calculateBreakTimeTicks(event.getBlock().getType(), event.getPlayer()) > 2L) {
            if (this.cancelGhosthand) {
               BlockIterator raycast;
               try {
                  raycast = new BlockIterator(event.getPlayer(), 6);
               } catch (IllegalStateException ex) {
                  return;
               }

               boolean reachedTarget = false;

               while (raycast.hasNext()) {
                  Block block = raycast.next();
                  if (block.equals(event.getBlock())) {
                     reachedTarget = true;
                     break;
                  }

                  if (GroundUtil.isSolidFullBlock(block)) {
                     break;
                  }
               }

               if (!reachedTarget
                  && this.recordViolation(
                     event.getPlayer().getUniqueId(),
                     2,
                     HackType.IMPOSSIBLEINTERACT,
                     event.getPlayer().getName() + " failed ImpossibleInteract: broke through a block (GhostHand)"
                  )) {
                  event.setCancelled(true);
               }
            }

            this.decreaseViolationLevel(event.getPlayer().getUniqueId(), 1);
         }
      }
   }

   @EventHandler
   public void onBlockPlace(BlockPlaceEvent event) {
      if (!this.plugin.checkManager.isBypassed(event.getPlayer())) {
         Material againstType = event.getBlockAgainst().getType();
         if ((againstType == Material.LAVA || againstType == Material.WATER || againstType == Material.STATIONARY_LAVA || againstType == Material.STATIONARY_WATER)
            && this.cancelLiquids
            && event.getBlockPlaced().getType() != Material.WATER_LILY
            && this.recordViolation(
               event.getPlayer().getUniqueId(),
               2,
               HackType.IMPOSSIBLEINTERACT,
               event.getPlayer().getName() + " failed ImpossibleInteract: Interacted with a liquid"
            )) {
            event.setCancelled(true);
         }

         if (this.cancelGhosthand) {
            BlockIterator raycast;
            try {
               raycast = new BlockIterator(event.getPlayer(), 7);
            } catch (IllegalStateException ex) {
               return;
            }

            boolean clearLineOfSight = true;
            boolean reachedTarget = false;

            while (raycast.hasNext()) {
               Block block = raycast.next();
               if (block.equals(event.getBlockAgainst())) {
                  reachedTarget = true;
               }

               if (GroundUtil.isSolidFullBlock(block) && !block.equals(event.getBlock()) && !reachedTarget) {
                  clearLineOfSight = false;
               }
            }

            if (!clearLineOfSight) {
               event.setCancelled(true);
            }
         }
      }
   }

   @EventHandler
   public void onInventoryOpen(InventoryOpenEvent event) {
      if (this.cancelGhosthand) {
         try {
            if (this.plugin.checkManager.isBypassed((Player)event.getPlayer())) {
               return;
            }

            if (event.getInventory() != null && event.getInventory().getHolder() != null) {
               if (!(event.getInventory().getHolder() instanceof Minecart) && !(event.getInventory().getHolder() instanceof LivingEntity)) {
                  if (event.getInventory().getHolder() instanceof DoubleChest) {
                     DoubleChest doubleChest = (DoubleChest)event.getInventory().getHolder();

                     BlockIterator raycast;
                     try {
                        raycast = new BlockIterator(event.getPlayer(), 7);
                     } catch (IllegalStateException ex) {
                        return;
                     }

                     boolean clearLineOfSight = true;
                     boolean reachedTarget = false;

                     while (raycast.hasNext()) {
                        Block block = raycast.next();
                        if (block.equals(((BlockState)doubleChest.getLeftSide()).getBlock())
                           || block.equals(((BlockState)doubleChest.getRightSide()).getBlock())) {
                           reachedTarget = true;
                        }

                        if (GroundUtil.isSolidFullBlock(block) && !reachedTarget) {
                           clearLineOfSight = false;
                        }
                     }

                     if (!clearLineOfSight
                        && this.recordViolation(
                           event.getPlayer().getUniqueId(),
                           2,
                           HackType.IMPOSSIBLEINTERACT,
                           event.getPlayer().getName() + " failed ImpossibleInteract: interacted through a block (GhostHand)"
                        )) {
                        event.setCancelled(true);
                        return;
                     }
                  } else {
                     Block containerBlock;
                     try {
                        containerBlock = ((BlockState)event.getInventory().getHolder()).getBlock();
                     } catch (Exception ex) {
                        return;
                     }

                     BlockIterator raycast;
                     try {
                        raycast = new BlockIterator(event.getPlayer(), 7);
                     } catch (IllegalStateException ex) {
                        return;
                     }

                     boolean clearLineOfSight = true;
                     boolean reachedTarget = false;

                     while (raycast.hasNext()) {
                        Block block = raycast.next();
                        if (block.equals(containerBlock)) {
                           reachedTarget = true;
                        }

                        if (GroundUtil.isSolidFullBlock(block) && !reachedTarget) {
                           clearLineOfSight = false;
                        }
                     }

                     if (!clearLineOfSight
                        && this.recordViolation(
                           event.getPlayer().getUniqueId(),
                           2,
                           HackType.IMPOSSIBLEINTERACT,
                           event.getPlayer().getName() + " failed ImpossibleInteract: interacted through a block (GhostHand)"
                        )) {
                        event.setCancelled(true);
                        return;
                     }
                  }
               }
            }
         } catch (ClassCastException ignored) {
         }
      }
   }

   private final class InteractionOcclusionTask implements Runnable {
      private final PlayerInteractEvent interactEvent;

      private InteractionOcclusionTask(PlayerInteractEvent interactEvent) {
         this.interactEvent = interactEvent;
      }

      @Override
      public void run() {
         BlockIterator raycast;
         try {
            raycast = new BlockIterator(this.interactEvent.getPlayer(), 7);
         } catch (IllegalStateException ex) {
            return;
         }

         boolean clearLineOfSight = true;
         boolean reachedTarget = false;

         while (raycast.hasNext()) {
            Block block = raycast.next();
            if (block.equals(this.interactEvent.getClickedBlock())) {
               reachedTarget = true;
            }

            if (GroundUtil.isSolidFullBlock(block) && !reachedTarget) {
               clearLineOfSight = false;
            }
         }

         if (!clearLineOfSight
            && reachedTarget
            && ImpossibleInteract.this.recordViolation(
               this.interactEvent.getPlayer().getUniqueId(),
               2,
               HackType.IMPOSSIBLEINTERACT,
               this.interactEvent.getPlayer().getName() + " failed ImpossibleInteract: interacted through a block (GhostHand)"
            )) {
            this.interactEvent.getPlayer().closeInventory();
         }
      }
   }
}
