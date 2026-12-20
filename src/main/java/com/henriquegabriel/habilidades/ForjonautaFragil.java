package com.henriquegabriel.habilidades;

import java.lang.reflect.Field;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Forjonauta Férreo (Mowzie's Mobs): só leva dano pelas costas e só quando está "vulnerável"
 * (normalmente depois do golpe vertical, com o machado preso no chão).
 * Com o Monóculo do Caçador, cada 3 acertos no ponto fraco deixam ele vulnerável por alguns segundos.
 */
public final class ForjonautaFragil {
    private static final ResourceLocation FORJONAUTA =
            ResourceLocation.fromNamespaceAndPath("mowziesmobs", "ferrous_wroughtnaut");
    private static final String DADO_ACERTOS = "habilidadesfragmentadas.forjonauta_acertos";
    private static final String DADO_FRAGIL_ATE = "habilidadesfragmentadas.forjonauta_fragil_ate";
    public static final int ACERTOS_NECESSARIOS = 3;
    public static final int DURACAO_TICKS = 120; // 6 segundos

    private static Field campoVulneravel;
    private static boolean procurouCampo;

    private ForjonautaFragil() { }

    /** Dano do ponto fraco: sem atacante na fonte, então a armadura do Forjonauta não rebate. */
    public static final ResourceKey<DamageType> DANO_PONTO_FRACO = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(HabilidadesFragmentadas.MODID, "ponto_fraco"));

    /**
     * A flecha que acerta o ponto fraco do Forjonauta sempre causa dano (com o bônus de +75%),
     * em vez de bater na armadura e voltar. Retorna true se o dano entrou.
     */
    public static boolean danoNoPontoFraco(ServerLevel level, LivingEntity forjonauta, AbstractArrow flecha) {
        float dano = (float) Mth.clamp(flecha.getDeltaMovement().length() * flecha.getBaseDamage(), 0.0, 1000.0);
        if (flecha.isCritArrow()) dano *= 1.25F;
        dano = Mth.ceil(dano);
        if (dano <= 0) return false;
        if (flecha.getOwner() instanceof Player dono) forjonauta.setLastHurtByPlayer(dono); // conta o abate e o XP
        DamageSource fonte = new DamageSource(level.registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DANO_PONTO_FRACO));
        forjonauta.invulnerableTime = 0;
        return forjonauta.hurt(fonte, dano);
    }

    public static void registrar() {
        NeoForge.EVENT_BUS.addListener(EntityTickEvent.Post.class, ForjonautaFragil::tick);
    }

    public static boolean ehForjonauta(Entity entity) {
        return FORJONAUTA.equals(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
    }

    /** Chamado a cada acerto no ponto fraco do Forjonauta. */
    public static void acertou(ServerLevel level, LivingEntity forjonauta, Entity atirador) {
        CompoundTag dados = forjonauta.getPersistentData();
        int acertos = dados.getInt(DADO_ACERTOS) + 1;
        if (acertos < ACERTOS_NECESSARIOS) {
            dados.putInt(DADO_ACERTOS, acertos);
            if (atirador instanceof ServerPlayer player) {
                player.displayClientMessage(Component.literal("§6Armadura do Forjonauta rachando: §f"
                        + acertos + "/" + ACERTOS_NECESSARIOS), true);
            }
            return;
        }
        dados.putInt(DADO_ACERTOS, 0);
        if (!mudarVulneravel(forjonauta, true)) return;

        dados.putLong(DADO_FRAGIL_ATE, level.getGameTime() + DURACAO_TICKS);
        forjonauta.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, DURACAO_TICKS, 3, false, true));
        level.sendParticles(ParticleTypes.ENCHANTED_HIT, forjonauta.getX(), forjonauta.getY() + forjonauta.getBbHeight() * 0.6,
                forjonauta.getZ(), 40, 0.6, 0.8, 0.6, 0.3);
        level.playSound(null, forjonauta.getX(), forjonauta.getY(), forjonauta.getZ(),
                SoundEvents.SHIELD_BREAK, SoundSource.HOSTILE, 1.5F, 0.6F);
        if (atirador instanceof ServerPlayer player) {
            player.displayClientMessage(Component.literal("§6O Forjonauta está frágil! §fAtaque pelas costas."), true);
        }
    }

    /** Quando o tempo acaba, a vulnerabilidade que nós ligamos é desligada. */
    private static void tick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (entity.level().isClientSide() || !ehForjonauta(entity)) return;
        CompoundTag dados = entity.getPersistentData();
        if (!dados.contains(DADO_FRAGIL_ATE)) return;
        if (entity.level().getGameTime() < dados.getLong(DADO_FRAGIL_ATE)) return;
        dados.remove(DADO_FRAGIL_ATE);
        mudarVulneravel(entity, false);
    }

    private static boolean mudarVulneravel(Entity forjonauta, boolean valor) {
        if (!procurouCampo) {
            procurouCampo = true;
            try {
                campoVulneravel = forjonauta.getClass().getField("vulnerable");
            } catch (Throwable e) {
                HabilidadesFragmentadas.LOGGER.warn("[Habilidades Fragmentadas] Não achei o campo 'vulnerable' do Forjonauta: {}", e.toString());
            }
        }
        if (campoVulneravel == null) return false;
        try {
            campoVulneravel.setBoolean(forjonauta, valor);
            return true;
        } catch (Throwable e) {
            return false;
        }
    }
}
