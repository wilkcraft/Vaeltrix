package com.wilkcraft.vaeltrix;

import com.wilkcraft.vaeltrix.data.PlayerPowers;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Vaeltrix.MODID);

    public static final Supplier<AttachmentType<PlayerPowers>> POWERS = ATTACHMENTS.register("powers",
            () -> AttachmentType.builder(PlayerPowers::new)
                    .serialize(PlayerPowers.CODEC)
                    .copyOnDeath()
                    .build());

    private ModAttachments() {}
}
