package me.konsolas.aac.detectors.chat;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;
import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.detectors.Detector;
import net.jodah.expiringmap.ExpirationPolicy;
import net.jodah.expiringmap.ExpiringMap;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.AsyncPlayerChatEvent;

public final class Spam extends Detector {
   private final ConcurrentMap<UUID, Integer> messageCounts = new ConcurrentHashMap<>();
   private final ExpiringMap<UUID, String> lastMessages;
   private final ExpiringMap<String, Boolean> suspiciousMessages;
   private final ExpiringMap<UUID, Boolean> recentlyWarnedPlayers;
   private final ExpiringMap<UUID, Boolean> chatCooldowns;
   private volatile List<String> whitelist = new ArrayList<>();
   private int messageLimit = 5;
   private int chatSpeed = 10;

   public Spam(AAC plugin) {
      super(plugin);
      this.messageLimit = this.plugin.getConfig().getInt("spam.message_limit");
      this.whitelist = this.plugin.getConfig().getStringList("spam.whitelist");
      this.chatSpeed = this.plugin.getConfig().getInt("spam.chat_speed");
      Bukkit.getServer().getScheduler().scheduleSyncRepeatingTask(this.plugin, new ResetChatCountTask(), 200L, 200L);
      Bukkit.getServer().getScheduler().scheduleSyncRepeatingTask(this.plugin, new SpamViolationDecayTask(), 200L, 300L);
      this.lastMessages = ExpiringMap.builder()
         .expirationPolicy(ExpirationPolicy.CREATED)
         .expiration(10L, TimeUnit.SECONDS)
         .build();
      this.suspiciousMessages = ExpiringMap.builder()
         .expirationPolicy(ExpirationPolicy.CREATED)
         .expiration(5L, TimeUnit.SECONDS)
         .build();
      this.recentlyWarnedPlayers = ExpiringMap.builder()
         .expirationPolicy(ExpirationPolicy.CREATED)
         .expiration(10L, TimeUnit.SECONDS)
         .build();
      this.chatCooldowns = ExpiringMap.builder()
         .expirationPolicy(ExpirationPolicy.CREATED)
         .expiration(this.chatSpeed * 50L, TimeUnit.MILLISECONDS)
         .build();
   }

   @EventHandler
   public void onAsyncPlayerChat(AsyncPlayerChatEvent event) {
      if (!this.plugin.checkManager.isBypassed(event.getPlayer())) {
         Player player = event.getPlayer();
         UUID playerId = player.getUniqueId();
         if (this.chatCooldowns.containsKey(playerId)) {
            if (this.recordViolation(playerId, 5, HackType.SPAM, player.getName() + " failed Spam: tried to chat too quickly")) {
               event.setCancelled(true);
               player.sendMessage(AAC.messagePrefix + this.plugin.messages.getMessage("spam_too_fast"));
            }
         } else {
            if (this.messageCounts.containsKey(playerId)) {
               int count = this.messageCounts.get(playerId) + 1;
               this.messageCounts.put(playerId, count);
               if (count == this.messageLimit) {
                  if (this.recentlyWarnedPlayers.containsKey(playerId)) {
                     if (this.recordViolation(playerId, 6, HackType.SPAM, player.getName() + " failed Spam: sent too many messages")) {
                        player.sendMessage(AAC.messagePrefix + this.plugin.messages.getMessage("spam_slow_chat"));
                     }
                  } else if (this.recordViolation(playerId, 4, HackType.SPAM, player.getName() + " failed Spam: sent too many messages")) {
                     this.recentlyWarnedPlayers.put(playerId, true);
                     player.sendMessage(AAC.messagePrefix + this.plugin.messages.getMessage("spam_slow_chat"));
                  }

                  return;
               }
            }

            String message = event.getMessage();

            for (String allowedPhrase : this.whitelist) {
               if (isSimilarMessage(allowedPhrase, message)) {
                  return;
               }
            }

            if (this.lastMessages.containsKey(playerId) && isSimilarMessage(message, this.lastMessages.get(playerId))) {
               if (this.recentlyWarnedPlayers.containsKey(playerId)) {
                  if (this.recordViolation(playerId, 4, HackType.SPAM, player.getName() + " failed Spam: repeated last message")) {
                     player.sendMessage(AAC.messagePrefix + this.plugin.messages.getMessage("spam_repeat"));
                  }
               } else if (this.recordViolation(playerId, 2, HackType.SPAM, player.getName() + " failed Spam: repeated last message")) {
                  this.recentlyWarnedPlayers.put(playerId, true);
                  player.sendMessage(AAC.messagePrefix + this.plugin.messages.getMessage("spam_repeat"));
               }
            } else {
               for (String suspicious : this.suspiciousMessages.keySet()) {
                  if (isSimilarMessage(message, suspicious)) {
                     this.suspiciousMessages.put(message, true);
                     if (this.recentlyWarnedPlayers.containsKey(playerId)) {
                        if (this.recordViolation(
                           playerId, 3, HackType.SPAM, player.getName() + " failed Spam: tried to repeat a suspicious message (" + message + ")"
                        )) {
                           player.sendMessage(AAC.messagePrefix + this.plugin.messages.getMessage("spam_repeat_other"));
                           event.setCancelled(true);
                        }
                     } else if (this.recordViolation(
                        playerId, 2, HackType.SPAM, player.getName() + " failed Spam: tried to repeat a suspicious message (" + message + ")"
                     )) {
                        player.sendMessage(AAC.messagePrefix + this.plugin.messages.getMessage("spam_repeat_other"));
                        event.setCancelled(true);
                        this.recentlyWarnedPlayers.put(playerId, true);
                     }

                     return;
                  }
               }

               for (String previousMessage : this.lastMessages.values()) {
                  if (isSimilarMessage(message, previousMessage)) {
                     this.suspiciousMessages.put(message, true);
                  }
               }

               this.lastMessages.put(playerId, message);
               this.chatCooldowns.put(playerId, true);
            }
         }
      }
   }

   private static boolean isSimilarMessage(String first, String second) {
      if (first.equalsIgnoreCase(second)) {
         return true;
      } else if (first.length() < 3 || second.length() < 3) {
         return false;
      } else {
         String normalizedFirst = first.toLowerCase().replaceAll("[^a-z]", "");
         String normalizedSecond = second.toLowerCase().replaceAll("[^a-z]", "");
         return !normalizedFirst.isEmpty() && !normalizedSecond.isEmpty() && normalizedFirst.equals(normalizedSecond);
      }
   }

   private final class ResetChatCountTask implements Runnable {
      @Override
      public void run() {
         for (Player player : Bukkit.getServer().getOnlinePlayers()) {
            Spam.this.messageCounts.put(player.getUniqueId(), 0);
         }
      }
   }

   private final class SpamViolationDecayTask implements Runnable {
      @Override
      public void run() {
         for (Player player : Bukkit.getServer().getOnlinePlayers()) {
            Spam.this.decreaseViolationLevel(player.getUniqueId(), 1);
         }
      }
   }
}
