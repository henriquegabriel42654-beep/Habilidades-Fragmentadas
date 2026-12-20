package com.henriquegabriel.habilidades;

import net.minecraft.util.Mth;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/**
 * Contas do ponto fraco, iguais no jogo (para desenhar a mira) e no servidor (para conferir o acerto).
 *
 * O ponto não é enviado pela rede: os dois lados calculam a mesma posição a partir do id do monstro,
 * do tempo do mundo e de um contador de "trocas" (que sobe a cada acerto e é sincronizado).
 */
public final class PontoFraco {
    public static final String TAG_FLECHA = "habilidadesfragmentadas.monoculo";
    public static final String DADO_TROCAS = "habilidadesfragmentadas.pf_trocas";
    public static final double BONUS_DE_DANO = 1.75;
    public static final double ALCANCE = 24.0;
    private static final String TAG_MOB_DE_FENDA = "fendasdocolapso.mob";
    private static final ResourceLocation FENDA = ResourceLocation.fromNamespaceAndPath("fendasdocolapso", "fenda");

    /** Trocas conhecidas pelo jogo (id do monstro -> contador), vindas do servidor. */
    public static final Map<Integer, Integer> TROCAS_CLIENTE = new ConcurrentHashMap<>();

    /** Hora (ms) do último acerto no ponto fraco deste jogador, para o marcador na tela. */
    public static volatile long ultimoAcertoCliente;
    /** O último acerto foi numa armadura (Forjonauta): mostra "ARMADURA RACHANDO" em vez de +75%. */
    public static volatile boolean ultimoAcertoArmadura;

    private PontoFraco() { }

    /** Quem mostra ponto fraco: monstros, bosses e monstros de fenda. */
    public static boolean temPontoFraco(Entity entity) {
        if (!(entity instanceof LivingEntity living) || !living.isAlive()) return false;
        return entity instanceof Enemy || chefe(living) || entity.getTags().contains(TAG_MOB_DE_FENDA);
    }

    public static boolean chefe(LivingEntity entity) {
        return entity.getType().is(Tags.EntityTypes.BOSSES) || entity.getMaxHealth() >= 150.0F;
    }

    public static boolean ehFenda(Entity entity) {
        return FENDA.equals(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
    }

    /** Ticks até o ponto mudar de lugar sozinho: 6 s nos monstros, 5 s nos bosses. */
    public static int periodo(boolean chefe) {
        return chefe ? 100 : 120;
    }

    /** Raio do acerto em blocos (bosses: menor, mas cresce com o tamanho do bicho). */
    /** Margem invisível além da borda da mira: 0,15 bloco até 12 blocos de distância, +0,01 por bloco depois, até 0,3. */
    public static double tolerancia(double distancia) {
        return Math.min(0.3, 0.15 + Math.max(0.0, distancia - 12.0) * 0.01);
    }

    public static double raio(boolean chefe, float largura) {
        // pequeno e com teto: a mira desenhada tem exatamente este raio
        return Mth.clamp(largura * (chefe ? 0.12 : 0.18), 0.22, 0.38);
    }

    /**
     * Posição do ponto fraco: sempre na face do monstro virada para quem está olhando
     * (o atirador). Assim a mira nunca fica "atrás" do bicho.
     *
     * @param pos    pés do monstro
     * @param olho   posição dos olhos de quem atira / de quem vê a mira
     * @param tempo  tempo do mundo em ticks (com fração no jogo)
     * @param trocas quantas vezes o ponto já foi acertado
     */
    public static Vec3 posicao(Vec3 pos, Vec3 olho, float largura, float altura, int id, double tempo,
                               int trocas, boolean chefe) {
        long epoca = (long) Math.floor(tempo / periodo(chefe)) + trocas;
        long semente = misturar(id * 0x9E3779B97F4A7C15L + epoca * 0xC2B2AE3D27D4EB4FL);
        int zona = (int) Math.floorMod(semente, 3L);              // 0 cabeça, 1 peito, 2 pernas
        double alturaRel = zona == 0 ? 0.86 : zona == 1 ? 0.6 : 0.28;
        double lado = ((Math.floorMod(semente >> 8, 1000L)) / 1000.0 - 0.5) * 0.4 * largura;

        double dx = olho.x - pos.x, dz = olho.z - pos.z;
        double comprimento = Math.sqrt(dx * dx + dz * dz);
        if (comprimento < 1.0E-4) { dx = 0; dz = 1; } else { dx /= comprimento; dz /= comprimento; }
        double direitaX = -dz, direitaZ = dx;
        double meio = largura * 0.5;
        return new Vec3(pos.x + dx * meio + direitaX * lado,
                pos.y + altura * alturaRel,
                pos.z + dz * meio + direitaZ * lado);
    }

    /**
     * Núcleo instável de uma fenda. MESMA conta de RiftEntity.corePosition no mod Fendas do Colapso.
     */
    public static Vec3 nucleoDaFenda(Vec3 centro, int id, double tempo) {
        double angulo = (tempo + id * 37) * 0.05;
        double altura = 1.2 + 0.6 * Math.sin((tempo + id * 11) * 0.07);
        return centro.add(Math.cos(angulo) * 0.9, altura, Math.sin(angulo) * 0.9);
    }

    /** Distância de um ponto até a reta que passa por {@code origem} na direção {@code direcao}. */
    public static double distanciaDaReta(Vec3 ponto, Vec3 origem, Vec3 direcao) {
        Vec3 d = direcao.normalize();
        Vec3 ate = ponto.subtract(origem);
        return ate.subtract(d.scale(ate.dot(d))).length();
    }

    private static long misturar(long x) {
        x ^= (x >>> 33);
        x *= 0xff51afd7ed558ccdL;
        x ^= (x >>> 33);
        x *= 0xc4ceb9fe1a85ec53L;
        x ^= (x >>> 33);
        return x;
    }
}
