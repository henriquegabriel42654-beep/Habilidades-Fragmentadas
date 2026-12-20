package com.henriquegabriel.habilidades.client;

import com.henriquegabriel.habilidades.AljavaDaConfusao;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Tecla para trocar o modo da Aljava da Confusão (padrão: V). */
public final class TeclaDaAljava {
    private static final KeyMapping TROCAR_MODO = new KeyMapping(
            "key.habilidadesfragmentadas.modo_aljava",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            "key.categories.habilidadesfragmentadas");

    private TeclaDaAljava() { }

    public static void registrar(IEventBus modBus) {
        modBus.addListener(RegisterKeyMappingsEvent.class, event -> event.register(TROCAR_MODO));
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> {
            while (TROCAR_MODO.consumeClick()) {
                if (Minecraft.getInstance().player != null && Minecraft.getInstance().getConnection() != null) {
                    PacketDistributor.sendToServer(new AljavaDaConfusao.TrocarModoPayload());
                }
            }
        });
    }
}
