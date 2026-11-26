package me.konsolas.aac.util;

import com.comphenix.protocol.wrappers.EnumWrappers.PlayerInfoAction;
import java.util.concurrent.ThreadLocalRandom;
import me.konsolas.aac.AAC;
import me.konsolas.aac.internal.packetwrapper.WrapperPlayServerNamedEntitySpawn;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

public final class CrashUtil {
   private CrashUtil() {
      throw new AssertionError();
   }

   public static void crashPlayer(Player target, CommandSender sender) {
      new Thread(new ClientCrashTask(sender, target)).start();
   }

   private static final class ClientCrashTask implements Runnable {
      private final CommandSender sender;
      private final Player target;

      private ClientCrashTask(CommandSender sender, Player target) {
         this.sender = sender;
         this.target = target;
      }

      @Override
      public void run() {
         this.sender.sendMessage(AAC.messagePrefix + "Sending 100,000 entity spawn packets to " + this.target.getName());

         for (int i = 0; i < 100000; i++) {
            PlayerIdentity identity = PlayerIdentityPool.getInstance().randomOfflineIdentity(this.target.getUniqueId());
            Vector position = this.target
               .getLocation()
               .add(
                  ThreadLocalRandom.current().nextInt(-10, 10),
                  ThreadLocalRandom.current().nextInt(-10, 10),
                  ThreadLocalRandom.current().nextInt(-10, 10)
               )
               .toVector();
            WrapperPlayServerNamedEntitySpawn spawnPacket = ForcefieldDecoyManager.createSpawnPacket(position, true, identity, this.target);
            ForcefieldDecoyManager.createPlayerInfoPacket(PlayerInfoAction.ADD_PLAYER, true, identity).sendPacket(this.target);
            spawnPacket.sendPacket(this.target);
         }

         this.sender.sendMessage(AAC.messagePrefix + "Finished sending packets. Player may still be online.");
      }
   }
}
