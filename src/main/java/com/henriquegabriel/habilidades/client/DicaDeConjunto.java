package com.henriquegabriel.habilidades.client;

import com.henriquegabriel.habilidades.conjunto.ConjuntosDeArmadura;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** No balão de cada peça: nome do conjunto, quantas peças você veste e o bônus do conjunto completo. */
public final class DicaDeConjunto {
    private DicaDeConjunto() { }

    public static void registrar() {
        NeoForge.EVENT_BUS.addListener(ItemTooltipEvent.class, DicaDeConjunto::dica);
    }

    private static void dica(ItemTooltipEvent event) {
        ConjuntosDeArmadura.Conjunto c = ConjuntosDeArmadura.doItem(event.getItemStack());
        if (c == null) return;
        Player p = event.getEntity();
        int n = p == null ? 0 : ConjuntosDeArmadura.pecasVestidas(p, c);
        boolean ativo = n == 4;
        event.getToolTip().add(Component.empty());
        event.getToolTip().add(Component.literal("Conjunto " + c.nome() + " (" + n + "/4)")
                .withStyle(ativo ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        for (String linha : c.descricao()) {
            event.getToolTip().add(Component.literal(" • " + linha).withStyle(ativo ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
        }
    }
}
