package me.konsolas.aac.gui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import me.konsolas.aac.AAC;
import me.konsolas.aac.internal.Destroyable;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public abstract class GUIBase implements Destroyable, Listener {
   protected AAC plugin;
   protected Inventory inventory;
   private final Player player;

   public GUIBase(Player player, AAC plugin, int size, String title) {
      this.player = player;
      this.plugin = plugin;
      player.closeInventory();
      this.inventory = Bukkit.createInventory(null, size, title);
      Bukkit.getServer().getPluginManager().registerEvents(this, plugin);
   }

   protected void setSlotItem(int slot, ItemStack item, int actionId, String displayName, List<String> lore) {
      ItemStack copy = new ItemStack(item);
      ItemMeta meta = copy.getItemMeta();
      meta.setLore(lore);
      meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
      meta.addEnchant(Enchantment.DURABILITY, actionId, true);
      meta.setDisplayName(displayName);
      copy.setItemMeta(meta);
      this.inventory.setItem(slot, copy);
   }

   protected List<String> createLore(String text, String delimiter) {
      List<String> lines = new ArrayList<>();
      String[] parts = text.split(delimiter);
      Collections.addAll(lines, parts);
      return lines;
   }

   @EventHandler
   public void onInventoryClick(InventoryClickEvent event) {
      if (event.getInventory().getName().equals(this.inventory.getName())
         && event.getWhoClicked().getUniqueId().equals(this.getPlayer().getUniqueId())
         && event.getCurrentItem() != null
         && event.getCurrentItem().getType() != Material.AIR) {
         event.setCancelled(true);
         this.destroy();
         int actionId = event.getCurrentItem().getEnchantmentLevel(Enchantment.DURABILITY);
         this.onSlotClick(actionId);
      }
   }

   @Override
   public void destroy() {
      HandlerList.unregisterAll(this);
      this.player.closeInventory();
   }

   public Player getPlayer() {
      return this.player;
   }

   protected abstract void onSlotClick(int actionId);
}
