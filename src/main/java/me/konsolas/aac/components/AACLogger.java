package me.konsolas.aac.components;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import me.konsolas.aac.AAC;
import me.konsolas.aac.util.Ping;
import me.konsolas.aac.util.TPS;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class AACLogger {
   public List<UUID> verbosePlayerIds = new ArrayList<>();
   private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss.SSS");
   private final AAC plugin;
   private FileWriter debugFileWriter;
   private PrintWriter debugWriter;
   private boolean logToConsole = true;
   private boolean verboseEnabled = false;

   public AACLogger(AAC plugin) {
      this.plugin = plugin;
      this.logToConsole = this.plugin.getConfig().getBoolean("log_console", this.logToConsole);
      this.verboseEnabled = this.plugin.getConfig().getBoolean("verbose", this.verboseEnabled);
   }

   public void log(String message) {
      if (this.verboseEnabled) {
         for (Player player : Bukkit.getServer().getOnlinePlayers()) {
            if (player.hasPermission("AAC.verbose") && !this.verbosePlayerIds.contains(player.getUniqueId())) {
               player.sendMessage(" * §4[AAC] §7" + message);
            }
         }
      }

      if (this.logToConsole && this.verboseEnabled) {
         Bukkit.getConsoleSender().sendMessage(" * §4[AAC] §7" + message);
      }

      this.plugin.writeLog(message);
      if (this.plugin.debugPlayer != null && message.startsWith(this.plugin.debugPlayer.getName())) {
         this.writeDebugLog(message);
      }
   }

   public void logPlayerDebug(Player player, String message) {
      if (this.plugin.debugPlayer != null && this.plugin.debugPlayer.getUniqueId().equals(player.getUniqueId())) {
         this.writeDebugLog(message);
      }
   }

   public String startDebugLog(Player player) {
      try {
         this.openDebugLog(player.getName());
      } catch (IOException ex) {
         return "Failed to setup debug log file for writing";
      }

      this.debugWriter.println("AAC debug log for " + player.getName() + " (" + player.getUniqueId() + ")");
      this.debugWriter.println("version: " + AAC.class.getPackage().getImplementationVersion());
      this.debugWriter.println("");
      this.debugWriter.println("- Active configuration");

      try (BufferedReader reader = new BufferedReader(new FileReader(new File(this.plugin.getDataFolder(), "config.yml")))) {
         String line;
         while ((line = reader.readLine()) != null) {
            if (line.length() > 3 && line.charAt(0) != '#' && line.charAt(3) != '#') {
               this.debugWriter.println(line);
            }
         }
      } catch (IOException ex) {
         return "Failed to read config.yml";
      }

      this.debugWriter.println("");
      this.plugin.debugPlayer = player;
      this.debugWriter.println("- Shorthand reference");
      this.debugWriter.println("  - t:threshold");
      this.debugWriter.println("  - e:expected");
      this.debugWriter.println("  - r:recieved");
      this.debugWriter.println("  - m:maximum");
      this.debugWriter.println("  - n:minimum");
      this.debugWriter.println("  - u:using as");
      this.debugWriter.println("  - f:flags");
      this.debugWriter.println("  - !:not");
      this.debugWriter.println("");
      this.writeDebugLog("--- BEGIN DEBUG DATA ---");
      return "Now saving data for " + player.getName();
   }

   public void stopDebugLog() {
      if (this.plugin.debugPlayer != null) {
         this.writeDebugLog("--- END DEBUG DATA ---");
         this.plugin.debugPlayer = null;
         this.closeDebugLog();
      }
   }

   private void openDebugLog(String playerName) throws IOException {
      File dataFolder = this.plugin.getDataFolder();
      if (!dataFolder.exists()) {
         dataFolder.mkdir();
      }

      File debugFile = new File(dataFolder, playerName + ".debug.log");
      if (!debugFile.exists()) {
         debugFile.createNewFile();
      } else {
         debugFile.delete();
         debugFile.createNewFile();
      }

      this.debugFileWriter = new FileWriter(debugFile, true);
      this.debugWriter = new PrintWriter(this.debugFileWriter);
   }

   private void closeDebugLog() {
      try {
         Bukkit.getLogger().info("[AAC] Saving log file...");
         this.debugWriter.close();
      } catch (NullPointerException ex) {
         Bukkit.getLogger().warning("[AAC] Could not save log file as none was created.");
      }
   }

   public void writeDebugLog(String message) {
      if (this.debugWriter != null) {
         Date now = new Date();
         this.debugWriter.println(
            "at "
               + this.timeFormat.format(now)
               + ": "
               + message
               + " [ping:"
               + Ping.getPing(this.plugin.debugPlayer)
               + " tps:"
               + Math.round(TPS.getTps() * 1000.0) / 1000.0
               + "]"
         );
         this.debugWriter.flush();
      }
   }
}
