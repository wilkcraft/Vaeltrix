package com.wilkcraft.vaeltrix.data;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public enum Power {
    FIRE("fire", 0xFF5A1F, 20, 40, 20, 160),
    WATER("water", 0x2E8BFF, 15, 35, 15, 200),
    AIR("air", 0xCFEFFF, 15, 30, 20, 120),
    ROCK("rock", 0x8B7355, 25, 35, 40, 200),
    PLANT("plant", 0x3DBE4A, 20, 40, 30, 200),
    PSYCHIC("psychic", 0xE6193C, 25, 45, 30, 160),
    ICE("ice", 0x5BD5E6, 20, 40, 25, 200),
    LIGHTNING("lightning", 0xFFD92E, 20, 35, 20, 140),
    SHADOW("shadow", 0x7A5CC7, 25, 40, 30, 220);

    public final String id;
    public final int color;
    public final int cost1, cost2, cd1, cd2;

    Power(String id, int color, int cost1, int cost2, int cd1, int cd2) {
        this.id = id;
        this.color = color;
        this.cost1 = cost1;
        this.cost2 = cost2;
        this.cd1 = cd1;
        this.cd2 = cd2;
    }

    public MutableComponent displayName() {
        return Component.translatable("power.vaeltrix." + id).withStyle(s -> s.withColor(color));
    }

    public Component plainName() {
        return Component.translatable("power.vaeltrix." + id);
    }

    public Component abilityName(boolean primary) {
        return Component.translatable("ability.vaeltrix." + id + (primary ? ".primary" : ".secondary"));
    }

    public static Power byIndex(int i) {
        Power[] all = values();
        return all[Math.floorMod(i, all.length)];
    }
}
