package com.wilkcraft.vaeltrix.mixin;

import com.wilkcraft.vaeltrix.client.ClientGameEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {

  @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
  private void vaeltrix$chargeArms(LivingEntity entity, float limbSwing, float limbSwingAmount,
      float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
    if (entity != Minecraft.getInstance().player)
      return;
    float k = ClientGameEvents.armLift();
    if (k < 0.01f)
      return;

    PlayerModel<?> m = (PlayerModel<?>) (Object) this;
    float shake = (float) Math.sin(ageInTicks * 0.7f) * 0.05f * k;
    float up = -2.7f * k;

    m.rightArm.xRot = net.minecraft.util.Mth.lerp(k, m.rightArm.xRot, up) + shake;
    m.leftArm.xRot = net.minecraft.util.Mth.lerp(k, m.leftArm.xRot, up) - shake;
    m.rightArm.zRot = net.minecraft.util.Mth.lerp(k, m.rightArm.zRot, 0.2f);
    m.leftArm.zRot = net.minecraft.util.Mth.lerp(k, m.leftArm.zRot, -0.2f);

    m.rightSleeve.copyFrom(m.rightArm);
    m.leftSleeve.copyFrom(m.leftArm);
  }
}