package com.wilkcraft.vaeltrix.data;

public final class ClientPowerState {
    private static int power = 0;
    private static int mana = PlayerPowers.MAX_MANA;
    private static int cd1 = 0;
    private static int cd2 = 0;
    private static int unlocked = 0;

    public static void set(int p, int m, int c1, int c2, int u) {
        power = p;
        mana = m;
        cd1 = c1;
        cd2 = c2;
        unlocked = u;
    }

    public static void tick() {
        if (cd1 > 0)
            cd1--;
        if (cd2 > 0)
            cd2--;
    }

    public static Power power() {
        return Power.byIndex(power);
    }

    public static int mana() {
        return mana;
    }

    public static int cd1() {
        return cd1;
    }

    public static int cd2() {
        return cd2;
    }

    public static boolean isUnlocked(int index) {
        return (unlocked & (1 << index)) != 0;
    }

    private ClientPowerState() {
    }
}