package me.konsolas.aac.lang;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import me.konsolas.aac.AAC;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public class Messages {
   private final AAC plugin;
   private FileConfiguration configuration = null;
   private File configurationFile = null;

   public Messages(AAC plugin) {
      this.plugin = plugin;
      this.saveDefaultConfig();
   }

   public String getMessage(String key) {
      return this.getConfig().getString(key);
   }

   public FileConfiguration getConfig() {
      if (this.configuration == null) {
         this.reloadConfig();
      }

      return this.configuration;
   }

   public void reloadConfig() {
      if (this.configurationFile == null) {
         this.configurationFile = new File(this.plugin.getDataFolder(), "language.yml");
      }

      this.configuration = YamlConfiguration.loadConfiguration(this.configurationFile);
      InputStream defaultStream = this.plugin.getResource("language.yml");
      if (defaultStream != null) {
         InputStreamReader reader = new InputStreamReader(defaultStream, StandardCharsets.UTF_8);
         YamlConfiguration defaultConfig = YamlConfiguration.loadConfiguration(reader);
         this.configuration.setDefaults(defaultConfig);
      }
   }

   public void saveDefaultConfig() {
      if (this.configurationFile == null) {
         this.configurationFile = new File(this.plugin.getDataFolder(), "language.yml");
      }

      if (!this.configurationFile.exists()) {
         this.plugin.saveResource("language.yml", false);
      }
   }
}
