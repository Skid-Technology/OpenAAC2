package me.konsolas.aac.util.blocks;

public class MiningPotionEffects {
   private final int hasteLevel;
   private final int miningFatigueLevel;

   public MiningPotionEffects(int hasteLevel, int miningFatigueLevel) {
      this.hasteLevel = hasteLevel;
      this.miningFatigueLevel = miningFatigueLevel;
   }

   public int getHasteLevel() {
      return this.hasteLevel;
   }

   public int getMiningFatigueLevel() {
      return this.miningFatigueLevel;
   }
}
