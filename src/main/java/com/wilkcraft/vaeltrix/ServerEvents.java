package com.wilkcraft.vaeltrix;

import com.wilkcraft.vaeltrix.ability.Abilities;
import com.wilkcraft.vaeltrix.ability.WorldEffects;
import com.wilkcraft.vaeltrix.data.PlayerPowers;
import com.wilkcraft.vaeltrix.data.Power;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Map;

@EventBusSubscriber(modid = Vaeltrix.MODID)
public final class ServerEvents {

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player))
            return;

        if (player.isOnFire() && WorldEffects.isFireSafe(player))
            player.clearFire();

        if (player.tickCount % 4 != 0)
            return;
        if (player.tickCount % 20 == 0)
            Abilities.mergeEssences(player);

        PlayerPowers data = player.getData(ModAttachments.POWERS);
        boolean regen = data.getMana() < PlayerPowers.MAX_MANA;
        if (regen)
            data.setMana(data.getMana() + 1);
        if (regen || player.tickCount % 100 == 0)
            data.sync(player);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            PlayerPowers data = p.getData(ModAttachments.POWERS);
            if (!data.isInitialized())
                Abilities.rollStartingPower(p, data);
            data.sync(p);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p)
            p.getData(ModAttachments.POWERS).sync(p);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        WorldEffects.tick(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        WorldEffects.clearAll();
        Abilities.clearRituals();
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (WorldEffects.isTemp(event.getLevel(), event.getPos()))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        event.getAffectedBlocks().removeIf(pos -> WorldEffects.isTemp(event.getLevel(), pos));
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer cp && Abilities.isChoosing(cp)
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
            return;
        }
        if (event.getEntity() instanceof ServerPlayer p
                && (event.getSource().is(DamageTypes.IN_FIRE) || event.getSource().is(DamageTypes.ON_FIRE))
                && WorldEffects.isFireSafe(p)) {
            event.setCanceled(true);
            p.clearFire();
        }
    }

    private record EssenceSource(Power power, float chance) {
    }

    private static final Map<EntityType<?>, EssenceSource> ESSENCE_SOURCES = Map.ofEntries(
            Map.entry(EntityType.BLAZE, new EssenceSource(Power.FIRE, 0.25f)),
            Map.entry(EntityType.GUARDIAN, new EssenceSource(Power.WATER, 0.25f)),
            Map.entry(EntityType.PHANTOM, new EssenceSource(Power.AIR, 0.25f)),
            Map.entry(EntityType.IRON_GOLEM, new EssenceSource(Power.ROCK, 0.20f)),
            Map.entry(EntityType.WARDEN, new EssenceSource(Power.ROCK, 1.00f)),
            Map.entry(EntityType.AXOLOTL, new EssenceSource(Power.PLANT, 0.20f)),
            Map.entry(EntityType.EVOKER, new EssenceSource(Power.PSYCHIC, 0.35f)),
            Map.entry(EntityType.SHULKER, new EssenceSource(Power.PSYCHIC, 0.25f)),
            Map.entry(EntityType.STRAY, new EssenceSource(Power.ICE, 0.25f)),
            Map.entry(EntityType.WITCH, new EssenceSource(Power.LIGHTNING, 0.25f)),
            Map.entry(EntityType.ENDERMAN, new EssenceSource(Power.SHADOW, 0.20f)),
            Map.entry(EntityType.WITHER_SKELETON, new EssenceSource(Power.SHADOW, 0.25f)));

    @SubscribeEvent
    public static void onMobDrops(LivingDropsEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer))
            return;
        LivingEntity dead = event.getEntity();
        EssenceSource src = ESSENCE_SOURCES.get(dead.getType());
        if (dead instanceof Creeper c && c.isPowered())
            src = new EssenceSource(Power.LIGHTNING, 0.5f);
        if (src == null || dead.getRandom().nextFloat() >= src.chance())
            return;
        ItemStack stack = new ItemStack(Vaeltrix.ESSENCE.get(src.power()).get());
        event.getDrops().add(new ItemEntity(dead.level(), dead.getX(), dead.getY(), dead.getZ(), stack));
    }

    @SubscribeEvent
    public static void onLivingDestroyBlock(net.neoforged.neoforge.event.entity.living.LivingDestroyBlockEvent event) {
        if (WorldEffects.isTemp(event.getEntity().level(), event.getPos()))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onPiston(net.neoforged.neoforge.event.level.PistonEvent.Pre event) {
        var helper = event.getStructureHelper();
        if (helper != null && helper.resolve()
                && helper.getToPush().stream().anyMatch(pos -> WorldEffects.isTemp(event.getLevel(), pos)))
            event.setCanceled(true);
    }

    private ServerEvents() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        WorldEffects.cleanupOrphans(event.getServer());
    }
}