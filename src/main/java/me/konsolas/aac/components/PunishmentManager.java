package me.konsolas.aac.components;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import me.konsolas.aac.AAC;
import me.konsolas.aac.api.HackType;
import me.konsolas.aac.api.PlayerViolationCommandEvent;
import me.konsolas.aac.internal.Destroyable;
import me.konsolas.aac.util.Ping;
import me.konsolas.aac.util.TPS;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.player.PlayerLoginEvent.Result;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

public class PunishmentManager implements Listener, Destroyable {
   public Map<UUID, Integer> kickCounts = new HashMap<>();
   private final AAC plugin;
   private final BukkitTask thresholdTask;
   private int banThreshold = 5;
   private int quitGraceTicks = 200;
   private final List<UUID> recentlyQuitPlayers = new ArrayList<>();
   private final Map<String, UUID> bannedPlayers = new HashMap<>();
   private final Map<HackType, List<ViolationCommandThreshold>> commandThresholds = new HashMap<>();
   private FileConfiguration banConfig = null;
   private File banConfigFile = null;

   public PunishmentManager(AAC plugin) {
      this.plugin = plugin;
      this.banThreshold = this.plugin.getConfig().getInt("ban_threshold", this.banThreshold);
      this.quitGraceTicks = this.plugin.getConfig().getInt("kick_ticks", this.quitGraceTicks);
      this.saveDefaultBanConfig();

      for (String entry : this.getBanConfig().getStringList("banned")) {
         String[] parts = entry.split(":");
         this.bannedPlayers.put(parts[0], UUID.fromString(parts[1]));
      }

      for (HackType hackType : HackType.values()) {
         List<ViolationCommandThreshold> thresholds = new ArrayList<>();
         ConfigurationSection section = this.plugin.getConfig().getConfigurationSection(hackType.getName() + ".thresholds");
         if (section == null) {
            this.plugin.getLogger().warning("(Punisher) WARN: Failed to get thresholds for check " + hackType);
         } else {
            for (String key : section.getKeys(false)) {
               Object value = section.get(key);

               int thresholdLevel;
               try {
                  thresholdLevel = Integer.parseInt(key);
               } catch (NumberFormatException ex) {
                  this.plugin.getLogger().warning("(Punisher) WARN: Failed to parse integer threshold: " + ex.getMessage());
                  continue;
               }

               if (value instanceof String) {
                  thresholds.add(new ViolationCommandThreshold(thresholdLevel, section.getString(key)));
               } else {
                  List<String> commands = section.getStringList(key);
                  if (!commands.isEmpty()) {
                     for (String command : commands) {
                        thresholds.add(new ViolationCommandThreshold(thresholdLevel, command));
                     }
                  } else {
                     this.plugin.getLogger().warning("(Punisher) WARN: Failed to get multiple commands for check " + hackType + ", threshold " + thresholdLevel);
                  }
               }
            }

            this.commandThresholds.put(hackType, thresholds);
         }
      }

      this.thresholdTask = Bukkit.getServer().getScheduler().runTaskTimerAsynchronously(this.plugin, new ViolationThresholdScanTask(), 20L, 17L);
   }

   public void saveBannedPlayers() {
      List<String> serialized = new ArrayList<>();

      for (UUID playerId : this.bannedPlayers.values()) {
         serialized.add(Bukkit.getOfflinePlayer(playerId).getName() + ":" + playerId);
      }

      this.getBanConfig().set("banned", serialized);
      this.saveBanConfig();
   }

   public void recordKick(Player player) {
      UUID playerId = player.getUniqueId();
      if (this.kickCounts.containsKey(playerId)) {
         this.kickCounts.put(playerId, this.kickCounts.get(playerId) + 1);
      } else {
         this.kickCounts.put(playerId, 1);
      }

      if (this.kickCounts.get(playerId) > this.banThreshold && this.banThreshold != -1) {
         this.kickCounts.remove(playerId);

         for (String command : this.plugin.getConfig().getString("ban_command").split(";")) {
            Bukkit.getServer().dispatchCommand(Bukkit.getConsoleSender(), this.formatCommand(command, player));
         }
      }
   }

   public void banPlayer(Player player) {
      this.plugin.logger.log(player.getName() + " has been banned for hacking. (" + player.getUniqueId() + ")");
      this.bannedPlayers.put(player.getName(), player.getUniqueId());
      this.kickCounts.remove(player.getUniqueId());
   }

   private String formatCommand(String command, Player player) {
      command = command.replace("{player}", player.getName());
      command = command.replace("{ping}", Ping.getPing(player) + "");
      return command.replace("{tps}", Math.round(TPS.getTps() * 100.0) / 100.0 + "");
   }

   @EventHandler
   public void onPlayerQuit(PlayerQuitEvent event) {
      UUID playerId = event.getPlayer().getUniqueId();
      this.recentlyQuitPlayers.add(playerId);
      Bukkit.getServer().getScheduler().scheduleSyncDelayedTask(this.plugin, new ExpireQuitGraceTask(playerId), this.quitGraceTicks);
   }

   @EventHandler
   public void onPlayerLogin(PlayerLoginEvent event) {
      if (!event.getPlayer().hasPermission("AAC.bypass")) {
         UUID playerId = event.getPlayer().getUniqueId();
         if (this.recentlyQuitPlayers.contains(playerId)) {
            event.disallow(Result.KICK_OTHER, AAC.messagePrefix + this.plugin.messages.getMessage("relog_message"));
         }

         if (!this.kickCounts.containsKey(playerId)) {
            this.kickCounts.put(playerId, 0);
         }

         if (this.bannedPlayers.values().contains(playerId)) {
            event.disallow(Result.KICK_BANNED, AAC.messagePrefix + this.plugin.messages.getMessage("ban_message"));
         }
      }
   }

   public boolean isBanned(String playerName) {
      return this.bannedPlayers.containsKey(playerName);
   }

   public void unbanPlayer(String playerName) {
      this.kickCounts.put(this.bannedPlayers.get(playerName), 0);
      this.bannedPlayers.remove(playerName);
   }

   public FileConfiguration getBanConfig() {
      if (this.banConfig == null) {
         this.reloadBanConfig();
      }

      return this.banConfig;
   }

   public void reloadBanConfig() {
      if (this.banConfigFile == null) {
         this.banConfigFile = new File(this.plugin.getDataFolder(), "banned.yml");
      }

      this.banConfig = YamlConfiguration.loadConfiguration(this.banConfigFile);
      InputStream defaultStream = this.plugin.getResource("banned.yml");
      if (defaultStream != null) {
         InputStreamReader reader = new InputStreamReader(defaultStream, StandardCharsets.UTF_8);
         YamlConfiguration defaultConfig = YamlConfiguration.loadConfiguration(reader);
         this.banConfig.setDefaults(defaultConfig);
      }
   }

   public void saveDefaultBanConfig() {
      if (this.banConfigFile == null) {
         this.banConfigFile = new File(this.plugin.getDataFolder(), "banned.yml");
      }

      if (!this.banConfigFile.exists()) {
         this.plugin.saveResource("banned.yml", false);
      }
   }

   public void saveBanConfig() {
      if (this.banConfig != null && this.banConfigFile != null) {
         try {
            this.getBanConfig().save(this.banConfigFile);
         } catch (IOException ex) {
            this.plugin.getLogger().log(Level.SEVERE, "Could not save config to " + this.banConfigFile, ex);
         }
      }
   }

   @Override
   public void destroy() {
      this.thresholdTask.cancel();
      this.saveBanConfig();
   }

   private final class ViolationCommandThreshold {
      private final int violationThreshold;
      private final String commandTemplate;
      private final Map<UUID, Boolean> armedPlayers = new HashMap<>();

      private ViolationCommandThreshold(int violationThreshold, String commandTemplate) {
         this.violationThreshold = violationThreshold;
         this.commandTemplate = commandTemplate;
      }

      private void execute(Player player, HackType hackType) {
         PlayerViolationCommandEvent event = new PlayerViolationCommandEvent(player, hackType, this.commandTemplate);
         Bukkit.getServer().getPluginManager().callEvent(event);
         if (!event.isCancelled()) {
            Bukkit.getServer().dispatchCommand(Bukkit.getConsoleSender(), PunishmentManager.this.formatCommand(event.getCommand(), player));
         }
      }

      private boolean shouldTrigger(Player player, int violationLevel) {
         UUID playerId = player.getUniqueId();
         if (!this.armedPlayers.containsKey(playerId)) {
            this.armedPlayers.put(playerId, true);
         }

         if (this.armedPlayers.get(playerId)) {
            if (violationLevel > this.violationThreshold) {
               this.armedPlayers.put(playerId, false);
               return true;
            }
         } else if (violationLevel < this.violationThreshold) {
            this.armedPlayers.put(playerId, true);
         }

         return false;
      }

      private String getCommandTemplate() {
         return this.commandTemplate;
      }
   }

   private final class ViolationThresholdScanTask implements Runnable {
      @Override
      public void run() {
         for (Player player : Bukkit.getServer().getOnlinePlayers()) {
            for (HackType hackType : HackType.values()) {
               if (PunishmentManager.this.plugin.checkManager.isCheckEnabled(hackType)) {
                  int violationLevel = PunishmentManager.this.plugin.checkManager.getCheck(hackType).getViolationLevel(player);
                  List<ViolationCommandThreshold> thresholds = PunishmentManager.this.commandThresholds.get(hackType);
                  if (thresholds != null) {
                     for (ViolationCommandThreshold threshold : thresholds) {
                        if (threshold.shouldTrigger(player, violationLevel)) {
                           Bukkit.getServer()
                              .getScheduler()
                              .scheduleSyncDelayedTask(PunishmentManager.this.plugin, new ExecuteViolationCommandTask(hackType, threshold, player));
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private final class ExecuteViolationCommandTask implements Runnable {
      private final HackType hackType;
      private final ViolationCommandThreshold threshold;
      private final Player player;

      private ExecuteViolationCommandTask(HackType hackType, ViolationCommandThreshold threshold, Player player) {
         this.hackType = hackType;
         this.threshold = threshold;
         this.player = player;
      }

      @Override
      public void run() {
         PunishmentManager.this.plugin.logger.log(
            "(Punisher) ->"
               + this.hackType.toString()
               + ": Dispatching command "
               + PunishmentManager.this.formatCommand(this.threshold.getCommandTemplate(), this.player)
         );
         this.threshold.execute(this.player, this.hackType);
      }
   }

   private final class ExpireQuitGraceTask implements Runnable {
      private final UUID playerId;

      private ExpireQuitGraceTask(UUID playerId) {
         this.playerId = playerId;
      }

      @Override
      public void run() {
         PunishmentManager.this.recentlyQuitPlayers.remove(this.playerId);
      }
   }
}
