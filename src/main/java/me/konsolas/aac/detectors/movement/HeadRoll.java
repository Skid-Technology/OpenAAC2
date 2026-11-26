package me.konsolas.aac.detectors.movement;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.PacketType.Play.Client;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketEvent;
import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.detectors.Detector;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public final class HeadRoll extends Detector {
   public HeadRoll(AAC plugin) {
      super(plugin);
      PacketListener packetListener = new PacketListener(this.plugin, Client.LOOK, Client.POSITION_LOOK);
      this.packetListeners.add(packetListener);
      ProtocolLibrary.getProtocolManager().addPacketListener(packetListener);
   }

   private class PacketListener extends PacketAdapter {
      PacketListener(Plugin plugin, PacketType... packetTypes) {
         super(plugin, packetTypes);
      }

      @Override
      public void onPacketReceiving(PacketEvent event) {
         if (event.getPacketType() == Client.LOOK || event.getPacketType() == Client.POSITION_LOOK) {
            try {
               Player player = event.getPlayer();
               if (HeadRoll.this.plugin.checkManager.isBypassed(player)) {
                  return;
               }

               float pitch = event.getPacket().getFloat().read(1);
               if (pitch > 90.1F || pitch < -90.1F) {
                  event.setCancelled(true);
                  HeadRoll.this.recordViolation(
                     player.getUniqueId(),
                     1,
                     HackType.HEADROLL,
                     player.getName() + " failed HeadRoll: Moved with an illegal pitch (" + pitch + ")"
                  );
               }
            } catch (NullPointerException ignored) {
            }
         }
      }
   }
}
