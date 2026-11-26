package me.konsolas.aac.util;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import me.konsolas.aac.AAC;
import me.konsolas.aac.util.general.RandomPlayerNameGenerator;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

public class PlayerIdentityPool {
   private static final PlayerIdentityPool instance = new PlayerIdentityPool();
   private final List<PlayerIdentity> identities = new ArrayList<>();

   private PlayerIdentityPool() {
      int count = 0;

      for (OfflinePlayer offlinePlayer : Bukkit.getServer().getOfflinePlayers()) {
         this.identities.add(new PlayerIdentity(offlinePlayer.getUniqueId(), offlinePlayer.getName()));
         if (count++ > 500) {
            break;
         }
      }
   }

   public static PlayerIdentityPool getInstance() {
      return instance;
   }

   public PlayerIdentity randomIdentity() {
      return !this.identities.isEmpty()
         ? this.identities.get(AAC.random.nextInt(this.identities.size()))
         : new PlayerIdentity(UUID.randomUUID(), RandomPlayerNameGenerator.generateName());
   }

   public PlayerIdentity randomOfflineIdentity(UUID excludeId) {
      if (!this.identities.isEmpty()) {
         boolean offline = true;

         for (int attempt = 0; attempt < 5; attempt++) {
            PlayerIdentity candidate = this.identities.get(AAC.random.nextInt(this.identities.size()));

            for (Player onlinePlayer : Bukkit.getServer().getOnlinePlayers()) {
               if (onlinePlayer.getUniqueId().equals(candidate.getUniqueId())) {
                  offline = false;
               }
            }

            if (offline) {
               return candidate;
            }

            offline = true;
         }
      }

      return new PlayerIdentity(UUID.randomUUID(), RandomPlayerNameGenerator.generateName());
   }

   public PlayerIdentity randomOnlineIdentity(UUID excludeId) {
      for (int attempt = 0; attempt < 5; attempt++) {
         int targetIndex = AAC.random.nextInt(Bukkit.getServer().getOnlinePlayers().size());
         Player selected = Bukkit.getPlayer(excludeId);
         int currentIndex = 0;

         for (Player onlinePlayer : Bukkit.getServer().getOnlinePlayers()) {
            if (currentIndex == targetIndex) {
               selected = onlinePlayer;
            }

            currentIndex++;
         }

         if (!selected.getUniqueId().equals(excludeId)) {
            return new PlayerIdentity(selected.getUniqueId(), selected.getName());
         }
      }

      return null;
   }

   public PlayerIdentity createRandomIdentity() {
      return new PlayerIdentity(UUID.randomUUID(), RandomPlayerNameGenerator.generateName());
   }
}
