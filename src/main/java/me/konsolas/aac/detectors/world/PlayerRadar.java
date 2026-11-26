package me.konsolas.aac.detectors.world;

import me.konsolas.aac.AAC;
import me.konsolas.aac.detectors.Detector;
import me.konsolas.aac.detectors.MoveListener;
import me.konsolas.aac.util.blocks.BlockUtil;
import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.util.Vector;

public final class PlayerRadar extends Detector implements MoveListener {
   private double requiredDist = 15.0;
   private double maxDist = 48.0;

   public PlayerRadar(AAC plugin) {
      super(plugin);
      this.requiredDist = this.plugin.getConfig().getDouble("playerradar.required_dist");
      this.maxDist = this.plugin.getConfig().getDouble("playerradar.max_dist");
   }

   @Override
   public boolean shouldProcessMove(PlayerMoveEvent event) {
      return event.getTo().getX() != event.getFrom().getX()
         || event.getTo().getY() != event.getFrom().getY()
         || event.getTo().getZ() != event.getFrom().getZ();
   }

   @Override
   public void onPlayerMove(PlayerMoveEvent event, boolean fromOnGround, boolean toOnGround) {
      Player mover = event.getPlayer();

      for (Player other : Bukkit.getServer().getOnlinePlayers()) {
         if (other.getWorld().equals(mover.getWorld()) && !other.equals(mover)) {
            double distanceSquared = mover.getLocation().distanceSquared(other.getLocation());
            if (!(distanceSquared < this.requiredDist * this.requiredDist) && !(distanceSquared > this.maxDist * this.maxDist)) {
               Vector otherFeet = other.getLocation().toVector();
               Vector otherHead = other.getLocation().add(0.0, 1.9, 0.0).toVector();
               Vector moverFeet = mover.getLocation().toVector();
               Vector moverHead = mover.getLocation().add(0.0, 1.9, 0.0).toVector();
               int steps = (int)moverFeet.distance(otherFeet);
               Vector feetToFeetStep = moverFeet.clone().subtract(otherFeet).normalize();
               Vector feetToHeadStep = moverHead.clone().subtract(otherFeet).normalize();
               Vector headToFeetStep = moverFeet.clone().subtract(otherHead).normalize();
               Vector headToHeadStep = moverHead.clone().subtract(otherHead).normalize();
               Vector rayPos = otherFeet.clone();
               boolean visible = true;

               for (int i = 0; i < steps; i++) {
                  Block block = mover.getWorld().getBlockAt(rayPos.toLocation(mover.getWorld()));
                  if (!BlockUtil.isTransparent(block.getType())) {
                     visible = false;
                     break;
                  }

                  rayPos.add(feetToFeetStep);
               }

               rayPos = otherFeet.clone();
               if (!visible) {
                  visible = true;

                  for (int i = 0; i < steps; i++) {
                     Block block = mover.getWorld().getBlockAt(rayPos.toLocation(mover.getWorld()));
                     if (!BlockUtil.isTransparent(block.getType())) {
                        if (other.canSee(mover)) {
                           other.hidePlayer(mover);
                        }

                        if (mover.canSee(other)) {
                           mover.hidePlayer(other);
                        }

                        visible = false;
                        break;
                     }

                     rayPos.add(feetToHeadStep);
                  }
               }

               rayPos = otherHead.clone();
               if (!visible) {
                  visible = true;

                  for (int i = 0; i < steps; i++) {
                     Block block = mover.getWorld().getBlockAt(rayPos.toLocation(mover.getWorld()));
                     if (!BlockUtil.isTransparent(block.getType())) {
                        if (other.canSee(mover)) {
                           other.hidePlayer(mover);
                        }

                        if (mover.canSee(other)) {
                           mover.hidePlayer(other);
                        }

                        visible = false;
                        break;
                     }

                     rayPos.add(headToFeetStep);
                  }
               }

               rayPos = otherHead.clone();
               if (!visible) {
                  visible = true;

                  for (int i = 0; i < steps; i++) {
                     Block block = mover.getWorld().getBlockAt(rayPos.toLocation(mover.getWorld()));
                     if (!BlockUtil.isTransparent(block.getType())) {
                        if (other.canSee(mover)) {
                           other.hidePlayer(mover);
                        }

                        if (mover.canSee(other)) {
                           mover.hidePlayer(other);
                        }

                        visible = false;
                        break;
                     }

                     rayPos.add(headToHeadStep);
                  }
               }

               if (visible && !other.canSee(mover)) {
                  other.showPlayer(mover);
               }

               if (visible && !mover.canSee(other)) {
                  mover.showPlayer(other);
               }
            } else {
               if (!other.canSee(mover)) {
                  other.showPlayer(mover);
               }

               if (!mover.canSee(other)) {
                  mover.showPlayer(other);
               }
            }
         }
      }
   }

   @Override
   public void destroy() {
      super.destroy();

      for (Player viewer : Bukkit.getServer().getOnlinePlayers()) {
         for (Player target : Bukkit.getServer().getOnlinePlayers()) {
            viewer.showPlayer(target);
         }
      }
   }
}
