package me.konsolas.aac.api;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

public final class PlayerViolationCommandEvent extends PlayerEvent implements Cancellable {
   private static final HandlerList handlers = new HandlerList();
   private boolean cancelled;
   private final HackType hackType;
   private String command;

   public PlayerViolationCommandEvent(Player player, HackType hackType, String command) {
      super(player);
      this.hackType = hackType;
      this.command = command;
   }

   public static HandlerList getHandlerList() {
      return handlers;
   }

   public String getCommand() {
      return this.command;
   }

   public void setCommand(String command) {
      this.command = command;
   }

   public HackType getHackType() {
      return this.hackType;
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
