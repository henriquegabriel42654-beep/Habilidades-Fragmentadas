package com.henriquegabriel.habilidades.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Troca o desenho de recarga da barra de habilidades do Spell Engine.
 * Original: um veu branco fraco por cima do icone.
 * Agora: icone escurecido em vermelho, veu vermelho forte que desce conforme a recarga acaba
 * e uma borda vermelha em volta do icone enquanto a habilidade nao pode ser usada.
 */
@Pseudo
@Mixin(targets = "net.spell_engine.client.gui.HudRenderHelper$SpellHotBarWidget", remap = false)
public abstract class RecargaVermelhaMixin {

    @Inject(method = "renderCooldown(Lnet/minecraft/client/gui/GuiGraphics;FII)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void habilidadesfragmentadas$recargaVermelha(GuiGraphics context, float progresso, int x, int y, CallbackInfo ci) {
        if (progresso <= 0F) {
            ci.cancel();
            return;
        }
        // Escurece o icone inteiro com vermelho
        context.fill(RenderType.guiOverlay(), x, y, x + 16, y + 16, 0x70500000);
        // Parte que ainda falta recarregar: vermelho forte
        int topo = y + Mth.floor(16.0F * (1.0F - progresso));
        context.fill(RenderType.guiOverlay(), x, topo, x + 16, y + 16, 0xA0FF2020);
        // Borda vermelha
        int borda = 0xFFFF3030;
        context.fill(RenderType.guiOverlay(), x - 1, y - 1, x + 17, y, borda);
        context.fill(RenderType.guiOverlay(), x - 1, y + 16, x + 17, y + 17, borda);
        context.fill(RenderType.guiOverlay(), x - 1, y, x, y + 16, borda);
        context.fill(RenderType.guiOverlay(), x + 16, y, x + 17, y + 16, borda);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        ci.cancel();
    }
}
