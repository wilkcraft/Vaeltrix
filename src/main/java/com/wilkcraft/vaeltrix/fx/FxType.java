package com.wilkcraft.vaeltrix.fx;

public enum FxType {
  FIRE_BREATH, FIRE_NOVA,
  WATER_JET, TIDAL_HEAL,
  AIR_GUST, AIR_LAUNCH, AIR_GLIDE,
  ROCK_SPIKE, STONE_SKIN,
  VINE_LASH, VINE_WRAP, BLOOM,
  CHAOS_BLAST, HEX,
  UNLOCK, RITUAL, ALL_POWERS,
  FROST_RAY, ICE_BRIDGE, LIGHTNING_ARC, LIGHTNING_BLINK, FLASH, SHADOW_VEIL;

  private static final FxType[] ALL = values();

  public static FxType byId(int i) {
    return ALL[Math.floorMod(i, ALL.length)];
  }
}
