package com.henriquegabriel.habilidades.client;

import com.henriquegabriel.habilidades.HabilidadesFragmentadas;
import com.henriquegabriel.habilidades.PontoFraco;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Quando o jogador acerta um ponto fraco, aparece um "X" vermelho em volta da mira da tela,
 * que abre e some, e o texto "PONTO FRACO! +75%" logo abaixo.
 */
public final class MarcadorDeAcerto {
    private static final long DURACAO_MS = 700;

    private MarcadorDeAcerto() { }

    public static void registrar(IEventBus modBus) {
        modBus.addListener(RegisterGuiLayersEvent.class, event -> event.registerAbove(VanillaGuiLayers.CROSSHAIR,
                ResourceLocation.fromNamespaceAndPath(HabilidadesFragmentadas.MODID, "marcador_de_acerto"),
                (graphics, delta) -> desenhar(graphics)));
    }

    private static void desenhar(GuiGraphics g) {
        long passou = System.currentTimeMillis() - PontoFraco.ultimoAcertoCliente;
        if (passou < 0 || passou > DURACAO_MS) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui) return;

        float t = passou / (float) DURACAO_MS;
        int alfa = (int) (255 * (1.0F - t * t));
        if (alfa < 8) return;
        int vermelho = (alfa << 24) | 0xFF2A2A;
        int sombra = ((alfa * 3 / 4) << 24) | 0x400000;

        int cx = g.guiWidth() / 2;
        int cy = g.guiHeight() / 2;
        int inicio = 4 + (int) (t * 4);   // o X abre um pouco enquanto some
        int tamanho = 6;

        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                for (int i = 0; i < tamanho; i++) {
                    int x = cx + sx * (inicio + i);
                    int y = cy + sy * (inicio + i);
                    g.fill(x + 1, y + 1, x + 3, y + 3, sombra);
                    g.fill(x, y, x + 2, y + 2, vermelho);
                }
            }
        }

        Component texto = Component.translatable(PontoFraco.ultimoAcertoArmadura
                ? "mensagem.habilidadesfragmentadas.ponto_fraco_armadura" : "mensagem.habilidadesfragmentadas.ponto_fraco");
        g.drawCenteredString(mc.font, texto, cx, cy + 16, vermelho);
    }
}
