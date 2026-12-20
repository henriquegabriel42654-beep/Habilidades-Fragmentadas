package com.henriquegabriel.habilidades;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import top.theillusivec4.curios.api.CuriosApi;

/** Lado do servidor do Monóculo do Caçador: marca as flechas e confere o acerto no ponto fraco. */
public final class Monoculo {
    private Monoculo() { }

    /** Avisa o jogo que o ponto fraco de um monstro mudou de lugar (depois de um acerto). */
    public record TrocaPayload(int entidade, int trocas) implements CustomPacketPayload {
        public static final Type<TrocaPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(HabilidadesFragmentadas.MODID, "ponto_fraco"));
        public static final StreamCodec<ByteBuf, TrocaPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, TrocaPayload::entidade,
                ByteBufCodecs.VAR_INT, TrocaPayload::trocas,
                TrocaPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void registrar(IEventBus modBus) {
        modBus.addListener(RegisterPayloadHandlersEvent.class, event -> event.registrar("1")
                .optional()
                .playToClient(TrocaPayload.TYPE, TrocaPayload.CODEC, (payload, context) ->
                        context.enqueueWork(() -> PontoFraco.TROCAS_CLIENTE.put(payload.entidade(), payload.trocas()))));

        NeoForge.EVENT_BUS.addListener(EntityJoinLevelEvent.class, Monoculo::flechaNova);
        NeoForge.EVENT_BUS.addListener(ProjectileImpactEvent.class, Monoculo::impacto);
        NeoForge.EVENT_BUS.addListener(PlayerEvent.StartTracking.class, Monoculo::comecouAVer);
        ForjonautaFragil.registrar();
    }

    public static boolean usando(LivingEntity entity) {
        try {
            return CuriosApi.getCuriosInventory(entity)
                    .map(inventario -> inventario.isEquipped(Registro.MONOCULO.get()))
                    .orElse(false);
        } catch (Throwable e) {
            return false;
        }
    }

    /** Flechas de quem usa o monóculo ganham uma tag (o Fendas do Colapso também usa essa tag). */
    private static void flechaNova(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.loadedFromDisk()) return;
        if (event.getEntity() instanceof AbstractArrow arrow && arrow.getOwner() instanceof Player player && usando(player)) {
            arrow.addTag(PontoFraco.TAG_FLECHA);
        }
    }

    private static void impacto(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof AbstractArrow arrow)) return;
        if (!(arrow.level() instanceof ServerLevel level) || !arrow.getTags().contains(PontoFraco.TAG_FLECHA)) return;
        HitResult hit = event.getRayTraceResult();
        if (!(hit instanceof EntityHitResult entityHit) || !PontoFraco.temPontoFraco(entityHit.getEntity())) return;

        LivingEntity alvo = (LivingEntity) entityHit.getEntity();
        boolean chefe = PontoFraco.chefe(alvo);
        int trocas = alvo.getPersistentData().getInt(PontoFraco.DADO_TROCAS);
        Vec3 ponto = PontoFraco.posicao(alvo.position(), alvo.yBodyRot, alvo.getBbWidth(), alvo.getBbHeight(),
                alvo.getId(), level.getGameTime(), trocas, chefe);

        Vec3 direcao = arrow.getDeltaMovement();
        if (direcao.lengthSqr() < 1.0E-6) return;
        double distancia = PontoFraco.distanciaDaReta(ponto, hit.getLocation(), direcao);
        if (distancia > PontoFraco.raio(chefe, alvo.getBbWidth())) return;

        // Acertou o ponto fraco: +75% de dano nesta flecha
        arrow.setBaseDamage(arrow.getBaseDamage() * PontoFraco.BONUS_DE_DANO);
        level.sendParticles(ParticleTypes.CRIT, ponto.x, ponto.y, ponto.z, 20, 0.15, 0.15, 0.15, 0.4);
        level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, ponto.x, ponto.y, ponto.z, 4, 0.1, 0.1, 0.1, 0.1);
        level.playSound(null, ponto.x, ponto.y, ponto.z, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0F, 1.2F);
        if (arrow.getOwner() instanceof ServerPlayer dono) {
            dono.playNotifySound(SoundEvents.ARROW_HIT_PLAYER, SoundSource.PLAYERS, 0.6F, 1.6F);
        }

        // Forjonauta Férreo: a cada 3 acertos fica vulnerável pelas costas
        if (ForjonautaFragil.ehForjonauta(alvo)) {
            ForjonautaFragil.acertou(level, alvo, arrow.getOwner());
        }

        // O ponto muda de lugar
        int novas = trocas + 1;
        alvo.getPersistentData().putInt(PontoFraco.DADO_TROCAS, novas);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(alvo, new TrocaPayload(alvo.getId(), novas));
    }

    /** Quem chega perto de um monstro já acertado recebe o contador certo. */
    private static void comecouAVer(PlayerEvent.StartTracking event) {
        Entity alvo = event.getTarget();
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        int trocas = alvo.getPersistentData().getInt(PontoFraco.DADO_TROCAS);
        if (trocas > 0) PacketDistributor.sendToPlayer(player, new TrocaPayload(alvo.getId(), trocas));
    }
}
