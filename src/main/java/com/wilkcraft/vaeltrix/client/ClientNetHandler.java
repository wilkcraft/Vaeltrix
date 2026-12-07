package com.wilkcraft.vaeltrix.client;

import com.wilkcraft.vaeltrix.client.fx.FxManager;
import com.wilkcraft.vaeltrix.net.FxPayload;

import net.minecraft.client.Minecraft;

public final class ClientNetHandler {
  public static void openRoulette(int power) {
    Minecraft.getInstance().setScreen(new RouletteScreen(power));
  }

  public static void spawnFx(FxPayload p) {
    FxManager.spawn(p);
  }

  private ClientNetHandler() {
  }
}