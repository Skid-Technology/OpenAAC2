package me.konsolas.aac.internal.packetwrapper;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.events.PacketContainer;
import org.bukkit.inventory.ItemStack;

public class WrapperPlayServerEntityEquipment extends AbstractPacket {
   public static final PacketType TYPE = PacketType.Play.Server.ENTITY_EQUIPMENT;

   public WrapperPlayServerEntityEquipment() {
      super(new PacketContainer(TYPE), TYPE);
      this.handle.getModifier().writeDefaults();
   }

   public WrapperPlayServerEntityEquipment(PacketContainer packet) {
      super(packet, TYPE);
   }

   public int getEntityID() {
      return this.handle.getIntegers().read(0);
   }

   public void setEntityID(int value) {
      this.handle.getIntegers().write(0, value);
   }

   public int getSlot() {
      return this.handle.getIntegers().read(1);
   }

   public void setSlot(int value) {
      this.handle.getIntegers().write(1, value);
   }

   public ItemStack getItem() {
      return this.handle.getItemModifier().read(0);
   }

   public void setItem(ItemStack value) {
      this.handle.getItemModifier().write(0, value);
   }
}
