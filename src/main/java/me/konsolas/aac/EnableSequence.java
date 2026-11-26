package me.konsolas.aac;

import me.konsolas.aac.api.HackType;
import me.konsolas.aac.api.internal.AACAPIImpl;
import me.konsolas.aac.components.CombatTracker;
import me.konsolas.aac.components.PlayerStateTracker;
import me.konsolas.aac.lang.Messages;
import me.konsolas.aac.util.TPS;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;

public class EnableSequence implements Runnable {
   private final AAC plugin;

   public EnableSequence(AAC plugin) {
      this.plugin = plugin;
   }

   @Override
   public void run() {
      this.plugin.getLogger().info("Beginning Enable...");
      this.plugin.initializeHooks();
      Bukkit.getServer().getPluginManager().registerEvents(this.plugin.checkManager, this.plugin);
      this.plugin.getLogger().info("Checking config file...");

      for (HackType hackType : HackType.values()) {
         if (this.plugin.getConfig().getBoolean(hackType.getName() + ".enabled")) {
            this.plugin.getLogger().info("(CheckManager) Enabling check " + hackType);
            this.plugin.checkManager.enableCheck(hackType, false);
         } else {
            this.plugin.getLogger().info("(CheckManager) Check " + hackType + " is disabled");
         }
      }

      this.plugin.getLogger().info("Starting API...");
      AAC.api = new AACAPIImpl(this.plugin);
      this.plugin.combatTracker = new CombatTracker(this.plugin);
      this.plugin.playerStateTracker = new PlayerStateTracker(this.plugin);
      this.plugin.messages = new Messages(this.plugin);
      Bukkit.getServer().getPluginManager().registerEvents(this.plugin.combatTracker, this.plugin);
      Bukkit.getServer().getPluginManager().registerEvents(this.plugin.playerStateTracker, this.plugin);
      Bukkit.getServer().getPluginManager().registerEvents(this.plugin.punishmentManager, this.plugin);
      this.plugin.logger.log("AAC has been enabled");
      this.plugin.getLogger().info("AAC has been enabled.");
      AAC.messagePrefix = ChatColor.translateAlternateColorCodes('&', this.plugin.messages.getMessage("prefix"));
      TPS.startMonitoring(this.plugin);
   }
}
