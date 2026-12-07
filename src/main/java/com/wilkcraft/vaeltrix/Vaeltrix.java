package com.wilkcraft.vaeltrix;

import com.wilkcraft.vaeltrix.ability.Abilities;
import com.wilkcraft.vaeltrix.data.Power;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import java.util.List;

import java.util.EnumMap;
import java.util.Map;

@Mod(Vaeltrix.MODID)
public class Vaeltrix {
    public static final String MODID = "vaeltrix";

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredBlock<Block> RITUAL_ALTAR = BLOCKS.registerBlock("ritual_altar",
            RitualAltarBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(3.5f, 1200f)
                    .requiresCorrectToolForDrops().lightLevel(s -> 7).noOcclusion().sound(SoundType.STONE));
    public static final DeferredItem<? extends Item> RITUAL_ALTAR_ITEM = ITEMS.registerSimpleBlockItem("ritual_altar",
            RITUAL_ALTAR);
    public static final DeferredItem<? extends Item> VOID_SHACKLE = ITEMS.registerItem("void_shackle",
            ShackleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final Map<Power, DeferredItem<? extends Item>> ESSENCE = new EnumMap<>(Power.class);
    public static final Map<Power, DeferredItem<? extends Item>> CORE = new EnumMap<>(Power.class);

    static {
        for (Power p : Power.values()) {
            ESSENCE.put(p, ITEMS.registerSimpleItem("essence_" + p.id,
                    new Item.Properties().rarity(Rarity.UNCOMMON)));
            CORE.put(p, ITEMS.registerItem("core_" + p.id, props -> new CoreItem(props, p),
                    new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
        }
    }

    public enum HudPos {
        TOP_LEFT, TOP_RIGHT, HOTBAR_LEFT, HOTBAR_RIGHT
    }

    public static final ModConfigSpec CLIENT_SPEC;
    public static final ModConfigSpec.EnumValue<HudPos> HUD_POSITION;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        HUD_POSITION = b.translation("vaeltrix.configuration.hudPosition")
                .defineEnum("hudPosition", HudPos.TOP_LEFT);
        CLIENT_SPEC = b.build();
    }

    public Vaeltrix(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, CLIENT_SPEC);
        ModAttachments.ATTACHMENTS.register(modBus);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        TABS.register(modBus);
    }

    public static class CoreItem extends Item {
        private final Power power;

        public CoreItem(Properties props, Power power) {
            super(props);
            this.power = power;
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            return true;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                if (Abilities.isChoosing(sp))
                    return InteractionResultHolder.fail(stack);
                Abilities.useCore(sp, power);
                stack.consume(1, player);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }

    public static class ShackleItem extends Item {
        public ShackleItem(Properties props) {
            super(props);
        }

        @Override
        public boolean isFoil(ItemStack stack) {
            CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
            return cd != null && cd.contains("captured");
        }

        @Override
        public InteractionResult interactLivingEntity(ItemStack stack, Player user, LivingEntity target,
                InteractionHand hand) {
            if (!(target instanceof Player))
                return InteractionResult.PASS;
            if (user.level().isClientSide)
                return InteractionResult.SUCCESS;

            ServerPlayer victim = (ServerPlayer) target;
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
                tag.putUUID("captured", victim.getUUID());
                tag.putString("captured_name", victim.getGameProfile().getName());
            });

            ServerLevel level = victim.serverLevel();
            level.playSound(null, victim.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1f, 0.6f);
            level.sendParticles(ParticleTypes.SOUL, victim.getX(), victim.getY() + 1, victim.getZ(),
                    20, 0.4, 0.7, 0.4, 0.03);
            user.displayClientMessage(Component.translatable("msg.vaeltrix.shackled", victim.getDisplayName()), true);
            victim.displayClientMessage(Component.translatable("msg.vaeltrix.shackled_target"), true);
            return InteractionResult.CONSUME;
        }

        @Override
        public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, List<Component> tip,
                TooltipFlag flag) {
            CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
            if (cd != null && cd.contains("captured_name"))
                tip.add(Component.translatable("tooltip.vaeltrix.captured",
                        cd.copyTag().getString("captured_name")));
        }
    }

    public static class RitualAltarBlock extends Block {
        private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 12, 16);

        public RitualAltarBlock(Properties props) {
            super(props);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return SHAPE;
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                Player player, InteractionHand hand, BlockHitResult hit) {
            if (!stack.is(VOID_SHACKLE.get()))
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (!level.isClientSide && player instanceof ServerPlayer sp)
                Abilities.startRitual(sp, pos, stack);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB,
            MODID);

    public static final java.util.function.Supplier<CreativeModeTab> MAIN_TAB = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.vaeltrix"))
                    .icon(() -> new ItemStack(RITUAL_ALTAR_ITEM.get()))
                    .displayItems((params, output) -> {
                        for (Power p : Power.values()) {
                            output.accept(ESSENCE.get(p).get());
                            output.accept(CORE.get(p).get());
                        }
                        output.accept(RITUAL_ALTAR_ITEM.get());
                        output.accept(VOID_SHACKLE.get());
                    })
                    .build());
}