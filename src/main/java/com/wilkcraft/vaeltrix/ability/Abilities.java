package com.wilkcraft.vaeltrix.ability;

import com.wilkcraft.vaeltrix.ModAttachments;
import com.wilkcraft.vaeltrix.Vaeltrix;
import com.wilkcraft.vaeltrix.data.PlayerPowers;
import com.wilkcraft.vaeltrix.data.Power;
import com.wilkcraft.vaeltrix.net.RollPayload;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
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
    public static final int UNLOCK_ANIM_TICKS = 40, ALL_ANIM_TICKS = 50;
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

    private static ParticleOptions powerParticle(Power power) {
        return switch (power) {
            case FIRE -> Fx.EMBER;
            case WATER -> Fx.AQUA;
            case AIR -> ParticleTypes.CLOUD;
            case ROCK -> new BlockParticleOption(ParticleTypes.DUST_PILLAR, Blocks.STONE.defaultBlockState());
            case PLANT -> Fx.LEAF;
            case PSYCHIC -> Fx.PSY;
        };
    }

    public static void handle(ServerPlayer player, int action) {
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
        final ParticleOptions pt = powerParticle(power);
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
                Fx.spiral(level, base, 2.0 - 1.2 * t, 2.4, k * 0.6, pt);
                Fx.spiral(level, base, 2.0 - 1.2 * t, 2.4, k * 0.6 + Math.PI, ParticleTypes.ENCHANT);
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, base.x, base.y + 1, base.z, 4, 0.5, 0.7, 0.5, 0.05);
                if (k % 10 == 0) {
                    Fx.ring(level, base.add(0, 0.3, 0), 2.2 - 1.4 * t, pt);
                    level.playSound(null, altar, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 1f,
                            0.6f + (float) t);
                }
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
                    level.sendParticles(ParticleTypes.FLASH, base.x, base.y + 1, base.z, 1, 0, 0, 0, 0);
                    level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, base.x, base.y + 0.5, base.z, 1, 0, 0, 0, 0);
                    Fx.shockwave(level, base.add(0, 0.2, 0), 5, pt);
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
            level.sendParticles(ParticleTypes.LARGE_SMOKE, base.x, base.y + 1, base.z, 40, 0.8, 0.8, 0.8, 0.03);
            level.sendParticles(ParticleTypes.SOUL, base.x, base.y + 1, base.z, 25, 0.6, 0.8, 0.6, 0.05);
            level.sendParticles(ParticleTypes.SMOKE, base.x, base.y + 0.2, base.z, 30, 1.2, 0.1, 1.2, 0.01);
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

    private static void unlockAnimation(ServerLevel level, ServerPlayer p, Power power) {
        final int duration = UNLOCK_ANIM_TICKS;
        ANIM_END.put(p.getUUID(), level.getGameTime() + duration + 2);
        final BlockParticleOption rock = new BlockParticleOption(ParticleTypes.DUST_PILLAR,
                Blocks.STONE.defaultBlockState());
        sound(level, p, SoundEvents.BEACON_ACTIVATE, 1.4f);

        for (int i = 0; i < duration; i++) {
            final int k = i;
            WorldEffects.later(level, k, () -> {
                if (!p.isAlive())
                    return;
                Vec3 b = p.position();
                double t = k / (double) duration;
                switch (power) {
                    case FIRE -> {
                        Fx.spiral(level, b, 1.8 - 1.2 * t, 2.6, k * 0.6, Fx.EMBER);
                        Fx.spiral(level, b, 1.8 - 1.2 * t, 2.6, k * 0.6 + Math.PI, ParticleTypes.FLAME);
                        if (k % 5 == 0) {
                            level.sendParticles(ParticleTypes.LAVA, b.x, b.y + 1, b.z, 3, 0.8, 0.4, 0.8, 0.1);
                            sound(level, p, SoundEvents.LAVA_POP, 0.8f + level.random.nextFloat() * 0.4f);
                        }
                    }
                    case WATER -> {
                        level.sendParticles(ParticleTypes.FALLING_WATER, b.x, b.y + 3, b.z, 12, 0.9, 0.2, 0.9, 0);
                        level.sendParticles(ParticleTypes.BUBBLE_POP, b.x, b.y + 0.3, b.z, 4, 0.5, 0.1, 0.5, 0.05);
                        if (k % 4 == 0)
                            Fx.ring(level, b.add(0, 0.1, 0), 0.4 + 2.2 * t, Fx.AQUA);
                        if (k % 8 == 0)
                            sound(level, p, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 1.2f);
                    }
                    case AIR -> {
                        Fx.spiral(level, b, 0.6 + 1.6 * t, 3.0, k * 0.9, ParticleTypes.CLOUD);
                        Fx.spiral(level, b, 0.4 + 1.2 * t, 3.0, k * 0.9 + Math.PI, ParticleTypes.CLOUD);
                        if (k % 10 == 0)
                            sound(level, p, SoundEvents.PHANTOM_SWOOP, 1.0f + (float) t);
                    }
                    case ROCK -> {
                        if (k % 4 == 0) {
                            for (int j = 0; j < 8; j++) {
                                double a = Math.PI * 2 * j / 8 + k * 0.1;
                                double r = 2.2 - 1.6 * t;
                                level.sendParticles(rock, b.x + Math.cos(a) * r, b.y + 0.2, b.z + Math.sin(a) * r,
                                        12, 0.2, 0.2, 0.2, 0.12);
                            }
                        }
                        if (k % 8 == 0)
                            sound(level, p, SoundEvents.STONE_BREAK, 0.6f + (float) t * 0.5f);
                    }
                    case PLANT -> {
                        Fx.spiral(level, b, 0.5 + 1.5 * t, 2.4, k * 0.5, Fx.LEAF);
                        Fx.spiral(level, b, 0.5 + 1.5 * t, 2.4, k * 0.5 + Math.PI, ParticleTypes.COMPOSTER);
                        level.sendParticles(ParticleTypes.CHERRY_LEAVES, b.x, b.y + 3, b.z, 2, 1.2, 0.3, 1.2, 0.01);
                        if (k % 10 == 0)
                            sound(level, p, SoundEvents.BONE_MEAL_USE, 1f);
                    }
                    case PSYCHIC -> {
                        Fx.spiral(level, b, 2.0 - 1.6 * t, 2.8, k * 0.7, Fx.PSY);
                        Fx.spiral(level, b, 2.0 - 1.6 * t, 2.8, k * 0.7 + Math.PI, ParticleTypes.ENCHANT);
                        level.sendParticles(ParticleTypes.REVERSE_PORTAL, b.x, b.y + 1, b.z, 6, 1.2, 1.0, 1.2, 0.05);
                        if (k % 10 == 0)
                            sound(level, p, SoundEvents.EVOKER_PREPARE_SUMMON, 1f);
                    }
                }
            });
        }

        WorldEffects.later(level, duration, () -> {
            Vec3 c = p.position().add(0, 0.2, 0);
            sound(level, p, SoundEvents.PLAYER_LEVELUP, 0.8f);
            level.sendParticles(ParticleTypes.FLASH, c.x, c.y + 1, c.z, 1, 0, 0, 0, 0);
            switch (power) {
                case FIRE -> {
                    Fx.shockwave(level, c, 5, ParticleTypes.FLAME);
                    Fx.shockwave(level, c.add(0, 0.1, 0), 5, Fx.EMBER);
                    level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + 1, c.z, 3, 0.8, 0.5, 0.8, 0);
                    sound(level, p, SoundEvents.DRAGON_FIREBALL_EXPLODE, 1f);
                }
                case WATER -> {
                    Fx.shockwave(level, c, 5, Fx.AQUA);
                    level.sendParticles(ParticleTypes.SPLASH, c.x, c.y + 1, c.z, 80, 0.8, 0.8, 0.8, 0.2);
                    sound(level, p, SoundEvents.GENERIC_SPLASH, 0.8f);
                }
                case AIR -> {
                    Fx.shockwave(level, c, 5, ParticleTypes.CLOUD);
                    level.sendParticles(ParticleTypes.GUST_EMITTER_LARGE, c.x, c.y, c.z, 1, 0, 0, 0, 0);
                    sound(level, p, SoundEvents.WIND_CHARGE_BURST.value(), 1f);
                }
                case ROCK -> {
                    Fx.shockwave(level, c, 5, rock);
                    level.sendParticles(rock, c.x, c.y, c.z, 80, 0.8, 0.3, 0.8, 0.25);
                    sound(level, p, SoundEvents.STONE_BREAK, 0.6f);
                    sound(level, p, SoundEvents.ANVIL_LAND, 0.6f);
                }
                case PLANT -> {
                    Fx.shockwave(level, c, 5, Fx.LEAF);
                    level.sendParticles(ParticleTypes.HAPPY_VILLAGER, c.x, c.y + 1, c.z, 50, 1.5, 1.0, 1.5, 0.05);
                    sound(level, p, SoundEvents.BONE_MEAL_USE, 1.3f);
                }
                case PSYCHIC -> {
                    Fx.shockwave(level, c, 5, Fx.PSY);
                    level.sendParticles(ParticleTypes.END_ROD, c.x, c.y + 1, c.z, 40, 0.5, 0.8, 0.5, 0.15);
                    sound(level, p, SoundEvents.EVOKER_CAST_SPELL, 1f);
                }
            }
        });
    }

    private static void lostAnimation(ServerLevel level, ServerPlayer p, Power power) {
        final int duration = 30;
        final ParticleOptions pt = powerParticle(power);
        sound(level, p, SoundEvents.BEACON_DEACTIVATE, 0.8f);

        for (int i = 0; i < duration; i++) {
            final int k = i;
            WorldEffects.later(level, k, () -> {
                if (!p.isAlive())
                    return;
                Vec3 b = p.position();
                double t = k / (double) duration;
                double h = 2.6 * (1 - t) + 0.2;
                Fx.spiral(level, b, 0.5 + 1.5 * t, h, -k * 0.7, pt);
                Fx.spiral(level, b, 0.5 + 1.5 * t, h, -k * 0.7 + Math.PI, ParticleTypes.SMOKE);
                level.sendParticles(ParticleTypes.SOUL, b.x, b.y + 0.5 + t, b.z, 2, 0.4, 0.3, 0.4, 0.02);
                if (k % 10 == 0)
                    sound(level, p, SoundEvents.ZOMBIE_VILLAGER_CURE, 0.5f + (float) t * 0.3f);
            });
        }

        WorldEffects.later(level, duration, () -> {
            Vec3 c = p.position();
            sound(level, p, SoundEvents.GLASS_BREAK, 0.7f);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y + 1, c.z, 30, 0.6, 0.8, 0.6, 0.03);
            level.sendParticles(ParticleTypes.SOUL, c.x, c.y + 1, c.z, 20, 0.5, 0.8, 0.5, 0.06);
            level.sendParticles(pt, c.x, c.y + 0.5, c.z, 40, 0.8, 0.5, 0.8, 0.15);
        });
    }

    private static boolean fireBreath(ServerLevel level, ServerPlayer p) {
        sound(level, p, SoundEvents.FIRECHARGE_USE, 1f);
        sound(level, p, SoundEvents.BLAZE_SHOOT, 0.9f);
        Vec3 o = origin(p), d = p.getLookAngle();
        Fx.stream(level, o, d, 7, ParticleTypes.FLAME, 0.35);
        Fx.stream(level, o, d, 7, ParticleTypes.SMALL_FLAME, 0.2);
        Fx.stream(level, o, d, 7, ParticleTypes.LARGE_SMOKE, 0.1);
        Fx.helix(level, o, d, 7, 0.7, 3, Fx.EMBER);
        for (LivingEntity e : cone(p, 7, 0.8)) {
            hurt(level, p, e, 4f);
            ignite(e, 100);
        }
        BlockHitResult hit = WorldEffects.rayBlock(p, 7, false);
        if (hit != null) {
            WorldEffects.igniteAt(level, hit.getBlockPos(), hit.getDirection(), p);
            Fx.burst(level, hit.getLocation(), ParticleTypes.FLAME, 15, 0.08);
            Fx.burst(level, hit.getLocation(), ParticleTypes.LAVA, 6, 0.1);
        }
        return true;
    }

    private static boolean fireNova(ServerLevel level, ServerPlayer p) {
        sound(level, p, SoundEvents.FIRECHARGE_USE, 0.6f);
        sound(level, p, SoundEvents.DRAGON_FIREBALL_EXPLODE, 1f);
        Vec3 c = p.position().add(0, 0.2, 0);
        Fx.shockwave(level, c, 5, ParticleTypes.FLAME);
        Fx.shockwave(level, c.add(0, 0.1, 0), 5, Fx.EMBER);
        level.sendParticles(ParticleTypes.LAVA, p.getX(), p.getY() + 1, p.getZ(), 25, 2, 0.5, 2, 0.1);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, p.getX(), p.getY() + 1, p.getZ(), 20, 1.5, 0.5, 1.5, 0.05);
        WorldEffects.scatterFire(level, p.blockPosition(), 4, 0.25, p);
        for (LivingEntity e : around(p, 5)) {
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
        Fx.stream(level, o, d, 9, ParticleTypes.SPLASH, 0.5);
        Fx.stream(level, o, d, 9, ParticleTypes.FALLING_WATER, 0.3);
        Fx.helix(level, o, d, 9, 0.5, 4, Fx.AQUA);
        for (LivingEntity e : cone(p, 9, 0.9)) {
            hurt(level, p, e, 3f);
            e.clearFire();
            shove(e, p.getLookAngle(), 1.0, 0.2);
        }
        BlockHitResult hit = WorldEffects.rayBlock(p, 9, true);
        double reach = hit != null ? hit.getLocation().distanceTo(o) : 9;
        for (double t = 1; t <= reach; t += 1.5)
            WorldEffects.quench(level, o.add(d.scale(t)), 1);
        if (hit != null) {
            WorldEffects.quench(level, hit.getLocation(), 2);
            Fx.burst(level, hit.getLocation(), ParticleTypes.SPLASH, 25, 0.2);
        }
        return true;
    }

    private static boolean tidalHeal(ServerLevel level, ServerPlayer p) {
        sound(level, p, SoundEvents.GENERIC_SPLASH, 0.8f);
        p.heal(8f);
        p.clearFire();
        for (LivingEntity e : around(p, 4)) {
            hurt(level, p, e, 3f);
            e.clearFire();
            shove(e, away(p, e), 0.6, 0.2);
        }
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
        WorldEffects.quench(level, p.position(), 3);
        Fx.shockwave(level, p.position().add(0, 0.2, 0), 3, Fx.AQUA);
        for (int i = 0; i < 14; i++) {
            final int k = i;
            WorldEffects.later(level, k, () -> {
                Fx.spiral(level, p.position(), 1.0, 2.2, k * 0.7, Fx.AQUA);
                Fx.spiral(level, p.position(), 0.7, 2.2, k * 0.7 + Math.PI, ParticleTypes.BUBBLE_POP);
            });
        }
        level.sendParticles(ParticleTypes.SPLASH, p.getX(), p.getY() + 1, p.getZ(), 60, 0.6, 0.8, 0.6, 0.1);
        return true;
    }

    private static boolean airGust(ServerLevel level, ServerPlayer p) {
        sound(level, p, SoundEvents.PHANTOM_SWOOP, 1.2f);
        Vec3 o = origin(p), d = p.getLookAngle();
        Fx.stream(level, o, d, 8, ParticleTypes.CLOUD, 0.5);
        Fx.helix(level, o, d, 8, 0.8, 3, ParticleTypes.CLOUD);
        for (int t = 2; t <= 8; t += 3) {
            level.sendParticles(ParticleTypes.GUST_EMITTER_SMALL, o.x + d.x * t, o.y + d.y * t, o.z + d.z * t, 1, 0, 0,
                    0, 0);
        }
        for (LivingEntity e : cone(p, 8, 0.6)) {
            hurt(level, p, e, 2f);
            shove(e, p.getLookAngle(), 1.3, 0.35);
        }
        return true;
    }

    private static boolean airLaunch(ServerLevel level, ServerPlayer p) {
        sound(level, p, SoundEvents.PHANTOM_SWOOP, 0.8f);
        sound(level, p, SoundEvents.WIND_CHARGE_BURST.value(), 1f);
        p.setDeltaMovement(p.getLookAngle().scale(1.2).add(0, 0.7, 0));
        p.hurtMarked = true;
        p.fallDistance = 0;
        WorldEffects.startGlide(p, 100);
        Fx.shockwave(level, p.position().add(0, 0.1, 0), 3, ParticleTypes.CLOUD);
        level.sendParticles(ParticleTypes.GUST_EMITTER_LARGE, p.getX(), p.getY() + 0.2, p.getZ(), 1, 0, 0, 0, 0);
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
        BlockParticleOption dustPillar = new BlockParticleOption(ParticleTypes.DUST_PILLAR,
                Blocks.STONE.defaultBlockState());
        for (int i = 2; i <= 11; i++) {
            final int step = i;
            WorldEffects.later(level, i - 2, () -> {
                BlockPos ground = WorldEffects.findGround(level, BlockPos.containing(start.add(dir.scale(step))));
                if (ground == null)
                    return;
                level.sendParticles(dustPillar, ground.getX() + 0.5, ground.getY() + 0.2, ground.getZ() + 0.5, 30, 0.4,
                        0.2, 0.4, 0.15);
                AABB box = new AABB(ground).inflate(0.8, 1.5, 0.8);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != p && e.isAlive())) {
                    if (hit.add(e)) {
                        hurt(level, p, e, 5f);
                        shove(e, Vec3.ZERO, 0, 0.6);
                    }
                }
                WorldEffects.pillar(level, ground, 2 + level.random.nextInt(3), 120, p);
            });
        }
        return true;
    }

    private static boolean stoneSkin(ServerLevel level, ServerPlayer p) {
        sound(level, p, SoundEvents.STONE_BREAK, 0.7f);
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 1));
        p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 0));
        BlockParticleOption dustPillar = new BlockParticleOption(ParticleTypes.DUST_PILLAR,
                Blocks.STONE.defaultBlockState());
        level.sendParticles(dustPillar, p.getX(), p.getY() + 0.2, p.getZ(), 60, 0.6, 0.3, 0.6, 0.2);

        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        if (flat.lengthSqr() > 1.0E-4) {
            Vec3 dir = flat.normalize();
            Vec3 side = new Vec3(-dir.z, 0, dir.x);
            Vec3 center = p.position().add(dir.scale(3));
            for (int w = -2; w <= 2; w++) {
                BlockPos ground = WorldEffects.findGround(level, BlockPos.containing(center.add(side.scale(w))));
                if (ground == null)
                    continue;
                final BlockPos g = ground;
                WorldEffects.later(level, Math.abs(w) * 2, () -> WorldEffects.pillar(level, g, 3, 160, p));
            }
        }
        return true;
    }

    private static boolean vineBind(ServerLevel level, ServerPlayer p) {
        List<LivingEntity> targets = cone(p, 10, 0.95);
        if (targets.isEmpty())
            return false;
        sound(level, p, SoundEvents.BONE_MEAL_USE, 1f);
        Vec3 o = origin(p), d = p.getLookAngle();
        Fx.stream(level, o, d, 10, ParticleTypes.SPORE_BLOSSOM_AIR, 0.15);
        Fx.helix(level, o, d, 10, 0.6, 4, Fx.LEAF);
        for (LivingEntity e : targets) {
            hurt(level, p, e, 2f);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 4));
            e.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0));
            for (int i = 0; i < 12; i++) {
                final int k = i;
                WorldEffects.later(level, k, () -> {
                    Fx.spiral(level, e.position(), 0.7, e.getBbHeight(), k * 0.8, Fx.LEAF);
                    Fx.spiral(level, e.position(), 0.7, e.getBbHeight(), k * 0.8 + Math.PI, ParticleTypes.COMPOSTER);
                });
            }
        }
        return true;
    }

    private static boolean bloom(ServerLevel level, ServerPlayer p) {
        sound(level, p, SoundEvents.BONE_MEAL_USE, 1f);
        p.heal(6f);
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0));
        for (LivingEntity e : around(p, 4)) {
            hurt(level, p, e, 2f);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2));
        }
        RandomSource rnd = level.random;
        for (int i = 0; i < 10; i++) {
            BlockPos pos = p.blockPosition().offset(rnd.nextInt(9) - 4, rnd.nextInt(3) - 1, rnd.nextInt(9) - 4);
            BoneMealItem.applyBonemeal(new ItemStack(Items.BONE_MEAL), level, pos, p);
        }
        Fx.shockwave(level, p.position().add(0, 0.2, 0), 4, Fx.LEAF);
        level.sendParticles(ParticleTypes.CHERRY_LEAVES, p.getX(), p.getY() + 2, p.getZ(), 30, 2, 1, 2, 0.02);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 40, 2, 0.8, 2, 0.05);
        return true;
    }

    private static boolean chaosBlast(ServerLevel level, ServerPlayer p) {
        sound(level, p, SoundEvents.EVOKER_CAST_SPELL, 1f);
        Vec3 o = origin(p), d = p.getLookAngle();
        Fx.helix(level, o, d, 9, 0.7, 5, Fx.PSY);
        Fx.stream(level, o, d, 9, ParticleTypes.REVERSE_PORTAL, 0.4);
        line(level, o, d, 9, ParticleTypes.WITCH, 1, 0.2);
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

        for (int i = 0; i < HEX_TICKS; i++) {
            final int k = i;
            WorldEffects.later(level, k, () -> {
                double t = (k % 12) / 12.0;
                Fx.spiral(level, floor, 3.0 - 2.5 * t, 2.0, k * 0.8, Fx.PSY);
                Fx.spiral(level, floor, 3.0 - 2.5 * t, 2.0, k * 0.8 + Math.PI, ParticleTypes.REVERSE_PORTAL);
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
            Fx.shockwave(level, floor.add(0, 0.2, 0), 4, Fx.PSY);
            level.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, 30, 0.4, 0.4, 0.4, 0.2);
            level.sendParticles(ParticleTypes.FLASH, center.x, center.y, center.z, 1, 0, 0, 0, 0);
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
                level.sendParticles(ParticleTypes.END_ROD, e.getX(), e.getY() + e.getBbHeight() / 2,
                        e.getZ(), 10, 0.3, 0.3, 0.3, 0.1);
            }
        });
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

    private static void line(ServerLevel level, Vec3 from, Vec3 dir, double length,
            ParticleOptions particle, int count, double spread) {
        for (double t = 1; t <= length; t += 0.5) {
            Vec3 pos = from.add(dir.scale(t));
            level.sendParticles(particle, pos.x, pos.y, pos.z, count, spread, spread, spread, 0.02);
        }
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
        final int duration = ALL_ANIM_TICKS;
        final Power[] all = Power.values();
        final ServerLevel start = p.serverLevel();
        sound(start, p, SoundEvents.BEACON_ACTIVATE, 0.6f);
        sound(start, p, SoundEvents.END_PORTAL_SPAWN, 1.6f);

        for (int i = 0; i < duration; i++) {
            final int k = i;
            WorldEffects.later(start, k, () -> {
                if (!p.isAlive())
                    return;
                ServerLevel level = p.serverLevel();
                Vec3 b = p.position();
                double t = k / (double) duration;
                double rot = k * 0.8;

                for (int j = 0; j < all.length; j++) {
                    double phase = rot + j * Math.PI * 2 / all.length;
                    ParticleOptions pt = powerParticle(all[j]);

                    Fx.spiral(level, b, 3.0 * (1 - t) + 0.5, 2.8, phase, pt);

                    double ang = phase * 1.5;
                    double r = 2.2 * (1 - t * 0.6);
                    level.sendParticles(pt, b.x + Math.cos(ang) * r, b.y + 1 + Math.sin(k * 0.2 + j) * 0.8,
                            b.z + Math.sin(ang) * r, 2, 0.05, 0.05, 0.05, 0);
                }

                if (k % 4 == 0)
                    Fx.ring(level, b.add(0, 0.1, 0), 0.5 + 3.5 * t, powerParticle(all[(k / 4) % all.length]));

                level.sendParticles(ParticleTypes.END_ROD, b.x, b.y + 0.2, b.z, 1 + (int) (4 * t), 0.15, 0.1, 0.15,
                        0.08);
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, b.x, b.y + 1, b.z, 3, 1.0, 0.8, 1.0, 0.05);

                if (k % 5 == 0)
                    sound(level, p, SoundEvents.AMETHYST_BLOCK_CHIME, 0.6f + (float) t * 1.4f);
            });
        }

        WorldEffects.later(start, duration, () -> {
            if (!p.isAlive())
                return;
            ServerLevel level = p.serverLevel();
            Vec3 c = p.position().add(0, 0.2, 0);

            level.sendParticles(ParticleTypes.FLASH, c.x, c.y + 1, c.z, 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 1, c.z, 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, c.x, c.y + 1, c.z, 150, 0.6, 1.0, 0.6, 0.5);
            level.sendParticles(ParticleTypes.END_ROD, c.x, c.y + 0.5, c.z, 80, 0.3, 0.2, 0.3, 0.35);

            for (int j = 0; j < all.length; j++) {
                final ParticleOptions pt = powerParticle(all[j]);
                final Vec3 at = c.add(0, 0.1 * j, 0);
                WorldEffects.later(level, j * 2, () -> Fx.shockwave(level, at, 8, pt));
            }

            sound(level, p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f);
            sound(level, p, SoundEvents.ENDER_DRAGON_GROWL, 1.2f);
            sound(level, p, SoundEvents.TOTEM_USE, 1.0f);
            sound(level, p, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.8f);

            p.connection.send(new ClientboundSetTitlesAnimationPacket(5, 40, 15));
            p.connection.send(new ClientboundSetTitleTextPacket(
                    Component.translatable("title.vaeltrix.all_unlocked")));
            p.connection.send(new ClientboundSetSubtitleTextPacket(
                    Component.translatable("subtitle.vaeltrix.all_unlocked")));
            level.getServer().getPlayerList().broadcastSystemMessage(
                    Component.translatable("msg.vaeltrix.all_unlocked_broadcast", p.getDisplayName()), false);
        });
    }
}