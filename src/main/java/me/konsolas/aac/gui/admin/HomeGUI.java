package me.konsolas.aac.gui.admin;

import me.konsolas.aac.AAC;
import me.konsolas.aac.gui.GUIBase;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class HomeGUI extends GUIBase {
   public HomeGUI(AAC plugin, Player player) {
      super(player, plugin, 27, "§6AAC: Admin home");
      this.setSlotItem(
         10,
         new ItemStack(Material.BED),
         1,
         "Reload AAC",
         this.createLore("Use this when you make changes/to the configuration file", "/")
      );
      this.setSlotItem(
         16,
         new ItemStack(Material.REDSTONE_COMPARATOR),
         2,
         "Manage Checks",
         this.createLore("Enable or disable checks in /AAC", "/")
      );
      this.setSlotItem(
         12,
         new ItemStack(Material.BOOK),
         3,
         "List possible hackers",
         this.createLore("List players in order of their /violations", "/")
      );
      this.setSlotItem(
         14,
         new ItemStack(Material.REDSTONE),
         4,
         "Toggle verbose output",
         this.createLore("Toggle verbose output generated /by AAC for yourself", "/")
      );
      player.openInventory(this.inventory);
   }

   @Override
   protected void onSlotClick(int actionId) {
      switch (actionId) {
         case 1:
            this.getPlayer().sendMessage(AAC.messagePrefix + "Reload request has been registered.");
            this.plugin.logger.log("Reload requested by " + this.getPlayer().getName());
            Bukkit.getServer().getScheduler().scheduleSyncDelayedTask(this.plugin, new ReloadTask(), 1L);
            break;
         case 2:
            new CheckGUI(this.plugin, this.getPlayer());
            break;
         case 3:
            new PlayerViolationsGUI(this.plugin, this.getPlayer());
            break;
         case 4:
            if (this.plugin.logger.verbosePlayerIds.contains(this.getPlayer().getUniqueId())) {
               this.plugin.logger.verbosePlayerIds.remove(this.getPlayer().getUniqueId());
               this.getPlayer().sendMessage(AAC.messagePrefix + "AAC will now give you verbose output.");
            } else {
               this.plugin.logger.verbosePlayerIds.add(this.getPlayer().getUniqueId());
               this.getPlayer().sendMessage(AAC.messagePrefix + "AAC will no longer give you verbose output.");
            }
            break;
         default:
            break;
      }
   }

   private final class ReloadTask implements Runnable {
      @Override
      public void run() {
         HomeGUI.this.plugin.reloadPlugin();
      }
   }
}
