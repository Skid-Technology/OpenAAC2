package me.konsolas.aac.detectors;

import org.bukkit.event.player.PlayerMoveEvent;

public interface MoveListener {
   void onPlayerMove(PlayerMoveEvent event, boolean fromOnGround, boolean toOnGround);

   boolean shouldProcessMove(PlayerMoveEvent event);
}
