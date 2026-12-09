package com.wilkcraft.vaeltrix.ability;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class WorldEffects {
  private WorldEffects() {
  }

  private static final Map<Long, UUID> OWN_FIRE = new ConcurrentHashMap<>();
  private static final Map<UUID, Long> FIRE_GRACE = new ConcurrentHashMap<>();

  public static void markOwnFire(ServerPlayer owner, BlockPos pos) {
    if (OWN_FIRE.size() > 4096)
      OWN_FIRE.clear();
    OWN_FIRE.put(pos.asLong(), owner.getUUID());
    FIRE_GRACE.put(owner.getUUID(), owner.serverLevel().getGameTime() + 600);
  }

  public static boolean isFireSafe(ServerPlayer p) {
    Long until = FIRE_GRACE.get(p.getUUID());
    if (until != null && p.serverLevel().getGameTime() <= until)
      return true;
    AABB b = p.getBoundingBox();
    for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(b.minX, b.minY, b.minZ),
        BlockPos.containing(b.maxX, b.maxY, b.maxZ))) {
      if (p.getUUID().equals(OWN_FIRE.get(pos.asLong())))
        return true;
    }
    return false;
  }

  public static BlockHitResult rayBlock(ServerPlayer p, double range, boolean includeFluids) {
    Vec3 from = p.getEyePosition();
    Vec3 to = from.add(p.getLookAngle().scale(range));
    BlockHitResult hit = p.level().clip(new ClipContext(from, to,
        ClipContext.Block.COLLIDER, includeFluids ? ClipContext.Fluid.ANY : ClipContext.Fluid.NONE, p));
    return hit.getType() == HitResult.Type.BLOCK ? hit : null;
  }

  public static boolean igniteAt(ServerLevel level, BlockPos hitPos, Direction face, ServerPlayer owner) {
    BlockState st = level.getBlockState(hitPos);

    if (st.hasProperty(BlockStateProperties.LIT) && !st.getValue(BlockStateProperties.LIT)
        && (st.getBlock() instanceof CampfireBlock || st.getBlock() instanceof CandleBlock)) {
      if (st.hasProperty(BlockStateProperties.WATERLOGGED) && st.getValue(BlockStateProperties.WATERLOGGED))
        return false;
      level.setBlock(hitPos, st.setValue(BlockStateProperties.LIT, true), Block.UPDATE_ALL);
      markOwnFire(owner, hitPos);
      return true;
    }
    if (st.getBlock() == Blocks.TNT) {
      Blocks.TNT.onCaughtFire(st, level, hitPos, face, null);
      level.setBlock(hitPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL_IMMEDIATE);
      return true;
    }

    BlockPos firePos = hitPos.relative(face);
    if (BaseFireBlock.canBePlacedAt(level, firePos, face)) {
      level.setBlock(firePos, BaseFireBlock.getState(level, firePos), Block.UPDATE_ALL);
      markOwnFire(owner, firePos);
      return true;
    }
    return false;
  }

  public static int scatterFire(ServerLevel level, BlockPos center, int radius, double chance, ServerPlayer owner) {
    int n = 0;
    for (int dx = -radius; dx <= radius; dx++) {
      for (int dz = -radius; dz <= radius; dz++) {
        if (dx * dx + dz * dz > radius * radius)
          continue;
        if (level.random.nextDouble() > chance)
          continue;
        BlockPos column = center.offset(dx, 0, dz);
        for (int dy = 2; dy >= -2; dy--) {
          BlockPos pos = column.above(dy);
          if (BaseFireBlock.canBePlacedAt(level, pos, Direction.UP)) {
            level.setBlock(pos, BaseFireBlock.getState(level, pos), Block.UPDATE_ALL);
            markOwnFire(owner, pos);
            n++;
            break;
          }
        }
      }
    }
    return n;
  }

  public static int quench(ServerLevel level, Vec3 point, int radius) {
    BlockPos c = BlockPos.containing(point);
    int changed = 0;
    for (BlockPos pos : BlockPos.betweenClosed(c.offset(-radius, -radius, -radius), c.offset(radius, radius, radius))) {
      BlockState st = level.getBlockState(pos);
      FluidState fs = st.getFluidState();
      if (fs.is(Fluids.LAVA) || fs.is(Fluids.FLOWING_LAVA)) {
        BlockState result = fs.isSource() ? Blocks.OBSIDIAN.defaultBlockState()
            : Blocks.COBBLESTONE.defaultBlockState();
        BlockPos at = pos.immutable();
        level.setBlock(at, result, Block.UPDATE_ALL);
        level.playSound(null, at, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.6f, 1.2f);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.getX() + 0.5, at.getY() + 1.0, at.getZ() + 0.5, 4, 0.25, 0.1,
            0.25, 0.02);
        level.sendParticles(ParticleTypes.CLOUD, at.getX() + 0.5, at.getY() + 1.0, at.getZ() + 0.5, 2, 0.25, 0.1, 0.25,
            0.02);
        changed++;
      } else if (st.getBlock() instanceof BaseFireBlock) {
        level.removeBlock(pos, false);
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5f, 1f);
        level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3, 0.2, 0.2, 0.2,
            0.02);
        changed++;
      } else if (st.hasProperty(BlockStateProperties.LIT) && st.getValue(BlockStateProperties.LIT)
          && (st.getBlock() instanceof CampfireBlock || st.getBlock() instanceof CandleBlock)) {
        level.setBlock(pos, st.setValue(BlockStateProperties.LIT, false), Block.UPDATE_ALL);
        changed++;
      }
    }
    return changed;
  }

  private static final Block[] SAPLINGS = {
      Blocks.OAK_SAPLING, Blocks.OAK_SAPLING, Blocks.BIRCH_SAPLING,
      Blocks.SPRUCE_SAPLING, Blocks.ACACIA_SAPLING, Blocks.CHERRY_SAPLING
  };

  public static boolean growTree(ServerLevel level, BlockPos pos) {
    BlockState sapling = SAPLINGS[level.random.nextInt(SAPLINGS.length)].defaultBlockState();
    if (!level.getBlockState(pos).canBeReplaced() || !sapling.canSurvive(level, pos))
      return false;

    BlockState ready = sapling.setValue(SaplingBlock.STAGE, 1);
    level.setBlock(pos, ready, Block.UPDATE_ALL);
    ((SaplingBlock) ready.getBlock()).advanceTree(level, pos, ready, level.random);

    level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, 20, 1.0,
        1.5, 1.0, 0.1);
    return true;
  }

  private static boolean isPlant(BlockState s) {
    return s.is(BlockTags.FLOWERS) || s.is(BlockTags.SAPLINGS) || s.is(BlockTags.REPLACEABLE)
        || (s.getBlock() instanceof BushBlock && !s.is(BlockTags.CROPS));
  }

  private static void clearPlant(ServerLevel level, BlockPos pos, BlockState s) {
    if (s.getBlock() instanceof DoublePlantBlock && s.hasProperty(DoublePlantBlock.HALF)) {
      BlockPos other = s.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
      if (level.getBlockState(other).is(s.getBlock()))
        level.destroyBlock(other, false);
    }
    level.destroyBlock(pos, false);
  }

  private static boolean pushEntitiesAway(ServerLevel level, BlockPos pos, ServerPlayer owner) {
    AABB cell = new AABB(pos);
    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, cell, Entity::isAlive)) {
      if (e == owner)
        return false;
      Vec3 dir = e.position().subtract(owner.position());
      dir = new Vec3(dir.x, 0, dir.z);
      if (dir.lengthSqr() < 1.0E-4) {
        Vec3 look = owner.getLookAngle();
        dir = new Vec3(look.x, 0, look.z);
      }
      if (dir.lengthSqr() < 1.0E-4)
        return false;
      dir = dir.normalize();

      boolean moved = false;
      for (double dist = 1.0; dist <= 3.0 && !moved; dist += 0.5) {
        for (int up = 0; up <= 1 && !moved; up++) {
          AABB box = e.getBoundingBox().move(dir.x * dist, up, dir.z * dist);
          if (!box.intersects(cell) && level.noCollision(e, box)) {
            e.teleportTo(e.getX() + dir.x * dist, e.getY() + up, e.getZ() + dir.z * dist);
            e.setDeltaMovement(e.getDeltaMovement().add(dir.x * 0.5, 0.15, dir.z * 0.5));
            e.hurtMarked = true;
            moved = true;
          }
        }
      }
      if (!moved)
        return false;
    }
    return true;
  }

  public static BlockPos findGround(Level level, BlockPos near) {
    for (int dy = 3; dy >= -3; dy--) {
      BlockPos pos = near.above(dy);
      BlockState st = level.getBlockState(pos);
      boolean free = st.isAir() || (isPlant(st) && st.getFluidState().isEmpty());
      if (free && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
        return pos;
      }
    }
    return null;
  }

  private record Temp(ServerLevel level, BlockPos pos, BlockState state, BlockState restore, long expire) {
  }

  public static final class TempData extends SavedData {
    private final Map<Long, Block> blocks = new HashMap<>();

    public static TempData get(ServerLevel level) {
      return level.getDataStorage().computeIfAbsent(
          new SavedData.Factory<>(TempData::new, TempData::load, DataFixTypes.LEVEL), "vaeltrix_temp_blocks");
    }

    private final Set<Long> water = new HashSet<>();

    private static TempData load(CompoundTag tag, HolderLookup.Provider registries) {
      TempData d = new TempData();
      ListTag list = tag.getList("blocks", Tag.TAG_COMPOUND);
      for (int i = 0; i < list.size(); i++) {
        CompoundTag e = list.getCompound(i);
        d.blocks.put(e.getLong("pos"), BuiltInRegistries.BLOCK.get(ResourceLocation.parse(e.getString("block"))));
        if (e.getBoolean("water"))
          d.water.add(e.getLong("pos"));
      }
      return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
      ListTag list = new ListTag();
      blocks.forEach((pos, block) -> {
        CompoundTag e = new CompoundTag();
        e.putLong("pos", pos);
        e.putString("block", BuiltInRegistries.BLOCK.getKey(block).toString());
        e.putBoolean("water", water.contains(pos));
        list.add(e);
      });
      tag.put("blocks", list);
      return tag;
    }

    void add(BlockPos pos, Block block, boolean wasWater) {
      blocks.put(pos.asLong(), block);
      if (wasWater)
        water.add(pos.asLong());
      else
        water.remove(pos.asLong());
      setDirty();
    }

    void remove(BlockPos pos) {
      water.remove(pos.asLong());
      if (blocks.remove(pos.asLong()) != null)
        setDirty();
    }
  }

  private static final List<Temp> TEMP_BLOCKS = new ArrayList<>();
  private static final Block[] ROCKS = { Blocks.STONE, Blocks.COBBLESTONE, Blocks.ANDESITE, Blocks.TUFF,
      Blocks.COBBLED_DEEPSLATE };

  private static BlockState randomRock(ServerLevel level) {
    return ROCKS[level.random.nextInt(ROCKS.length)].defaultBlockState();
  }

  public static boolean placeTemp(ServerLevel level, BlockPos pos, int lifeTicks, ServerPlayer owner) {
    return placeTemp(level, pos, lifeTicks, owner, randomRock(level));
  }

  public static boolean placeTemp(ServerLevel level, BlockPos pos, int lifeTicks, ServerPlayer owner,
      BlockState block) {
    BlockState cur = level.getBlockState(pos);
    boolean water = block.is(Blocks.PACKED_ICE)
        && ((cur.is(Blocks.WATER) && cur.getFluidState().isSource()) || cur.is(Blocks.FROSTED_ICE));
    boolean plant = isPlant(cur) && cur.getFluidState().isEmpty();
    if (!water) {
      if (!cur.isAir() && !cur.canBeReplaced() && !plant)
        return false;
      if (cur.getFluidState().isSource())
        return false;
    }
    if (!pushEntitiesAway(level, pos, owner))
      return false;
    if (plant)
      clearPlant(level, pos, cur);
    level.setBlock(pos, block, Block.UPDATE_ALL);
    BlockState restore = water ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
    TEMP_BLOCKS.add(new Temp(level, pos.immutable(), block, restore, level.getGameTime() + lifeTicks));
    TempData.get(level).add(pos, block.getBlock(), water);
    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block),
        pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.05);
    return true;
  }

  public static int pillar(ServerLevel level, BlockPos base, int height, int lifeTicks, ServerPlayer owner) {
    int placed = 0;
    for (int i = 0; i < height; i++) {
      if (placeTemp(level, base.above(i), lifeTicks + i * 4, owner))
        placed++;
      else
        break;
    }
    if (placed > 0) {
      level.playSound(null, base, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 1f,
          0.7f + level.random.nextFloat() * 0.3f);
    }
    return placed;
  }

  private static void removeTemp(Temp t) {
    if (t.level.getBlockState(t.pos).getBlock() == t.state.getBlock()) {
      t.level.setBlock(t.pos, t.restore, Block.UPDATE_ALL);
      t.level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, t.state),
          t.pos.getX() + 0.5, t.pos.getY() + 0.5, t.pos.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.05);
      t.level.playSound(null, t.pos, t.state.getSoundType(t.level, t.pos, null).getBreakSound(),
          SoundSource.BLOCKS, 0.5f, 0.8f);
    }
    TempData.get(t.level).remove(t.pos);
  }

  public static boolean isTemp(net.minecraft.world.level.LevelAccessor level, BlockPos pos) {
    if (TEMP_BLOCKS.isEmpty())
      return false;
    for (Temp t : TEMP_BLOCKS) {
      if (t.level == level && t.pos.equals(pos))
        return true;
    }
    return false;
  }

  public static void clearAll() {
    for (Temp t : TEMP_BLOCKS) {
      if (t.level.getBlockState(t.pos).getBlock() == t.state.getBlock())
        t.level.setBlock(t.pos, t.restore, Block.UPDATE_ALL);
      TempData.get(t.level).remove(t.pos);
    }
    TEMP_BLOCKS.clear();
    GLIDING.clear();
    GLIDE_START.clear();
    TASKS.clear();
    OWN_FIRE.clear();
    FIRE_GRACE.clear();
  }

  private static final Map<UUID, Integer> GLIDING = new ConcurrentHashMap<>();
  private static final Map<UUID, Integer> GLIDE_START = new ConcurrentHashMap<>();

  public static void startGlide(ServerPlayer p, int ticks) {
    GLIDING.put(p.getUUID(), ticks);
    GLIDE_START.put(p.getUUID(), p.tickCount);
    SpellFx.follow(p.serverLevel(), com.wilkcraft.vaeltrix.fx.FxType.AIR_GLIDE, p, ticks);
  }

  public static boolean isGliding(ServerPlayer p) {
    return GLIDING.containsKey(p.getUUID());
  }

  private static void stopGlide(ServerPlayer p) {
    GLIDING.remove(p.getUUID());
    GLIDE_START.remove(p.getUUID());
  }

  private static void tickGlide(ServerPlayer p) {
    Integer left = GLIDING.get(p.getUUID());
    if (left == null)
      return;

    int age = p.tickCount - GLIDE_START.getOrDefault(p.getUUID(), p.tickCount);
    if (left <= 0 || p.isShiftKeyDown() || p.isInWater() || !p.isAlive() || (p.onGround() && age > 5)) {
      if (left <= 0 && !p.onGround() && p.isAlive()) {
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, false, false));
      }
      stopGlide(p);
      return;
    }
    GLIDING.put(p.getUUID(), left - 1);

    Vec3 look = p.getLookAngle();
    Vec3 horiz = new Vec3(look.x, 0, look.z);
    if (horiz.lengthSqr() > 1.0E-4)
      horiz = horiz.normalize().scale(0.55);
    Vec3 m = p.getDeltaMovement();
    double nx = m.x + (horiz.x - m.x) * 0.15;
    double nz = m.z + (horiz.z - m.z) * 0.15;
    double ny = Math.max(m.y, -0.06) + (look.y > 0 ? look.y * 0.02 : 0);
    p.setDeltaMovement(nx, ny, nz);
    p.hurtMarked = true;
    p.fallDistance = 0;
  }

  private record Task(long runAt, Runnable action) {
  }

  private static final List<Task> TASKS = new ArrayList<>();

  public static void later(ServerLevel level, int delay, Runnable action) {
    TASKS.add(new Task(level.getGameTime() + delay, action));
  }

  public static void tick(net.minecraft.server.MinecraftServer server) {
    long now = server.overworld().getGameTime();

    if (!TASKS.isEmpty()) {
      List<Task> due = new ArrayList<>();
      for (Iterator<Task> it = TASKS.iterator(); it.hasNext();) {
        Task t = it.next();
        if (t.runAt <= now) {
          due.add(t);
          it.remove();
        }
      }
      for (Task t : due)
        t.action.run();
    }

    if (!TEMP_BLOCKS.isEmpty()) {
      for (Iterator<Temp> it = TEMP_BLOCKS.iterator(); it.hasNext();) {
        Temp t = it.next();
        if (t.level.getGameTime() >= t.expire) {
          removeTemp(t);
          it.remove();
        }
      }
    }

    for (ServerPlayer p : server.getPlayerList().getPlayers()) {
      if (isGliding(p))
        tickGlide(p);
    }
  }

  public static void cleanupOrphans(net.minecraft.server.MinecraftServer server) {
    for (ServerLevel level : server.getAllLevels()) {
      TempData d = TempData.get(level);
      for (Map.Entry<Long, Block> e : d.blocks.entrySet()) {
        BlockPos pos = BlockPos.of(e.getKey());
        if (level.getBlockState(pos).getBlock() == e.getValue())
          level.setBlock(pos, d.water.contains(e.getKey()) ? Blocks.WATER.defaultBlockState()
              : Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
      }
      if (!d.blocks.isEmpty()) {
        d.blocks.clear();
        d.water.clear();
        d.setDirty();
      }
    }
  }

  private static boolean frostWater(ServerLevel level, BlockPos pos) {
    BlockState st = level.getBlockState(pos);
    if (!st.is(Blocks.WATER) || !st.getFluidState().isSource())
      return false;
    level.setBlockAndUpdate(pos, Blocks.FROSTED_ICE.defaultBlockState());
    level.scheduleTick(pos, Blocks.FROSTED_ICE, Mth.nextInt(level.random, 60, 120));
    return true;
  }

  public static int freeze(ServerLevel level, Vec3 point, int radius) {
    BlockPos c = BlockPos.containing(point);
    int n = 0;
    for (BlockPos pos : BlockPos.betweenClosed(c.offset(-radius, -radius, -radius),
        c.offset(radius, radius, radius))) {
      if (frostWater(level, pos.immutable()))
        n++;
    }
    return n;
  }

  public static boolean iceAt(ServerLevel level, BlockPos pos, int lifeTicks, ServerPlayer owner) {
    return placeTemp(level, pos, lifeTicks, owner, Blocks.PACKED_ICE.defaultBlockState());
  }
}