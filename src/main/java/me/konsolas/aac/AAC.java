package me.konsolas.aac;

import com.comphenix.protocol.ProtocolLibrary;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Random;
import me.konsolas.aac.api.AACAPI;
import me.konsolas.aac.components.AACCommandExecutor;
import me.konsolas.aac.components.AACLogger;
import me.konsolas.aac.components.CombatTracker;
import me.konsolas.aac.components.PlayerStateTracker;
import me.konsolas.aac.components.PunishmentManager;
import me.konsolas.aac.components.SetbackManager;
import me.konsolas.aac.components.TPSManager;
import me.konsolas.aac.hooks.McMMO;
import me.konsolas.aac.lang.Messages;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.player.PlayerLoginEvent.Result;
import org.bukkit.plugin.java.JavaPlugin;

public class AAC extends JavaPlugin implements Listener {
   public static volatile AACAPI api = null;
   public static final String PLUGIN_NAME = "AAC";
   public static String messagePrefix = "§6[AAC] §r> §6";
   public static Random random = new Random();
   public AAC plugin = this;
   public Player debugPlayer;
   public AACLogger logger;
   public Messages messages;
   public TPSManager tpsManager;
   public PlayerStateTracker playerStateTracker;
   public SetbackManager setbackManager;
   public CheckManager checkManager;
   public CombatTracker combatTracker;
   public PunishmentManager punishmentManager;
   public AACCommandExecutor commandExecutor;
   private final SimpleDateFormat logFilenameFormat = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss");
   private final SimpleDateFormat logTimestampFormat = new SimpleDateFormat("dd-MM-yyyy HH:mm:ss.SSS");
   private FileWriter logFileWriter;
   private PrintWriter logWriter;

   @Override
   public void onEnable() {
      Bukkit.getLogger().info("[AAC] IMPORTANT");
      this.getServer().getPluginManager().registerEvents(this, this);
      this.getLogger().warning("[AAC] IMPORTANT");
      this.getLogger().warning("[AAC] IMPORTANT");
      this.getLogger().warning("[AAC] THIS IS THE 1.10 PRE-RELEASE FOR AAC. EXPECT BUGS TO BE FIXED");
      this.getLogger().warning("[AAC] IMPORTANT");
      this.getLogger().warning("[AAC] IMPORTANT");

      this.commandExecutor = new AACCommandExecutor(this);
      this.checkManager = new CheckManager(this);
      this.getServer().getPluginManager().registerEvents(this.commandExecutor, this);
      if (this.getConfig().getBoolean("usetps")) {
         this.tpsManager = new TPSManager(this);
      }

      this.logger = new AACLogger(this);
      this.saveDefaultConfig();
      this.openLogFile();
      this.reloadConfig();
      this.punishmentManager = new PunishmentManager(this);
      this.registerCommands();
      this.getServer().getScheduler().scheduleSyncDelayedTask(this, new EnableSequence(this), 20L);
      this.setbackManager = new SetbackManager(this);
      this.getServer().getPluginManager().registerEvents(this.setbackManager, this);
   }

   @EventHandler
   public void onPlayerLogin(PlayerLoginEvent event) {
      if (api == null) {
         event.disallow(Result.KICK_OTHER, "Server still starting up");
      }
   }

   public void initializeHooks() {
      if (Bukkit.getServer().getPluginManager().getPlugin("mcMMO") != null) {
         Bukkit.getLogger().info("[AAC] Detected mcMMO, setting up hooks...");
         Bukkit.getServer().getPluginManager().registerEvents(new McMMO(this), this);
      }
   }

   @Override
   public void onDisable() {
      if (this.punishmentManager != null) {
         this.punishmentManager.saveBannedPlayers();
      }

      this.closeLogFile();
   }

   public void openLogFile() {
      try {
         if (!this.getConfig().getBoolean("log_file", true)) {
            Bukkit.getLogger().warning("[AAC] Logger functionality has been disabled in the configuration file.");
            return;
         }

         File logsDir = new File(this.getDataFolder(), "logs");
         if (!logsDir.exists()) {
            logsDir.mkdir();
         }

         Date now = new Date();
         File logFile = new File(this.getDataFolder(), "logs/aac_" + this.logFilenameFormat.format(now) + ".log");
         if (!logFile.exists()) {
            logFile.createNewFile();
         }

         this.logFileWriter = new FileWriter(logFile, true);
         this.logWriter = new PrintWriter(this.logFileWriter);
      } catch (IOException ex) {
         Bukkit.getLogger().severe("[AAC] Error: Could not setup log file for writing");
         Bukkit.getLogger().severe("[AAC] " + ex.getMessage());
         Bukkit.getLogger().severe("[AAC] Logger functionality has been disabled.");
      }
   }

   private void closeLogFile() {
      try {
         Bukkit.getLogger().info("[AAC] Saving log file...");
         this.logWriter.close();
      } catch (NullPointerException ex) {
         Bukkit.getLogger().warning("[AAC] Could not save log file as none was created.");
      }
   }

   public void writeLog(String message) {
      if (this.logWriter != null) {
         Date now = new Date();
         this.logWriter.println("[" + this.logTimestampFormat.format(now) + "] " + message);
         this.logWriter.flush();
      }
   }

   public void reloadPlugin() {
      Bukkit.getLogger().info("[AAC] Beginning disable...");
      Bukkit.getServer().getPluginManager().disablePlugin(this);
      ProtocolLibrary.getProtocolManager().removePacketListeners(this);
      Bukkit.getServer().getPluginManager().enablePlugin(this);
   }

   private void registerCommands() {
      this.getCommand("aac").setExecutor(this.commandExecutor);
      this.getCommand("aacunban").setExecutor(this.commandExecutor);
      this.getCommand("aacban").setExecutor(this.commandExecutor);
      this.getCommand("aacadmin").setExecutor(this.commandExecutor);
      this.getCommand("aackick").setExecutor(this.commandExecutor);
      this.getCommand("aacreload").setExecutor(this.commandExecutor);
      this.getCommand("aacdebug").setExecutor(this.commandExecutor);
      this.getCommand("aacverbose").setExecutor(this.commandExecutor);
      this.getCommand("aacmessage").setExecutor(this.commandExecutor);
      this.getCommand("aacstaffnotify").setExecutor(this.commandExecutor);
      this.getCommand("aaccrash").setExecutor(this.commandExecutor);
   }
}
