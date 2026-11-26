package me.konsolas.aac.util;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.util.Vector;

public class KnockbackDistanceTracker {
   public static final double MAX_REBOUND_THRESHOLD = 1.2;
   private final Location startLocation;
   private final Vector initialVelocity;
   private final double initialDistance;
   private double previousDistance;
   private double maxDistance;
   private int retreatTicks;
   private boolean retreating;
   private boolean finished;
   private final boolean exempt;
   private int taskId;

   public KnockbackDistanceTracker(Entity attacker, Entity defender, boolean exempt) {
      if (!attacker.getWorld().equals(defender.getWorld())) {
         throw new IllegalStateException("Attacker and defender are in different worlds");
      }

      this.startLocation = attacker.getLocation();
      this.initialDistance = Math.sqrt(
         Math.pow(attacker.getLocation().getX() - defender.getLocation().getX(), 2.0)
            + Math.pow(attacker.getLocation().getZ() - defender.getLocation().getZ(), 2.0)
      );
      this.initialVelocity = defender.getVelocity();
      this.maxDistance = this.initialDistance;
      this.retreatTicks = 0;
      this.retreating = false;
      this.exempt = exempt;
   }

   public Location getStartLocation() {
      return this.startLocation;
   }

   public double getMaxDistance() {
      return this.maxDistance;
   }

   public void setTaskId(int taskId) {
      this.taskId = taskId;
   }

   public void cancelTask() {
      Bukkit.getServer().getScheduler().cancelTask(this.taskId);
   }

   public void updateLocation(Location location) {
      double distance = Math.sqrt(
         Math.pow(this.startLocation.getX() - location.getX(), 2.0)
            + Math.pow(this.startLocation.getZ() - location.getZ(), 2.0)
      );
      if (distance > this.maxDistance) {
         this.maxDistance = distance;
      }

      if (distance < this.previousDistance && distance < MAX_REBOUND_THRESHOLD) {
         this.finished = true;
      }

      boolean approaching = distance < this.previousDistance;
      this.updateDirection(approaching);
      this.previousDistance = distance;
   }

   private void updateDirection(boolean approaching) {
      if (!this.finished) {
         if (approaching) {
            if (this.retreating) {
               this.finished = true;
            }
         } else if (this.retreating) {
            this.retreatTicks++;
         } else {
            this.retreating = true;
         }
      }
   }

   public int getRetreatTicks() {
      return this.retreatTicks;
   }

   public double getInitialDistance() {
      return this.initialDistance;
   }

   public Vector getInitialVelocity() {
      return this.initialVelocity;
   }

   public boolean isExempt() {
      return this.exempt;
   }
}
