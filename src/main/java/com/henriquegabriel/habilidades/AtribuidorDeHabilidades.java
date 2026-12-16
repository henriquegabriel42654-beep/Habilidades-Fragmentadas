package com.henriquegabriel.habilidades;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.neoforged.fml.loading.FMLPaths;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Acrescenta as habilidades deste mod as armas, por cima do que o Spell Engine ja colocou.
 *
 * Funciona assim:
 * 1. O Spell Engine, ao iniciar o servidor, preenche o mapa SpellAssignments.containers
 *    (item -> "container" com a lista de habilidades) e atribui habilidades automaticas as armas.
 * 2. Logo depois, este codigo le as regras do arquivo de configuracao e, para cada arma
 *    que combina com uma regra, adiciona os ids das nossas habilidades ao container dela.
 * 3. Por fim, pede ao Spell Engine para reempacotar o mapa, que e o que vai para os jogadores.
 *
 * Nao usamos as classes do Spell Engine diretamente na compilacao: o container e convertido
 * para JSON e de volta usando o proprio "codec" do componente spell_engine:spell_container.
 */
public final class AtribuidorDeHabilidades {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final String CLASSE_ATRIBUICOES = "net.spell_engine.internals.container.SpellAssignments";
    private static final ResourceLocation COMPONENTE_CONTAINER = ResourceLocation.fromNamespaceAndPath("spell_engine", "spell_container");

    private AtribuidorDeHabilidades() { }

    // ---- Formato do arquivo de configuracao ----
    public static class Configuracao {
        public boolean ativado = true;
        /** Versao das regras padrao. Quando o mod traz uma maior, o arquivo e atualizado. */
        public int versao_padrao = 0;
        public List<Regra> regras = new ArrayList<>();
    }

    public static class Regra {
        /** Nome livre, so para organizar o arquivo. */
        public String nome = "";
        /** Tipo de arma: espada, machado, maca, tridente, arco, besta (opcional). */
        public String tipo = "";
        /** Itens: "#tag", "~regex" ou id exato (opcional). */
        public List<String> itens = new ArrayList<>();
        /** Itens que nunca recebem esta regra, no mesmo formato de "itens". */
        public List<String> excluir = new ArrayList<>();
        /** Ids das habilidades a acrescentar. */
        public List<String> habilidades = new ArrayList<>();
        /** Tipo de acesso usado quando a arma ainda nao tem container: MAGIC ou ARCHERY. Vazio = automatico. */
        public String acesso = "";
    }

    // ---- Ponto de entrada ----
    @SuppressWarnings("unchecked")
    public static void aplicar(MinecraftServer server) {
        Configuracao config = lerConfiguracao();
        if (config == null || !config.ativado || config.regras.isEmpty()) {
            HabilidadesFragmentadas.LOGGER.info("[Habilidades Fragmentadas] Nenhuma regra ativa.");
            return;
        }

        Map<ResourceLocation, Object> containers;
        Class<?> classeAtribuicoes;
        try {
            classeAtribuicoes = Class.forName(CLASSE_ATRIBUICOES);
            containers = (Map<ResourceLocation, Object>) classeAtribuicoes.getField("containers").get(null);
        } catch (Throwable e) {
            HabilidadesFragmentadas.LOGGER.error("[Habilidades Fragmentadas] Nao achei o Spell Engine; nenhuma habilidade foi adicionada.", e);
            return;
        }

        DataComponentType<?> tipoComponente = BuiltInRegistries.DATA_COMPONENT_TYPE.get(COMPONENTE_CONTAINER);
        if (tipoComponente == null || tipoComponente.codec() == null) {
            HabilidadesFragmentadas.LOGGER.error("[Habilidades Fragmentadas] Componente spell_engine:spell_container nao encontrado.");
            return;
        }
        Codec<Object> codec = (Codec<Object>) tipoComponente.codec();

        int armasAlteradas = 0;
        for (ResourceLocation idItem : BuiltInRegistries.ITEM.keySet()) {
            Item item = BuiltInRegistries.ITEM.get(idItem);

            List<String> novas = new ArrayList<>();
            String acesso = "";
            for (Regra regra : config.regras) {
                if (combina(regra, idItem, item)) {
                    for (String h : regra.habilidades) {
                        if (!novas.contains(h)) novas.add(h);
                    }
                    if (acesso.isEmpty() && regra.acesso != null) acesso = regra.acesso;
                }
            }
            if (novas.isEmpty()) continue;

            // Armas que ja vem com habilidades "de fabrica" (componente no proprio item, ex.: armas do Archers)
            // nao consultam o mapa; deixamos essas como estao.
            if (item.components().has(tipoComponente)) {
                HabilidadesFragmentadas.LOGGER.debug("[Habilidades Fragmentadas] {} ja tem habilidades proprias; ignorado.", idItem);
                continue;
            }

            try {
                JsonObject json;
                Object atual = containers.get(idItem);
                if (atual != null) {
                    json = codec.encodeStart(JsonOps.INSTANCE, atual).getOrThrow().getAsJsonObject();
                } else {
                    json = new JsonObject();
                    if (acesso.isEmpty()) acesso = ehDistancia(item) ? "ARCHERY" : "MAGIC";
                    json.addProperty("access", acesso.toUpperCase());
                }

                JsonArray ids = json.has("spell_ids") ? json.getAsJsonArray("spell_ids") : new JsonArray();
                boolean mudou = false;
                for (String h : novas) {
                    boolean jaTem = false;
                    for (JsonElement e : ids) {
                        if (e.getAsString().equals(h)) { jaTem = true; break; }
                    }
                    if (!jaTem) { ids.add(h); mudou = true; }
                }
                if (!mudou) continue;
                json.add("spell_ids", ids);

                Object novo = codec.parse(JsonOps.INSTANCE, json).getOrThrow();
                containers.put(idItem, novo);
                armasAlteradas++;
            } catch (Throwable e) {
                HabilidadesFragmentadas.LOGGER.warn("[Habilidades Fragmentadas] Falha ao adicionar habilidades em {}: {}", idItem, e.getMessage());
            }
        }

        // Reempacota o mapa para os jogadores receberem a versao com as nossas habilidades.
        try {
            Method reempacotar = classeAtribuicoes.getDeclaredMethod("encodeContent");
            reempacotar.setAccessible(true);
            reempacotar.invoke(null);
        } catch (Throwable e) {
            HabilidadesFragmentadas.LOGGER.error("[Habilidades Fragmentadas] Nao consegui reenviar as habilidades aos jogadores.", e);
        }

        HabilidadesFragmentadas.LOGGER.info("[Habilidades Fragmentadas] Habilidades adicionadas em {} armas.", armasAlteradas);
    }

    // ---- Regras ----
    private static boolean combina(Regra regra, ResourceLocation id, Item item) {
        for (String padrao : regra.excluir) {
            if (combinaPadrao(padrao, id, item)) return false;
        }
        if (regra.tipo != null && !regra.tipo.isBlank() && combinaTipo(regra.tipo, item)) return true;
        for (String padrao : regra.itens) {
            if (combinaPadrao(padrao, id, item)) return true;
        }
        return false;
    }

    private static boolean combinaTipo(String tipo, Item item) {
        return switch (tipo.trim().toLowerCase()) {
            case "espada" -> item instanceof SwordItem;
            case "machado" -> item instanceof AxeItem;
            case "maca", "maça" -> item instanceof MaceItem;
            case "tridente" -> item instanceof TridentItem;
            case "arco" -> item instanceof BowItem;
            case "besta" -> item instanceof CrossbowItem;
            default -> false;
        };
    }

    private static boolean combinaPadrao(String padrao, ResourceLocation id, Item item) {
        if (padrao == null || padrao.isBlank()) return false;
        try {
            if (padrao.startsWith("#")) {
                TagKey<Item> tag = TagKey.create(Registries.ITEM, ResourceLocation.parse(padrao.substring(1)));
                return item.builtInRegistryHolder().is(tag);
            }
            if (padrao.startsWith("~")) {
                return Pattern.compile(padrao.substring(1)).matcher(id.toString()).find();
            }
            return id.toString().equals(padrao);
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean ehDistancia(Item item) {
        return item instanceof BowItem || item instanceof CrossbowItem;
    }

    // ---- Arquivo de configuracao ----
    private static Configuracao lerConfiguracao() {
        Path pasta = FMLPaths.CONFIGDIR.get().resolve(HabilidadesFragmentadas.MODID);
        Path arquivo = pasta.resolve("atribuicoes.json");
        String caminhoPadrao = "/" + HabilidadesFragmentadas.MODID + "/atribuicoes_padrao.json";
        try {
            Files.createDirectories(pasta);
            if (!Files.exists(arquivo)) {
                try (InputStream padrao = AtribuidorDeHabilidades.class.getResourceAsStream(caminhoPadrao)) {
                    if (padrao != null) Files.copy(padrao, arquivo);
                }
            } else {
                // Se o mod trouxe regras padrao mais novas, troca o arquivo e guarda o antigo como .bak
                Configuracao atual;
                try (Reader leitor = new InputStreamReader(Files.newInputStream(arquivo), StandardCharsets.UTF_8)) {
                    atual = GSON.fromJson(leitor, Configuracao.class);
                } catch (Exception e) {
                    atual = null;
                }
                Configuracao nova = null;
                try (InputStream padrao = AtribuidorDeHabilidades.class.getResourceAsStream(caminhoPadrao)) {
                    if (padrao != null) nova = GSON.fromJson(new InputStreamReader(padrao, StandardCharsets.UTF_8), Configuracao.class);
                }
                int versaoAtual = atual == null ? 0 : atual.versao_padrao;
                if (nova != null && nova.versao_padrao > versaoAtual) {
                    Files.copy(arquivo, pasta.resolve("atribuicoes.json.bak"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    try (InputStream padrao = AtribuidorDeHabilidades.class.getResourceAsStream(caminhoPadrao)) {
                        if (padrao != null) Files.copy(padrao, arquivo, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    }
                    HabilidadesFragmentadas.LOGGER.info("[Habilidades Fragmentadas] Regras padrao atualizadas (copia antiga em atribuicoes.json.bak).");
                }
            }
            try (Reader leitor = new InputStreamReader(Files.newInputStream(arquivo), StandardCharsets.UTF_8)) {
                Configuracao config = GSON.fromJson(leitor, Configuracao.class);
                if (config != null && config.regras == null) config.regras = new ArrayList<>();
                return config;
            }
        } catch (Exception e) {
            HabilidadesFragmentadas.LOGGER.error("[Habilidades Fragmentadas] Erro ao ler {}: {}", arquivo, e.getMessage());
            return null;
        }
    }
}
