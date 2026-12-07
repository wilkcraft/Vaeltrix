package com.wilkcraft.vaeltrix.ability;

import com.wilkcraft.vaeltrix.ModAttachments;
import com.wilkcraft.vaeltrix.Vaeltrix;
import com.wilkcraft.vaeltrix.data.PlayerPowers;
import com.wilkcraft.vaeltrix.data.Power;
import com.wilkcraft.vaeltrix.fx.FxType;
import com.wilkcraft.vaeltrix.net.RollPayload;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

public final class Abilities {
    public static final int PRIMARY = 1, SECONDARY = 2, SELECT_BASE = 10;

    private Abilities() {
    }

    public static final int RITUAL_CORES = 2, RITUAL_PEARLS = 2, RITUAL_TICKS = 100;
    private static final Set<Long> ACTIVE_RITUALS = ConcurrentHashMap.newKeySet();
    public static final int UNLOCK_ANIM_TICKS = 58, ALL_ANIM_TICKS = 50;
    private static final Map<UUID, Long> ANIM_END = new ConcurrentHashMap<>();
    private static final Set<UUID> CHOOSING = ConcurrentHashMap.newKeySet();

    public static boolean isChoosing(ServerPlayer p) {
        return CHOOSING.contains(p.getUUID());
    }

    public static void clearRituals() {
        ACTIVE_RITUALS.clear();
        CHOOSING.clear();
    }

    private static int countItems(List<ItemEntity> items, Item item) {
        int n = 0;
        for (ItemEntity e : items)
            if (e.getItem().is(item))
                n += e.getItem().getCount();
        return n;
    }

    private static void takeItems(List<ItemEntity> items, Item item, int amount) {
        int left = amount;
        for (ItemEntity e : items) {
            if (left <= 0)
                break;
            if (!e.getItem().is(item))
                continue;
            ItemStack s = e.getItem().copy();
            int n = Math.min(left, s.getCount());
            s.shrink(n);
            left -= n;
            if (s.isEmpty())
                e.discard();
            else
                e.setItem(s);
        }
    }

    public static void handle(ServerPlayer player, int action) {
        if (isChoosing(player))
            return;
        PlayerPowers data = player.getData(ModAttachments.POWERS);

        if (action >= SELECT_BASE) {
            int index = action - SELECT_BASE;
            if (index >= Power.values().length || !data.isUnlocked(index))
                return;
            data.setPower(index);
            player.displayClientMessage(
                    Component.translatable("msg.vaeltrix.selected", data.power().displayName()), true);
            data.sync(player);
            return;
        }
        if (action != PRIMARY && action != SECONDARY)
            return;

        Power power = data.power();
        boolean primary = action == PRIMARY;
        long now = player.level().getGameTime();

        if (now < (primary ? data.getCd1() : data.getCd2())) {
            player.displayClientMessage(Component.translatable("msg.vaeltrix.cooldown"), true);
            return;
        }
        int cost = primary ? power.cost1 : power.cost2;
        if (data.getMana() < cost) {
            player.displayClientMessage(Component.translatable("msg.vaeltrix.no_mana"), true);
            return;
        }

        ServerLevel level = player.serverLevel();
        boolean ok = switch (power) {
            case FIRE -> primary ? fireBreath(level, player) : fireNova(level, player);
            case WATER -> primary ? waterJet(level, player) : tidalHeal(level, player);
            case AIR -> primary ? airGust(level, player) : airLaunch(level, player);
            case ROCK -> primary ? rockSpikes(level, player) : stoneSkin(level, player);
            case PLANT -> primary ? vineBind(level, player) : bloom(level, player);
            case PSYCHIC -> primary ? chaosBlast(level, player) : hex(level, player);
            case ICE -> primary ? frostRay(level, player) : iceBridge(level, player);
            case LIGHTNING -> primary ? chainLightning(level, player) : blink(level, player);
            case SHADOW -> primary ? flash(level, player) : shadowVeil(level, player);
        };

        if (!ok) {
            player.displayClientMessage(Component.translatable("msg.vaeltrix.no_target"), true);
            return;
        }

        data.setMana(data.getMana() - cost);
        if (primary)
            data.setCd1(now + power.cd1);
        else
            data.setCd2(now + power.cd2);
        player.displayClientMessage(power.abilityName(primary), true);
        data.sync(player);
    }

    public static void rollStartingPower(ServerPlayer p, PlayerPowers data) {
        Holder<Biome> b = p.serverLevel().getBiome(p.blockPosition());
        int[] w = new int[Power.values().length];
        java.util.Arrays.fill(w, 2);
        final int BONUS = 8;

        if (b.is(BiomeTags.IS_NETHER) || b.is(Biomes.DESERT) || b.is(BiomeTags.IS_SAVANNA))
            w[Power.FIRE.ordinal()] += BONUS;
        if (b.is(BiomeTags.IS_OCEAN) || b.is(BiomeTags.IS_RIVER) || b.is(BiomeTags.IS_BEACH)
                || b.is(Biomes.SWAMP) || b.is(Biomes.MANGROVE_SWAMP))
            w[Power.WATER.ordinal()] += BONUS;
        if (b.is(BiomeTags.IS_MOUNTAIN) || b.is(Biomes.WINDSWEPT_HILLS) || b.is(Biomes.WINDSWEPT_GRAVELLY_HILLS)
                || b.is(Biomes.WINDSWEPT_FOREST) || b.is(Biomes.WINDSWEPT_SAVANNA))
            w[Power.AIR.ordinal()] += BONUS;
        if (b.is(BiomeTags.IS_BADLANDS) || b.is(Biomes.STONY_SHORE) || b.is(Biomes.STONY_PEAKS)
                || b.is(Biomes.DRIPSTONE_CAVES))
            w[Power.ROCK.ordinal()] += BONUS;
        if (b.is(BiomeTags.IS_FOREST) || b.is(BiomeTags.IS_JUNGLE) || b.is(BiomeTags.IS_TAIGA)
                || b.is(Biomes.LUSH_CAVES))
            w[Power.PLANT.ordinal()] += BONUS;
        if (b.is(BiomeTags.IS_END) || b.is(Biomes.MUSHROOM_FIELDS) || b.is(Biomes.DARK_FOREST)
                || b.is(Biomes.DEEP_DARK))
            w[Power.PSYCHIC.ordinal()] += BONUS;
        if (b.is(Biomes.SNOWY_PLAINS) || b.is(Biomes.ICE_SPIKES) || b.is(Biomes.FROZEN_OCEAN)
                || b.is(Biomes.DEEP_FROZEN_OCEAN) || b.is(Biomes.FROZEN_RIVER) || b.is(Biomes.SNOWY_TAIGA)
                || b.is(Biomes.SNOWY_BEACH) || b.is(Biomes.GROVE) || b.is(Biomes.SNOWY_SLOPES)
                || b.is(Biomes.FROZEN_PEAKS) || b.is(Biomes.JAGGED_PEAKS))
            w[Power.ICE.ordinal()] += BONUS;
        if (p.serverLevel().isThundering() || b.is(Biomes.PLAINS) || b.is(Biomes.SUNFLOWER_PLAINS)
                || b.is(Biomes.MEADOW))
            w[Power.LIGHTNING.ordinal()] += BONUS;
        if (b.is(Biomes.DARK_FOREST) || b.is(Biomes.DEEP_DARK) || b.is(Biomes.SOUL_SAND_VALLEY))
            w[Power.SHADOW.ordinal()] += BONUS;

        int total = 0;
        for (int x : w)
            total += x;
        int r = p.getRandom().nextInt(total);
        int idx = 0;
        while (r >= w[idx]) {
            r -= w[idx];
            idx++;
        }

        Power chosen = Power.byIndex(idx);
        data.unlock(chosen);
        data.setPower(idx);
        data.setInitialized();

        PacketDistributor.sendToPlayer(p, new RollPayload(idx));
        CHOOSING.add(p.getUUID());
        WorldEffects.later(p.serverLevel(), RollPayload.endTick(idx) + 20, () -> CHOOSING.remove(p.getUUID()));
        WorldEffects.later(p.serverLevel(), RollPayload.revealTick(idx), () -> {
            if (!p.isAlive())
                return;
            p.sendSystemMessage(Component.translatable("msg.vaeltrix.start_power", chosen.displayName()));
            unlockAnimation(p.serverLevel(), p, chosen);
        });
    }

    public static void useCore(ServerPlayer p, Power power) {
        PlayerPowers data = p.getData(ModAttachments.POWERS);
        if (data.isUnlocked(power)) {
            p.displayClientMessage(Component.translatable("msg.vaeltrix.core_lost", power.displayName()), true);
            lostAnimation(p.serverLevel(), p, power);
            return;
        }
        data.unlock(power);
        data.sync(p);
        p.displayClientMessage(Component.translatable("msg.vaeltrix.unlocked", power.displayName()), true);
        unlockAnimation(p.serverLevel(), p, power);
        checkAllUnlocked(p, data, true);
    }

    public static void startRitual(ServerPlayer user, BlockPos altar, ItemStack shackle) {
        ServerLevel level = user.serverLevel();

        if (ACTIVE_RITUALS.contains(altar.asLong())) {
            user.displayClientMessage(Component.translatable("ritual.vaeltrix.busy"), true);
            return;
        }

        CompoundTag tag = shackle.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!tag.hasUUID("captured")) {
            user.displayClientMessage(Component.translatable("ritual.vaeltrix.no_captive"), true);
            return;
        }
        ServerPlayer target = level.getServer().getPlayerList().getPlayer(tag.getUUID("captured"));
        if (target == null || !target.isAlive() || target.serverLevel() != level) {
            user.displayClientMessage(Component.translatable("ritual.vaeltrix.target_far"), true);
            return;
        }

        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class,
                new AABB(altar.above()).inflate(1.5, 1.0, 1.5));
        Power chosen = null;
        for (Power pw : Power.values()) {
            if (countItems(items, Vaeltrix.CORE.get(pw).get()) >= RITUAL_CORES) {
                chosen = pw;
                break;
            }
        }
        if (chosen == null || countItems(items, Items.ENDER_PEARL) < RITUAL_PEARLS) {
            user.displayClientMessage(Component.translatable("ritual.vaeltrix.missing",
                    RITUAL_CORES, RITUAL_PEARLS), true);
            return;
        }

        final Power power = chosen;
        final boolean success = target.getData(ModAttachments.POWERS).canLose(power);

        takeItems(items, Vaeltrix.CORE.get(power).get(), success ? RITUAL_CORES : RITUAL_CORES / 2);
        takeItems(items, Items.ENDER_PEARL, success ? RITUAL_PEARLS : RITUAL_PEARLS / 2);
        if (success)
            shackle.shrink(1);

        ACTIVE_RITUALS.add(altar.asLong());

        final Vec3 base = Vec3.atBottomCenterOf(altar).add(0, 0.75, 0);
        SpellFx.at(level, FxType.RITUAL, base, power.ordinal() + (success ? 0 : 10));
        target.connection.teleport(base.x, base.y, base.z, target.getYRot(), target.getXRot());
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, RITUAL_TICKS + 20, 9, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.JUMP, RITUAL_TICKS + 20, 128, false, false));
        level.playSound(null, altar, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.2f, 0.7f);

        for (int i = 0; i < RITUAL_TICKS; i++) {
            final int k = i;
            WorldEffects.later(level, k, () -> {
                if (!target.isAlive())
                    return;
                double t = k / (double) RITUAL_TICKS;
                if (k % 5 == 0 && target.position().distanceToSqr(base) > 0.25)
                    target.connection.teleport(base.x, base.y, base.z, target.getYRot(), target.getXRot());
                if (k % 10 == 0)
                    level.playSound(null, altar, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 1f,
                            0.6f + (float) t);
            });
        }

        WorldEffects.later(level, RITUAL_TICKS, () -> {
            ACTIVE_RITUALS.remove(altar.asLong());
            target.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            target.removeEffect(MobEffects.JUMP);
            if (!target.isAlive())
                return;

            if (success) {
                PlayerPowers td = target.getData(ModAttachments.POWERS);
                if (td.lose(power)) {
                    td.sync(target);
                    level.playSound(null, altar, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 1f, 0.5f);
                    lostAnimation(level, target, power);
                    target.sendSystemMessage(Component.translatable("ritual.vaeltrix.lost", power.displayName()));
                    if (user.isAlive()) {
                        PlayerPowers ud = user.getData(ModAttachments.POWERS);
                        if (ud.isUnlocked(power)) {
                            user.displayClientMessage(Component.translatable("ritual.vaeltrix.success_dup",
                                    target.getDisplayName(), power.displayName()), true);
                        } else {
                            ud.unlock(power);
                            ud.sync(user);
                            user.displayClientMessage(Component.translatable("ritual.vaeltrix.stolen",
                                    target.getDisplayName(), power.displayName()), true);
                            unlockAnimation(user.serverLevel(), user, power);
                            checkAllUnlocked(user, ud, true);
                        }
                    }
                    return;
                }
            }
            level.playSound(null, altar, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1.2f, 0.6f);
            level.playSound(null, altar, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1f, 0.7f);
            user.displayClientMessage(Component.translatable("ritual.vaeltrix.fail"), true);
            target.displayClientMessage(Component.translatable("ritual.vaeltrix.fail_target"), true);
        });
    }

    public static void mergeEssences(ServerPlayer p) {
        var inv = p.getInventory();
        for (Power power : Power.values()) {
            Item essence = Vaeltrix.ESSENCE.get(power).get();
            int count = 0;
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack s = inv.getItem(i);
                if (s.is(essence))
                    count += s.getCount();
            }
            if (count < 4)
                continue;

            int cores = count / 4;
            int remove = cores * 4;
            for (int i = 0; i < inv.getContainerSize() && remove > 0; i++) {
                ItemStack s = inv.getItem(i);
                if (s.is(essence)) {
                    int n = Math.min(remove, s.getCount());
                    s.shrink(n);
                    remove -= n;
                }
            }
            ItemStack core = new ItemStack(Vaeltrix.CORE.get(power).get(), cores);
            inv.add(core);
            if (!core.isEmpty())
                p.drop(core, false);

            ServerLevel level = p.serverLevel();
            sound(level, p, SoundEvents.PLAYER_LEVELUP, 1.2f);
            level.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 25, 0.4, 0.6, 0.4, 0.05);
            p.displayClientMessage(Component.translatable("msg.vaeltrix.core_forged", power.displayName()), true);
        }
    }

    private static SoundEvent powerSound(Power power) {
        return switch (power) {
            case FIRE -> SoundEvents.DRAGON_FIREBALL_EXPLODE;
            case WATER -> SoundEvents.GENERIC_SPLASH;
            case AIR -> SoundEvents.WIND_CHARGE_BURST.value();
            case ROCK -> SoundEvents.ANVIL_LAND;
            case PLANT -> SoundEvents.BONE_MEAL_USE;
            case PSYCHIC -> SoundEvents.EVOKER_CAST_SPELL;
            case ICE -> SoundEvents.PLAYER_HURT_FREEZE;
            case LIGHTNING -> SoundEvents.LIGHTNING_BOLT_IMPACT;
            case SHADOW -> SoundEvents.ENDERMAN_TELEPORT;
        };
    }

    private static void unlockAnimation(ServerLevel level, ServerPlayer p, Power power) {
        ANIM_END.put(p.getUUID(), level.getGameTime() + UNLOCK_ANIM_TICKS + 2);
        SpellFx.follow(level, FxType.UNLOCK, p, power.ordinal() + 1);
        sound(level, p, SoundEvents.BEACON_ACTIVATE, 1.4f);

        for (int i = 0; i < 40; i += 8) {
            final int k = i;
            WorldEffects.later(level, k, () -> {
                if (p.isAlive())
                    sound(level, p, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f + k / 40f * 1.1f);
            });
        }
        WorldEffects.later(level, 40, () -> {
            if (!p.isAlive())
                return;
            sound(level, p, SoundEvents.PLAYER_LEVELUP, 0.8f);
            sound(level, p, powerSound(power), 1f);
        });
    }

    private static void lostAnimation(ServerLevel level, ServerPlayer p, Power power) {
        SpellFx.follow(level, FxType.UNLOCK, p, -(power.ordinal() + 1));
        sound(level, p, SoundEvents.BEACON_DEACTIVATE, 0.8f);
        WorldEffects.later(level, 40, () -> {
            if (p.isAlive())
                sound(level, p, SoundEvents.GLASS_BREAK, 0.7f);
        });
    }

    private static boolean fireBreath(ServerLevel level, ServerPlayer p) {
        sound(level, p, SoundEvents.FIRECHARGE_USE, 1f);
        sound(level, p, SoundEvents.BLAZE_SHOOT, 0.9f);
        Vec3 o = origin(p), d = p.getLookAngle();
        BlockHitResult hit = WorldEffects.rayBlock(p, 7, false);
        double reach = hit != null ? hit.getLocation().distanceTo(o) : 7;
        SpellFx.play(level, FxType.FIRE_BREATH, o, d, (float) reach);
        for (LivingEntity e : cone(p, 7, 0.8)) {
            hurt(level, p, e, 4f);
            ignite(e, 100);
        }
        if (hit != null)
            WorldEffects.igniteAt(level, hit.getBlockPos(), hit.getDirection(), p);
        return true;
    }

    private static boolean fireNova(ServerLevel level, ServerPlayer p) {
        sound(level, p, SoundEvents.FIRECHARGE_USE, 0.6f);
        sound(level, p, SoundEvents.DRAGON_FIREBALL_EXPLODE, 1f);
        SpellFx.at(level, FxType.FIRE_NOVA, p.position(), (float) SpellShapes.FIRE_NOVA_RADIUS);
        WorldEffects.scatterFire(level, p.blockPosition(), 4, 0.25, p);
        for (LivingEntity e : around(p, SpellShapes.FIRE_NOVA_RADIUS)) {
            hurt(level, p, e, 5f);
            ignite(e, 120);
            shove(e, away(p, e), 0.8, 0.3);
        }
        return true;
    }

    private static boolean waterJet(ServerLevel level, ServerPlayer p) {
        sound(level, p, SoundEvents.GENERIC_SPLASH, 1f);
        sound(level, p, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 1.2f);
        Vec3 o = origin(p), d = p.getLookAngle();
        BlockHitResult hit = WorldEffects.rayBlock(p, 9, true);
        double reach = hit != null ? hit.getLocation().distanceTo(o) : 9;
        SpellFx.play(level, FxType.WATER_JET, o, d, (float) (hit != null ? reach : -reach));
        for (LivingEntity e : cone(p, 9, 0.9)) {
            hurt(level, p, e, 3f);
            e.clearFire();
            shove(e, p.getLookAngle(), 1.0, 0.2);
        }
        for (double t = 1; t <= reach; t += 1.5)
            WorldEffects.quench(level, o.add(d.scale(t)), 1);
        if (hit != null)
            WorldEffects.quench(level, hit.getLocation(), 2);
        return true;
    }

    private static boolean tidalHeal(ServerLevel level, ServerPlayer p) {
        sound(level, p, SoundEvents.GENERIC_SPLASH, 0.8f);
        p.heal(8f);
        p.clearFire();
        for (LivingEntity e : around(p, SpellShapes.TIDAL_RADIUS)) {
            hurt(level, p, e, 3f);
            e.clearFire();
            shove(e, away(p, e), 0.6, 0.2);
        }
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
        WorldEffects.quench(level, p.position(), 3);
        SpellFx.follow(level, FxType.TIDAL_HEAL, p, (float) SpellShapes.TIDAL_RADIUS);
        return true;
    }

    private static boolean airGust(ServerLevel level, ServerPlayer p) {
        sound(level, p, SoundEvents.BREEZE_WHIRL, 1.3f);
        sound(level, p, SoundEvents.WIND_CHARGE_BURST.value(), 0.6f);
        Vec3 o = origin(p), d = p.getLookAngle();
        SpellFx.play(level, FxType.AIR_GUST, o, d, 8);
        for (LivingEntity e : cone(p, 8, 0.6)) {
            hurt(level, p, e, 2f);
            shove(e, p.getLookAngle(), 1.3, 0.35);
        }
        return true;
    }

    private static boolean airLaunch(ServerLevel level, ServerPlayer p) {
        sound(level, p, SoundEvents.WIND_CHARGE_BURST.value(), 1f);
        SpellFx.at(level, FxType.AIR_LAUNCH, p.position(), 3);
        p.setDeltaMovement(p.getLookAngle().scale(1.2).add(0, 0.7, 0));
        p.hurtMarked = true;
        p.fallDistance = 0;
        WorldEffects.startGlide(p, 100);
        return true;
    }

    private static boolean rockSpikes(ServerLevel level, ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        if (flat.lengthSqr() < 1.0E-4)
            return false;
        final Vec3 dir = flat.normalize();
        final Vec3 start = p.position();
        sound(level, p, SoundEvents.STONE_BREAK, 0.8f);

        Set<LivingEntity> hit = new HashSet<>();
        for (int i = 2; i <= 11; i++) {
            final int step = i;
            WorldEffects.later(level, i - 2, () -> {
                BlockPos ground = WorldEffects.findGround(level, BlockPos.containing(start.add(dir.scale(step))));
                if (ground == null)
                    return;
                AABB box = new AABB(ground).inflate(0.8, 1.5, 0.8);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != p && e.isAlive())) {
                    if (hit.add(e)) {
                        hurt(level, p, e, 5f);
                        shove(e, Vec3.ZERO, 0, 0.6);
                    }
                }
                int placed = WorldEffects.pillar(level, ground, 2 + level.random.nextInt(3), 120, p);
                if (placed > 0)
                    SpellFx.at(level, FxType.ROCK_SPIKE, Vec3.atBottomCenterOf(ground), placed);
            });
        }
        return true;
    }

    private static boolean stoneSkin(ServerLevel level, ServerPlayer p) {
        sound(level, p, SoundEvents.STONE_BREAK, 0.7f);
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 1));
        p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 0));
        SpellFx.follow(level, FxType.STONE_SKIN, p, 200);

        for (SpellShapes.WallPoint wp : SpellShapes.wallPoints(p.position(), p.getLookAngle())) {
            BlockPos ground = WorldEffects.findGround(level, BlockPos.containing(wp.pos()));
            if (ground == null)
                continue;
            final BlockPos g = ground;
            WorldEffects.later(level, Math.abs(wp.w()) * 2, () -> {
                int placed = WorldEffects.pillar(level, g, SpellShapes.WALL_HEIGHT, 160, p);
                if (placed > 0)
                    SpellFx.at(level, FxType.ROCK_SPIKE, Vec3.atBottomCenterOf(g), placed);
            });
        }
        return true;
    }

    private static boolean vineBind(ServerLevel level, ServerPlayer p) {
        List<LivingEntity> targets = cone(p, 10, 0.95);
        if (targets.isEmpty())
            return false;
        sound(level, p, SoundEvents.BONE_MEAL_USE, 1f);
        Vec3 o = origin(p);
        for (LivingEntity e : targets) {
            hurt(level, p, e, 2f);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 4));
            e.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0));
            Vec3 to = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(o);
            SpellFx.play(level, FxType.VINE_LASH, o, to, (float) to.length());
            SpellFx.follow(level, FxType.VINE_WRAP, e, 70);
        }
        return true;
    }

    private static boolean bloom(ServerLevel level, ServerPlayer p) {
        sound(level, p, SoundEvents.BONE_MEAL_USE, 1f);
        p.heal(6f);
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0));
        for (LivingEntity e : around(p, SpellShapes.BLOOM_RADIUS)) {
            hurt(level, p, e, 2f);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
        }
        RandomSource rnd = level.random;
        int br = (int) SpellShapes.BLOOM_RADIUS;
        for (int i = 0; i < 10; i++) {
            BlockPos pos = p.blockPosition().offset(rnd.nextInt(2 * br + 1) - br, rnd.nextInt(3) - 1,
                    rnd.nextInt(2 * br + 1) - br);
            BoneMealItem.applyBonemeal(new ItemStack(Items.BONE_MEAL), level, pos, p);
        }
        SpellFx.follow(level, FxType.BLOOM, p, (float) SpellShapes.BLOOM_RADIUS);
        return true;
    }

    private static boolean chaosBlast(ServerLevel level, ServerPlayer p) {
        sound(level, p, SoundEvents.EVOKER_CAST_SPELL, 1f);
        Vec3 o = origin(p), d = p.getLookAngle();
        SpellFx.play(level, FxType.CHAOS_BLAST, o, d, 9);
        for (LivingEntity e : cone(p, 9, 0.5)) {
            hurt(level, p, e, 4f);
            shove(e, p.getLookAngle(), 1.6, 0.4);
        }
        return true;
    }

    private static final int HEX_TICKS = 50;
    private static final double HEX_DAMAGE_RADIUS = 1.8;

    private static boolean hex(ServerLevel level, ServerPlayer p) {
        BlockHitResult hit = WorldEffects.rayBlock(p, 10, false);
        final Vec3 center = (hit != null ? hit.getLocation()
                : p.getEyePosition().add(p.getLookAngle().scale(10))).add(0, 0.5, 0);
        final Vec3 floor = center.subtract(0, 0.5, 0);

        sound(level, p, SoundEvents.EVOKER_CAST_SPELL, 0.7f);
        SpellFx.at(level, FxType.HEX, floor, HEX_TICKS);

        for (int i = 0; i < HEX_TICKS; i++) {
            final int k = i;
            WorldEffects.later(level, k, () -> {
                if (k % 4 == 0)
                    sound(level, p, SoundEvents.PORTAL_AMBIENT, 1.5f);
                List<LivingEntity> inRange = level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(center, center).inflate(5),
                        e -> e != p && e.isAlive() && !e.isSpectator());
                for (LivingEntity e : inRange) {
                    if (e.getType().is(Tags.EntityTypes.BOSSES))
                        continue;
                    Vec3 toCenter = center.subtract(e.getBoundingBox().getCenter());
                    e.setDeltaMovement(toCenter.scale(0.2));
                    e.hurtMarked = true;
                }
            });
        }

        WorldEffects.later(level, HEX_TICKS, () -> {
            sound(level, p, SoundEvents.GENERIC_EXPLODE.value(), 1.4f);
            List<LivingEntity> inCenter = level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(center, center).inflate(HEX_DAMAGE_RADIUS),
                    e -> e != p && e.isAlive() && !e.isSpectator()
                            && e.getBoundingBox().getCenter().distanceToSqr(center) <= HEX_DAMAGE_RADIUS
                                    * HEX_DAMAGE_RADIUS);
            for (LivingEntity e : inCenter) {
                hurt(level, p, e, 5f);
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
            }
        });
        return true;
    }

    private static boolean frostRay(ServerLevel level, ServerPlayer p) {
        sound(level, p, SoundEvents.PLAYER_HURT_FREEZE, 1.2f);
        sound(level, p, SoundEvents.GLASS_BREAK, 1.6f);
        Vec3 o = origin(p), d = p.getLookAngle();
        BlockHitResult hit = WorldEffects.rayBlock(p, 9, true);
        double reach = hit != null ? hit.getLocation().distanceTo(o) : 9;
        SpellFx.play(level, FxType.FROST_RAY, o, d, (float) (hit != null ? reach : -reach));
        for (LivingEntity e : cone(p, 9, 0.9)) {
            hurt(level, p, e, 3f);
            e.clearFire();
            e.setTicksFrozen(e.getTicksRequiredToFreeze() + 100);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 3));
        }
        for (double t = 1; t <= reach; t += 1.5)
            WorldEffects.freeze(level, o.add(d.scale(t)), 1);
        if (hit != null)
            WorldEffects.freeze(level, hit.getLocation(), 2);
        return true;
    }

    private static boolean iceBridge(ServerLevel level, ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        if (flat.lengthSqr() < 1.0E-4)
            return false;
        final Vec3 dir = flat.normalize();
        final BlockPos base = p.blockPosition().below();
        sound(level, p, SoundEvents.GLASS_BREAK, 1.4f);
        SpellFx.play(level, FxType.ICE_BRIDGE, p.position(), dir, 11);
        for (BridgeShape.Cell cell : BridgeShape.cells(base, dir)) {
            final BlockPos pos = cell.pos();
            final int step = cell.step();
            WorldEffects.later(level, step, () -> WorldEffects.iceAt(level, pos, 160 + step * 4, p));
        }
        return true;
    }

    private static boolean chainLightning(ServerLevel level, ServerPlayer p) {
        LivingEntity cur = null;
        for (LivingEntity e : cone(p, 14, 0.92))
            if (cur == null || e.distanceToSqr(p) < cur.distanceToSqr(p))
                cur = e;
        if (cur == null)
            return false;

        sound(level, p, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.5f);
        final Set<LivingEntity> hit = new HashSet<>();
        Vec3 from = origin(p);
        float dmg = 6f;
        for (int i = 0; i < 5 && cur != null; i++) {
            final LivingEntity target = cur;
            Vec3 to = target.position().add(0, target.getBbHeight() * 0.5, 0);
            Vec3 seg = to.subtract(from);
            SpellFx.play(level, FxType.LIGHTNING_ARC, from, seg, (float) seg.length());
            hit.add(target);
            hurt(level, p, target, dmg);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 3));
            dmg = Math.max(2f, dmg - 1f);
            from = to;

            cur = null;
            double best = 36;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(6),
                    e -> e != p && e.isAlive() && !e.isSpectator() && !hit.contains(e))) {
                double d = e.distanceToSqr(target);
                if (d < best) {
                    best = d;
                    cur = e;
                }
            }
        }
        return true;
    }

    private static boolean blink(ServerLevel level, ServerPlayer p) {
        Vec3 start = p.position();
        Vec3 look = p.getLookAngle();
        BlockHitResult hit = WorldEffects.rayBlock(p, 12, false);
        double max = hit != null ? Math.max(0, hit.getLocation().distanceTo(p.getEyePosition()) - 0.6) : 12;
        Vec3 dest = null;
        for (double d = max; d >= 2; d -= 0.5) {
            Vec3 target = start.add(look.scale(d));
            if (level.noCollision(p, p.getBoundingBox().move(target.subtract(start)))) {
                dest = target;
                break;
            }
        }
        if (dest == null)
            return false;

        sound(level, p, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.6f);
        SpellFx.play(level, FxType.LIGHTNING_BLINK, start, dest.subtract(start), (float) dest.distanceTo(start));
        p.connection.teleport(dest.x, dest.y, dest.z, p.getYRot(), p.getXRot());
        p.fallDistance = 0;
        sound(level, p, SoundEvents.ENDERMAN_TELEPORT, 1.5f);
        for (LivingEntity e : around(p, 2.5)) {
            hurt(level, p, e, 4f);
            shove(e, away(p, e), 0.5, 0.2);
        }
        return true;
    }

    private static boolean flash(ServerLevel level, ServerPlayer p) {
        sound(level, p, SoundEvents.BEACON_ACTIVATE, 1.8f);
        sound(level, p, SoundEvents.FIREWORK_ROCKET_BLAST, 1.2f);
        SpellFx.play(level, FxType.FLASH, origin(p), p.getLookAngle(), 9);
        for (LivingEntity e : cone(p, 9, 0.5)) {
            if (e instanceof TamableAnimal t && t.isOwnedBy(p))
                continue;
            hurt(level, p, e, e.getType().is(EntityTypeTags.UNDEAD) ? 6f : 2f);
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 140, 0));
        }
        return true;
    }

    private static boolean shadowVeil(ServerLevel level, ServerPlayer p) {
        sound(level, p, SoundEvents.ENDERMAN_TELEPORT, 0.7f);
        sound(level, p, SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f);
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 200, 0, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 0, false, false));
        for (LivingEntity e : around(p, SpellShapes.VEIL_RADIUS)) {
            boolean ally = e instanceof Player || (e instanceof TamableAnimal t && t.isOwnedBy(p));
            if (!ally)
                continue;
            e.heal(6f);
            e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0));
        }
        SpellFx.follow(level, FxType.SHADOW_VEIL, p, (float) SpellShapes.VEIL_RADIUS);
        return true;
    }

    private static Vec3 origin(ServerPlayer p) {
        return p.getEyePosition().subtract(0, 0.3, 0);
    }

    private static List<LivingEntity> cone(ServerPlayer p, double range, double minDot) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();

        return p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range), e -> {
            if (e == p || !e.isAlive() || e.isSpectator())
                return false;
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double d = to.length();
            return d > 0.01 && d <= range && to.scale(1.0 / d).dot(look) >= minDot;
        });
    }

    private static List<LivingEntity> around(ServerPlayer p, double radius) {
        return p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(radius),
                e -> e != p && e.isAlive() && !e.isSpectator() && e.distanceToSqr(p) <= radius * radius);
    }

    private static Vec3 away(ServerPlayer p, LivingEntity e) {
        Vec3 v = e.position().subtract(p.position());
        return new Vec3(v.x, 0, v.z).normalize();
    }

    private static void shove(LivingEntity e, Vec3 dir, double strength, double up) {
        e.setDeltaMovement(e.getDeltaMovement().add(dir.x * strength, up, dir.z * strength));
        e.hurtMarked = true;
    }

    private static void hurt(ServerLevel level, ServerPlayer p, LivingEntity e, float amount) {
        e.hurt(level.damageSources().indirectMagic(p, p), amount);
    }

    private static void ignite(LivingEntity e, int ticks) {
        e.setRemainingFireTicks(Math.max(e.getRemainingFireTicks(), ticks));
    }

    private static void sound(ServerLevel level, ServerPlayer p, SoundEvent sound, float pitch) {
        level.playSound(null, p.getX(), p.getY(), p.getZ(), sound, SoundSource.PLAYERS, 1.0f, pitch);
    }

    public static void checkAllUnlocked(ServerPlayer p, PlayerPowers data, boolean waitForAnimation) {
        if (!data.hasAll() || data.isAllCelebrated())
            return;
        data.setAllCelebrated(true);

        ServerLevel level = p.serverLevel();
        long delay = 0;
        if (waitForAnimation) {
            Long end = ANIM_END.get(p.getUUID());
            if (end != null)
                delay = Math.max(0, end - level.getGameTime());
        }
        WorldEffects.later(level, (int) delay, () -> {
            if (p.isAlive())
                allPowersAnimation(p);
        });
    }

    private static void allPowersAnimation(ServerPlayer p) {
        final ServerLevel level = p.serverLevel();
        SpellFx.follow(level, FxType.ALL_POWERS, p, 0);
        sound(level, p, SoundEvents.BEACON_ACTIVATE, 0.6f);
        sound(level, p, SoundEvents.END_PORTAL_SPAWN, 1.6f);

        for (int i = 0; i < ALL_ANIM_TICKS; i += 5) {
            final int k = i;
            WorldEffects.later(level, k, () -> {
                if (p.isAlive())
                    sound(level, p, SoundEvents.AMETHYST_BLOCK_CHIME, 0.6f + (float) k / ALL_ANIM_TICKS * 1.4f);
            });
        }

        WorldEffects.later(level, ALL_ANIM_TICKS, () -> {
            if (!p.isAlive())
                return;
            ServerLevel lv = p.serverLevel();
            sound(lv, p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f);
            sound(lv, p, SoundEvents.ENDER_DRAGON_GROWL, 1.2f);
            sound(lv, p, SoundEvents.TOTEM_USE, 1.0f);
            sound(lv, p, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.8f);

            p.connection.send(new ClientboundSetTitlesAnimationPacket(5, 40, 15));
            p.connection.send(new ClientboundSetTitleTextPacket(
                    Component.translatable("title.vaeltrix.all_unlocked")));
            p.connection.send(new ClientboundSetSubtitleTextPacket(
                    Component.translatable("subtitle.vaeltrix.all_unlocked")));
            lv.getServer().getPlayerList().broadcastSystemMessage(
                    Component.translatable("msg.vaeltrix.all_unlocked_broadcast", p.getDisplayName()), false);
        });
    }
}