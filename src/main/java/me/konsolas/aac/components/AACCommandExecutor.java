package me.konsolas.aac.components;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.PacketType.Play.Client;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.events.ListenerPriority;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketEvent;
import me.konsolas.aac.AAC;
import me.konsolas.aac.gui.admin.HomeGUI;
import me.konsolas.aac.util.CrashUtil;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.plugin.Plugin;

public class AACCommandExecutor implements CommandExecutor, Listener {
   private final AAC plugin;
   private boolean disableVersionCommand = false;

   public AACCommandExecutor(AAC plugin) {
      this.plugin = plugin;
      this.disableVersionCommand = plugin.getConfig().getBoolean("aac", false);
      plugin.getServer().getScheduler().scheduleSyncDelayedTask(plugin, new RegisterVersionListenerTask());
   }

   @EventHandler
   public void onAsyncPlayerChat(AsyncPlayerChatEvent event) {
      if (event.getPlayer().hasPermission("AAC.notify") && event.getMessage().startsWith(this.plugin.messages.getMessage("prefix_to_speak"))) {
         event.setCancelled(true);
         this.plugin.getServer().getScheduler().scheduleSyncDelayedTask(this.plugin, new StaffChatDispatchTask(event));
      }
   }

   @Override
   public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
      if (command.getName().equalsIgnoreCase("aac")) {
         return true;
      }

      if (command.getName().equalsIgnoreCase("aacban")) {
         if (args.length != 1) {
            sender.sendMessage(AAC.messagePrefix + "Incorrect number of arguments.");
            return false;
         } else if (this.plugin.punishmentManager.isBanned(args[0])) {
            sender.sendMessage(AAC.messagePrefix + args[0] + " is already banned");
            return false;
         } else if (Bukkit.getPlayer(args[0]) == null) {
            sender.sendMessage(AAC.messagePrefix + args[0] + " is not online");
            return false;
         } else {
            Player target = Bukkit.getPlayer(args[0]);
            this.plugin.punishmentManager.banPlayer(target);
            target.kickPlayer(AAC.messagePrefix + this.plugin.messages.getMessage("ban_message"));
            sender.sendMessage(AAC.messagePrefix + args[0] + " has been banned");
            this.plugin.logger.log(args[0] + " was banned by " + sender.getName());
            return true;
         }
      } else if (command.getName().equalsIgnoreCase("aacverbose")) {
         if (!(sender instanceof Player)) {
            sender.sendMessage(AAC.messagePrefix + "You know there's this wonderful thing called a config file... read it");
            return true;
         }

         Player player = (Player) sender;
         if (this.plugin.logger.verbosePlayerIds.contains(player.getUniqueId())) {
            this.plugin.logger.verbosePlayerIds.remove(player.getUniqueId());
            sender.sendMessage(AAC.messagePrefix + "AAC will now give you verbose output.");
         } else {
            this.plugin.logger.verbosePlayerIds.add(player.getUniqueId());
            sender.sendMessage(AAC.messagePrefix + "AAC will no longer give you verbose output.");
         }

         return true;
      } else if (command.getName().equalsIgnoreCase("aacunban")) {
         if (args.length != 1) {
            sender.sendMessage(AAC.messagePrefix + "Incorrect number of arguments.");
            return false;
         } else if (!this.plugin.punishmentManager.isBanned(args[0])) {
            sender.sendMessage(AAC.messagePrefix + args[0] + " is not already banned");
            return false;
         } else {
            this.plugin.punishmentManager.unbanPlayer(args[0]);
            sender.sendMessage(AAC.messagePrefix + args[0] + " has been unbanned");
            this.plugin.logger.log(args[0] + " was unbanned by " + sender.getName());
            return true;
         }
      } else if (command.getName().equalsIgnoreCase("aacadmin")) {
         if (!(sender instanceof Player)) {
            sender.sendMessage("You can't see an inventory GUI so...");
            return false;
         } else {
            new HomeGUI(this.plugin, (Player) sender);
            return true;
         }
      } else if (command.getName().equalsIgnoreCase("aacreload")) {
         sender.sendMessage(AAC.messagePrefix + "Reload request has been registered.");
         this.plugin.logger.log("Reload requested by " + sender.getName());
         Bukkit.getServer().getScheduler().scheduleSyncDelayedTask(this.plugin, new ReloadPluginTask(), 1L);
         return true;
      } else if (command.getName().equalsIgnoreCase("aackick")) {
         if (args.length < 2) {
            sender.sendMessage(AAC.messagePrefix + "Incorrect number of arguments.");
            return false;
         }

         Player target = Bukkit.getPlayer(args[0]);
         if (target == null) {
            sender.sendMessage(args[0] + " is not online.");
            return false;
         }

         this.plugin.punishmentManager.recordKick(target);
         StringBuilder reason = new StringBuilder();
         for (int i = 1; i < args.length; i++) {
            reason.append(args[i]);
            reason.append(' ');
         }

         target.kickPlayer(AAC.messagePrefix + reason.toString());
         if (this.plugin.getConfig().getBoolean("aackick_broadcast")) {
            Bukkit.broadcastMessage(AAC.messagePrefix + target.getName() + this.plugin.messages.getMessage("aac_kick_broadcast"));
         }

         return true;
      } else if (command.getName().equalsIgnoreCase("aacdebug")) {
         if (args.length == 0) {
            if (this.plugin.debugPlayer != null) {
               sender.sendMessage(AAC.messagePrefix + "Ending debug for " + this.plugin.debugPlayer.getName());
               this.plugin.logger.stopDebugLog();
               return true;
            } else {
               sender.sendMessage(AAC.messagePrefix + "No active debug");
               return false;
            }
         } else if (args.length != 1) {
            sender.sendMessage("Incorrect number of arguments");
            return false;
         } else {
            Player target = Bukkit.getPlayer(args[0]);
            if (target == null) {
               sender.sendMessage(args[0] + " is not online");
               return false;
            } else {
               sender.sendMessage("Type /aacdebug without arguments to end the debug session.");
               sender.sendMessage(AAC.messagePrefix + this.plugin.logger.startDebugLog(target));
               return true;
            }
         }
      } else if (command.getName().equalsIgnoreCase("aacmessage")) {
         if (args.length < 2) {
            sender.sendMessage(AAC.messagePrefix + "Incorrect number of arguments.");
            return false;
         }

         Player target = Bukkit.getPlayer(args[0]);
         if (target == null) {
            sender.sendMessage(args[0] + " is not online.");
            return false;
         }

         StringBuilder message = new StringBuilder();
         for (int i = 1; i < args.length; i++) {
            message.append(args[i]);
            message.append(' ');
         }

         target.sendMessage(AAC.messagePrefix + message.toString());
         return true;
      } else if (command.getName().equalsIgnoreCase("aacstaffnotify")) {
         StringBuilder message = new StringBuilder();
         for (int i = 0; i < args.length; i++) {
            message.append(args[i]);
            message.append(' ');
         }

         Bukkit.broadcast(
            ChatColor.translateAlternateColorCodes('&', this.plugin.messages.getMessage("format")).replace("{sender}", sender.getName())
               + message.toString(),
            "AAC.notify"
         );
         return true;
      } else if (command.getName().equalsIgnoreCase("aaccrash")) {
         if (args.length != 1) {
            sender.sendMessage(AAC.messagePrefix + "Incorrect number of arguments.");
            return false;
         } else {
            Player target = Bukkit.getPlayer(args[0]);
            if (target == null) {
               sender.sendMessage(args[0] + " is not online.");
               return false;
            } else {
               CrashUtil.crashPlayer(target, sender);
               return true;
            }
         }
      } else {
         return false;
      }
   }

   private final class RegisterVersionListenerTask implements Runnable {
      @Override
      public void run() {
         ProtocolLibrary.getProtocolManager().addPacketListener(new VersionPacketListener(AACCommandExecutor.this.plugin, ListenerPriority.LOWEST, Client.CHAT));
      }
   }

   private final class VersionPacketListener extends PacketAdapter {
      private VersionPacketListener(Plugin plugin, ListenerPriority priority, PacketType... types) {
         super(plugin, priority, types);
      }

      @Override
      public void onPacketReceiving(PacketEvent event) {
         if (event.getPacket().getType().equals(Client.CHAT)) {
            String message = event.getPacket().getStrings().read(0);
            if ((message.equalsIgnoreCase("/aac") || message.startsWith("/aac ")) && !AACCommandExecutor.this.disableVersionCommand) {
               event.getPlayer().sendMessage(AAC.messagePrefix + "AAC " + AAC.class.getPackage().getImplementationVersion() + ": Haxor rekker (~konsolas)");
            }
         }
      }
   }

   private final class StaffChatDispatchTask implements Runnable {
      private final AsyncPlayerChatEvent event;

      private StaffChatDispatchTask(AsyncPlayerChatEvent event) {
         this.event = event;
      }

      @Override
      public void run() {
         String prefix = AACCommandExecutor.this.plugin.messages.getMessage("prefix_to_speak");
         Bukkit.getServer().dispatchCommand(this.event.getPlayer(), "aacstaffnotify " + this.event.getMessage().substring(prefix.length()));
      }
   }

   private final class ReloadPluginTask implements Runnable {
      @Override
      public void run() {
         AACCommandExecutor.this.plugin.reloadPlugin();
      }
   }
}
