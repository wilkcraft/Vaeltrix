package com.wilkcraft.vaeltrix.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wilkcraft.vaeltrix.net.SyncPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

public class PlayerPowers {
    public static final int MAX_MANA = 100;

    public static final Codec<PlayerPowers> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.optionalFieldOf("power", 0).forGetter(p -> p.power),
            Codec.INT.optionalFieldOf("mana", MAX_MANA).forGetter(p -> p.mana),
            Codec.LONG.optionalFieldOf("cd1", 0L).forGetter(p -> p.cd1),
            Codec.LONG.optionalFieldOf("cd2", 0L).forGetter(p -> p.cd2),
            Codec.INT.optionalFieldOf("unlocked", 0).forGetter(p -> p.unlocked),
            Codec.BOOL.optionalFieldOf("initialized", false).forGetter(p -> p.initialized),
            Codec.BOOL.optionalFieldOf("allCelebrated", false).forGetter(p -> p.allCelebrated))
            .apply(i, PlayerPowers::new));

    private int power;
    private int mana;
    private long cd1;
    private long cd2;
    private int unlocked;
    private boolean initialized;
    private boolean allCelebrated;

    public PlayerPowers() {
        this(0, MAX_MANA, 0L, 0L, 0, false, false);
    }

    public PlayerPowers(int power, int mana, long cd1, long cd2, int unlocked, boolean initialized,
            boolean allCelebrated) {
        this.power = power;
        this.mana = mana;
        this.cd1 = cd1;
        this.cd2 = cd2;
        this.unlocked = unlocked;
        this.initialized = initialized;
        this.allCelebrated = allCelebrated;
    }

    public boolean hasAll() {
        return Integer.bitCount(unlocked) >= Power.values().length;
    }

    public boolean isAllCelebrated() {
        return allCelebrated;
    }

    public void setAllCelebrated(boolean v) {
        this.allCelebrated = v;
    }

    public Power power() {
        return Power.byIndex(power);
    }

    public void setPower(int index) {
        this.power = Math.floorMod(index, Power.values().length);
    }

    public int getMana() {
        return mana;
    }

    public void setMana(int mana) {
        this.mana = Math.max(0, Math.min(MAX_MANA, mana));
    }

    public long getCd1() {
        return cd1;
    }

    public long getCd2() {
        return cd2;
    }

    public void setCd1(long v) {
        this.cd1 = v;
    }

    public void setCd2(long v) {
        this.cd2 = v;
    }

    public boolean isUnlocked(Power p) {
        return isUnlocked(p.ordinal());
    }

    public boolean isUnlocked(int index) {
        return (unlocked & (1 << index)) != 0;
    }

    public void unlock(Power p) {
        unlocked |= 1 << p.ordinal();
    }

    public boolean canLose(Power p) {
        return isUnlocked(p) && Integer.bitCount(unlocked) > 1;
    }

    public boolean lose(Power p) {
        if (!canLose(p))
            return false;
        unlocked &= ~(1 << p.ordinal());
        allCelebrated = false;
        if (!isUnlocked(power)) {
            for (int i = 0; i < Power.values().length; i++) {
                if (isUnlocked(i)) {
                    power = i;
                    break;
                }
            }
        }
        return true;
    }

    public boolean isInitialized() {
        return initialized;
    }

    public void setInitialized() {
        initialized = true;
    }

    public void sync(ServerPlayer player) {
        long now = player.level().getGameTime();
        PacketDistributor.sendToPlayer(player, new SyncPayload(
                power().ordinal(),
                mana,
                (int) Math.max(0L, cd1 - now),
                (int) Math.max(0L, cd2 - now),
                unlocked));
    }
}