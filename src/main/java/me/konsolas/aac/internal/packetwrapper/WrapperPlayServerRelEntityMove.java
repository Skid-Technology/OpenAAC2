package me.konsolas.aac.internal.packetwrapper;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.events.PacketContainer;

public class WrapperPlayServerRelEntityMove extends AbstractPacket {
   public static final PacketType TYPE = PacketType.Play.Server.REL_ENTITY_MOVE;

   public WrapperPlayServerRelEntityMove() {
      super(new PacketContainer(TYPE), TYPE);
      this.handle.getModifier().writeDefaults();
   }

   public WrapperPlayServerRelEntityMove(PacketContainer packet) {
      super(packet, TYPE);
   }

   public int getEntityID() {
      return this.handle.getIntegers().read(0);
   }

   public void setEntityID(int value) {
      this.handle.getIntegers().write(0, value);
   }

   public double getDx() {
      return this.handle.getShorts().read(0) / 4096.0;
   }

   public void setDx(double value) {
      this.handle.getShorts().write(0, (short) (value * 32.0 * 128.0));
   }

   public double getDy() {
      return this.handle.getShorts().read(1) / 4096.0;
   }

   public void setDy(double value) {
      this.handle.getShorts().write(1, (short) (value * 32.0 * 128.0));
   }

   public double getDz() {
      return this.handle.getShorts().read(2) / 4096.0;
   }

   public void setDz(double value) {
      this.handle.getShorts().write(2, (short) (value * 32.0 * 128.0));
   }

   public boolean getOnGround() {
      return this.handle.getSpecificModifier(boolean.class).read(0);
   }

   public void setOnGround(boolean value) {
      this.handle.getSpecificModifier(boolean.class).write(0, value);
   }
}
