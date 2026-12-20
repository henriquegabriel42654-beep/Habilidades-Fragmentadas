package com.henriquegabriel.habilidades;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.SpectralArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * O Archery Revamped troca toda flecha disparada pela flecha própria dele, que não aplica
 * o brilho da flecha espectral nem a poção da flecha com efeito. Aqui devolvemos esses efeitos:
 * quando uma flecha que não é a do Minecraft causa dano, olhamos qual item ela era e aplicamos o efeito.
 */
public final class EfeitosDeFlecha {
    private EfeitosDeFlecha() { }

    public static void registrar() {
        NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Post.class, EfeitosDeFlecha::depoisDoDano);
    }

    private static void depoisDoDano(LivingDamageEvent.Post event) {
        if (!(event.getSource().getDirectEntity() instanceof AbstractArrow flecha)) return;
        if (flecha instanceof Arrow || flecha instanceof SpectralArrow) return; // essas já aplicam sozinhas
        LivingEntity alvo = event.getEntity();
        if (alvo.level().isClientSide() || !alvo.isAlive()) return;

        ItemStack item = flecha.getPickupItemStackOrigin();
        if (item.isEmpty()) return;

        if (item.is(Items.SPECTRAL_ARROW)) {
            alvo.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0), flecha.getEffectSource());
            return;
        }
        PotionContents pocao = item.get(DataComponents.POTION_CONTENTS);
        if (pocao == null || !pocao.hasEffects()) return;
        // igual à flecha com efeito do Minecraft: duração dividida por 8
        pocao.forEachEffect(efeito -> alvo.addEffect(new MobEffectInstance(efeito.getEffect(),
                Math.max(efeito.mapDuration(d -> d / 8), 1), efeito.getAmplifier(),
                efeito.isAmbient(), efeito.isVisible()), flecha.getEffectSource()));
    }
}
