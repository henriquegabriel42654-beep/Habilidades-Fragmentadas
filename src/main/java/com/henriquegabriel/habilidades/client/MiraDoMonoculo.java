package com.henriquegabriel.habilidades.client;

import com.henriquegabriel.habilidades.HabilidadesFragmentadas;
import com.henriquegabriel.habilidades.Monoculo;
import com.henriquegabriel.habilidades.PontoFraco;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * Desenha a mira vermelha no ponto fraco dos monstros (e o núcleo instável das fendas)
 * para quem está com o Monóculo do Caçador e um arco ou besta na mão.
 */
public final class MiraDoMonoculo {
    private static final ResourceLocation MIRA =
            ResourceLocation.fromNamespaceAndPath(HabilidadesFragmentadas.MODID, "textures/misc/mira.png");
    private static final ResourceLocation MIRA_CHEFE =
            ResourceLocation.fromNamespaceAndPath(HabilidadesFragmentadas.MODID, "textures/misc/mira_chefe.png");
    private static final ResourceLocation MIRA_NUCLEO =
            ResourceLocation.fromNamespaceAndPath(HabilidadesFragmentadas.MODID, "textures/misc/mira_nucleo.png");

    private static boolean ativo;
    private static int checagem;

    private MiraDoMonoculo() { }

    public static void registrar() {
        NeoForge.EVENT_BUS.addListener(RenderLevelStageEvent.class, MiraDoMonoculo::desenhar);
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class,
                event -> PontoFraco.TROCAS_CLIENTE.clear());
    }

    private static boolean deveMostrar(LocalPlayer player) {
        if (player.isSpectator()) return false;
        boolean arma = player.getMainHandItem().getItem() instanceof ProjectileWeaponItem
                || player.getOffhandItem().getItem() instanceof ProjectileWeaponItem;
        if (!arma) return false;
        // consultar o Curios a cada frame é desnecessário
        if (checagem-- <= 0) {
            checagem = 10;
            ativo = Monoculo.usando(player);
        }
        return ativo;
    }

    private static void desenhar(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || !deveMostrar(player)) return;

        float parcial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        double tempo = mc.level.getGameTime() + parcial;
        Camera camera = event.getCamera();
        Vec3 cam = camera.getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        double alcance2 = PontoFraco.ALCANCE * PontoFraco.ALCANCE;

        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity == player || entity.distanceToSqr(player) > alcance2) continue;

            if (PontoFraco.ehFenda(entity)) {
                Vec3 nucleo = PontoFraco.nucleoDaFenda(entity.getPosition(parcial), entity.getId(), tempo);
                quad(pose, buffers, MIRA_NUCLEO, nucleo, cam, camera, 0.45F, tempo, 255);
                continue;
            }
            if (!PontoFraco.temPontoFraco(entity) || !player.hasLineOfSight(entity)) continue;

            LivingEntity alvo = (LivingEntity) entity;
            boolean chefe = PontoFraco.chefe(alvo);
            int trocas = PontoFraco.TROCAS_CLIENTE.getOrDefault(alvo.getId(), 0);
            float rot = Mth.rotLerp(parcial, alvo.yBodyRotO, alvo.yBodyRot);
            Vec3 ponto = PontoFraco.posicao(alvo.getPosition(parcial), rot, alvo.getBbWidth(), alvo.getBbHeight(),
                    alvo.getId(), tempo, trocas, chefe);
            float tamanho = (float) PontoFraco.raio(chefe, alvo.getBbWidth()) * 0.8F;
            quad(pose, buffers, chefe ? MIRA_CHEFE : MIRA, ponto, cam, camera, tamanho, tempo, 230);
        }
        buffers.endBatch(RenderType.textSeeThrough(MIRA));
        buffers.endBatch(RenderType.textSeeThrough(MIRA_CHEFE));
        buffers.endBatch(RenderType.textSeeThrough(MIRA_NUCLEO));
    }

    /** Um quadrado virado para a câmera, visto por cima dos blocos e do monstro. */
    private static void quad(PoseStack pose, MultiBufferSource buffers, ResourceLocation textura, Vec3 onde, Vec3 cam,
                             Camera camera, float metade, double tempo, int alfa) {
        pose.pushPose();
        pose.translate(onde.x - cam.x, onde.y - cam.y, onde.z - cam.z);
        pose.mulPose(camera.rotation());
        float pulso = 1.0F + 0.12F * Mth.sin((float) (tempo * 0.35));
        pose.scale(metade * pulso, metade * pulso, metade * pulso);
        Matrix4f m = pose.last().pose();
        VertexConsumer vc = buffers.getBuffer(RenderType.textSeeThrough(textura));
        int luz = LightTexture.FULL_BRIGHT;
        // frente
        vc.addVertex(m, -1, -1, 0).setColor(255, 255, 255, alfa).setUv(0, 1).setLight(luz);
        vc.addVertex(m, 1, -1, 0).setColor(255, 255, 255, alfa).setUv(1, 1).setLight(luz);
        vc.addVertex(m, 1, 1, 0).setColor(255, 255, 255, alfa).setUv(1, 0).setLight(luz);
        vc.addVertex(m, -1, 1, 0).setColor(255, 255, 255, alfa).setUv(0, 0).setLight(luz);
        // verso (caso a face seja descartada)
        vc.addVertex(m, -1, 1, 0).setColor(255, 255, 255, alfa).setUv(0, 0).setLight(luz);
        vc.addVertex(m, 1, 1, 0).setColor(255, 255, 255, alfa).setUv(1, 0).setLight(luz);
        vc.addVertex(m, 1, -1, 0).setColor(255, 255, 255, alfa).setUv(1, 1).setLight(luz);
        vc.addVertex(m, -1, -1, 0).setColor(255, 255, 255, alfa).setUv(0, 1).setLight(luz);
        pose.popPose();
    }
}
