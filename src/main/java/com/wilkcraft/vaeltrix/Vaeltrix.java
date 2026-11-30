package com.wilkcraft.vaeltrix;

import com.wilkcraft.vaeltrix.ability.Abilities;
import com.wilkcraft.vaeltrix.data.Power;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Map;

@Mod(Vaeltrix.MODID)
public class Vaeltrix {
    public static final String MODID = "vaeltrix";

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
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

    public Vaeltrix(IEventBus modBus) {
        ModAttachments.ATTACHMENTS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(Vaeltrix::addToCreativeTab);
    }

    private static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            for (Power p : Power.values()) {
                event.accept(ESSENCE.get(p));
                event.accept(CORE.get(p));
            }
        }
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
                Abilities.useCore(sp, power);
                stack.consume(1, player);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }
}