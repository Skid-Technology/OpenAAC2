package me.konsolas.aac.api;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

public final class PlayerViolationEvent extends PlayerEvent implements Cancellable {
   private static final HandlerList handlers = new HandlerList();
   private boolean cancelled;
   private final HackType hackType;
   private final int violations;
   private final String message;

   public PlayerViolationEvent(Player player, HackType hackType, int violations, String message) {
      super(player);
      this.hackType = hackType;
      this.violations = violations;
      this.message = message;
   }

   public static HandlerList getHandlerList() {
      return handlers;
   }

   public int getViolations() {
      return this.violations;
   }

   public HackType getHackType() {
      return this.hackType;
   }

   public String getMessage() {
      return this.message;
   }

   @Override
   public boolean isCancelled() {
      return this.cancelled;
   }

   @Override
   public void setCancelled(boolean cancelled) {
      this.cancelled = cancelled;
   }

   @Override
   public HandlerList getHandlers() {
      return handlers;
   }
}
