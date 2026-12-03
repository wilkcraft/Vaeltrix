package com.wilkcraft.vaeltrix.client;

import net.minecraft.client.Minecraft;

public final class ClientNetHandler {
  public static void openRoulette(int power) {
    Minecraft.getInstance().setScreen(new RouletteScreen(power));
  }

  private ClientNetHandler() {
  }
}