package com.wilkcraft.vaeltrix;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.wilkcraft.vaeltrix.ability.Abilities;
import com.wilkcraft.vaeltrix.data.PlayerPowers;
import com.wilkcraft.vaeltrix.data.Power;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.stream.Stream;

@EventBusSubscriber(modid = Vaeltrix.MODID)
public final class ModCommands {

  private static final SuggestionProvider<CommandSourceStack> POWER_SUGGESTIONS = (ctx, builder) -> {
    Stream<String> names = Stream.concat(
        Stream.of("all"),
        Stream.of(Power.values()).map(p -> p.id));
    return SharedSuggestionProvider.suggest(names, builder);
  };

  @SubscribeEvent
  public static void register(RegisterCommandsEvent event) {
    event.getDispatcher().register(Commands.literal("vaeltrix")
        .requires(src -> src.hasPermission(2))
        .then(Commands.literal("add")
            .then(Commands.argument("jugador", EntityArgument.player())
                .then(Commands.argument("poder", StringArgumentType.word())
                    .suggests(POWER_SUGGESTIONS)
                    .executes(ctx -> run(ctx, true)))))
        .then(Commands.literal("remove")
            .then(Commands.argument("jugador", EntityArgument.player())
                .then(Commands.argument("poder", StringArgumentType.word())
                    .suggests(POWER_SUGGESTIONS)
                    .executes(ctx -> run(ctx, false))))));
  }

  private static Power find(String id) {
    for (Power p : Power.values())
      if (p.id.equalsIgnoreCase(id))
        return p;
    return null;
  }

  private static int run(CommandContext<CommandSourceStack> ctx, boolean add) throws CommandSyntaxException {
    CommandSourceStack src = ctx.getSource();
    ServerPlayer target = EntityArgument.getPlayer(ctx, "jugador");
    String arg = StringArgumentType.getString(ctx, "poder");
    PlayerPowers data = target.getData(ModAttachments.POWERS);
    Component name = target.getDisplayName();

    if (arg.equalsIgnoreCase("all"))
      return add ? addAll(src, target, data, name) : removeAll(src, target, data, name);

    Power power = find(arg);
    if (power == null) {
      src.sendFailure(Component.translatable("cmd.vaeltrix.invalid_power", arg));
      return 0;
    }

    if (add) {
      if (data.isUnlocked(power)) {
        src.sendFailure(Component.translatable("cmd.vaeltrix.already_has", name, power.displayName()));
        return 0;
      }
      data.unlock(power);
      data.sync(target);
      Abilities.checkAllUnlocked(target, data, false);
      src.sendSuccess(() -> Component.translatable("cmd.vaeltrix.add_success", power.displayName(), name), true);
      target.sendSystemMessage(Component.translatable("cmd.vaeltrix.given", power.displayName()));
      return 1;
    }

    if (!data.isUnlocked(power)) {
      src.sendFailure(Component.translatable("cmd.vaeltrix.not_has", name, power.displayName()));
      return 0;
    }
    if (!data.lose(power)) {
      src.sendFailure(Component.translatable("cmd.vaeltrix.last_power", name));
      return 0;
    }
    data.sync(target);
    src.sendSuccess(() -> Component.translatable("cmd.vaeltrix.remove_success", power.displayName(), name), true);
    target.sendSystemMessage(Component.translatable("cmd.vaeltrix.taken", power.displayName()));
    return 1;
  }

  private static int addAll(CommandSourceStack src, ServerPlayer target, PlayerPowers data, Component name) {
    int given = 0;
    for (Power p : Power.values()) {
      if (!data.isUnlocked(p)) {
        data.unlock(p);
        given++;
      }
    }
    if (given == 0) {
      src.sendFailure(Component.translatable("cmd.vaeltrix.add_all_none", name));
      return 0;
    }
    data.sync(target);
    Abilities.checkAllUnlocked(target, data, false);
    src.sendSuccess(() -> Component.translatable("cmd.vaeltrix.add_all_success", name), true);
    target.sendSystemMessage(Component.translatable("cmd.vaeltrix.given_all"));
    return given;
  }

  private static int removeAll(CommandSourceStack src, ServerPlayer target, PlayerPowers data, Component name) {
    Power keep = data.power();
    int removed = 0;
    for (Power p : Power.values()) {
      if (p != keep && data.lose(p))
        removed++;
    }
    if (removed == 0) {
      src.sendFailure(Component.translatable("cmd.vaeltrix.remove_all_none", name));
      return 0;
    }
    data.sync(target);
    src.sendSuccess(() -> Component.translatable("cmd.vaeltrix.remove_all_success", name, keep.displayName()), true);
    target.sendSystemMessage(Component.translatable("cmd.vaeltrix.taken_all", keep.displayName()));
    return removed;
  }

  private ModCommands() {
  }
}