package com.henriquegabriel.habilidades.conjunto;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.henriquegabriel.habilidades.HabilidadesFragmentadas;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.loading.FMLPaths;

/**
 * Bônus de conjunto de armadura: cada conjunto dá bônus passivos quando as 4 peças estão vestidas.
 * Os conjuntos ficam em config/habilidadesfragmentadas/conjuntos.json (cópia de conjuntos_padrao.json).
 */
public final class ConjuntosDeArmadura {
    private ConjuntosDeArmadura() { }

    public static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final String[] NOMES_SLOTS = {"cabeca", "peito", "pernas", "pes"};

    /** Um conjunto: para cada slot (cabeça, peito, pernas, pés) os itens aceitos. */
    public record Conjunto(String id, String nome, List<Set<ResourceLocation>> pecas, List<String> descricao, List<JsonObject> bonus) { }

    private static List<Conjunto> conjuntos = List.of();
    private static Map<ResourceLocation, Conjunto> porItem = Map.of();

    public static List<Conjunto> todos() { return conjuntos; }

    public static Conjunto doItem(ItemStack stack) {
        if (stack.isEmpty()) return null;
        return porItem.get(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    /** Quantas peças do conjunto a criatura está vestindo (0 a 4). */
    public static int pecasVestidas(LivingEntity entity, Conjunto conjunto) {
        int n = 0;
        for (int i = 0; i < 4; i++) {
            ItemStack stack = entity.getItemBySlot(SLOTS[i]);
            if (!stack.isEmpty() && conjunto.pecas().get(i).contains(BuiltInRegistries.ITEM.getKey(stack.getItem()))) n++;
        }
        return n;
    }

    /** O conjunto completo que a criatura veste (só cabe um por vez), ou null. */
    public static Conjunto completo(LivingEntity entity) {
        Conjunto c = doItem(entity.getItemBySlot(EquipmentSlot.CHEST));
        if (c == null) c = doItem(entity.getItemBySlot(EquipmentSlot.HEAD));
        return c != null && pecasVestidas(entity, c) == 4 ? c : null;
    }

    /** Bônus de um tipo do conjunto completo vestido. */
    public static List<JsonObject> bonus(LivingEntity entity, String tipo) {
        Conjunto c = completo(entity);
        if (c == null) return List.of();
        List<JsonObject> lista = new ArrayList<>(2);
        for (JsonObject b : c.bonus()) if (tipo.equals(texto(b, "tipo"))) lista.add(b);
        return lista;
    }

    public static String texto(JsonObject b, String campo) {
        JsonElement e = b.get(campo);
        return e == null || e.isJsonNull() ? null : e.getAsString();
    }

    public static double numero(JsonObject b, String campo, double padrao) {
        JsonElement e = b.get(campo);
        return e == null || e.isJsonNull() ? padrao : e.getAsDouble();
    }

    public static List<String> lista(JsonObject b, String campo) {
        List<String> r = new ArrayList<>();
        JsonElement e = b.get(campo);
        if (e != null && e.isJsonArray()) for (JsonElement x : e.getAsJsonArray()) r.add(x.getAsString());
        return r;
    }

    // ---- Arquivo ----
    public static void carregar() {
        Path pasta = FMLPaths.CONFIGDIR.get().resolve(HabilidadesFragmentadas.MODID);
        Path arquivo = pasta.resolve("conjuntos.json");
        String caminhoPadrao = "/" + HabilidadesFragmentadas.MODID + "/conjuntos_padrao.json";
        JsonObject raiz = null;
        try {
            Files.createDirectories(pasta);
            JsonObject padrao;
            try (InputStream in = ConjuntosDeArmadura.class.getResourceAsStream(caminhoPadrao)) {
                padrao = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            }
            boolean copiar = !Files.exists(arquivo);
            if (!copiar) {
                try (Reader r = new InputStreamReader(Files.newInputStream(arquivo), StandardCharsets.UTF_8)) {
                    raiz = JsonParser.parseReader(r).getAsJsonObject();
                } catch (Exception e) {
                    HabilidadesFragmentadas.LOGGER.error("[Habilidades Fragmentadas] conjuntos.json com erro ({}); usando o padrão.", e.getMessage());
                    raiz = padrao;
                }
                if (numero(raiz, "versao_padrao", 0) < numero(padrao, "versao_padrao", 0)) {
                    Files.copy(arquivo, pasta.resolve("conjuntos.json.bak"), StandardCopyOption.REPLACE_EXISTING);
                    copiar = true;
                }
            }
            if (copiar) {
                try (InputStream in = ConjuntosDeArmadura.class.getResourceAsStream(caminhoPadrao)) {
                    Files.copy(in, arquivo, StandardCopyOption.REPLACE_EXISTING);
                }
                raiz = padrao;
            }
        } catch (Exception e) {
            HabilidadesFragmentadas.LOGGER.error("[Habilidades Fragmentadas] Erro ao ler conjuntos: {}", e.getMessage());
        }
        if (raiz == null) return;

        List<Conjunto> lidos = new ArrayList<>();
        Map<ResourceLocation, Conjunto> mapa = new HashMap<>();
        JsonArray array = raiz.getAsJsonArray("conjuntos");
        if (array != null) for (JsonElement el : array) {
            try {
                JsonObject o = el.getAsJsonObject();
                JsonObject p = o.getAsJsonObject("pecas");
                List<Set<ResourceLocation>> pecas = new ArrayList<>(4);
                for (String slot : NOMES_SLOTS) {
                    Set<ResourceLocation> aceitos = new LinkedHashSet<>();
                    for (JsonElement id : p.getAsJsonArray(slot)) aceitos.add(ResourceLocation.parse(id.getAsString()));
                    pecas.add(aceitos);
                }
                List<String> descricao = new ArrayList<>();
                if (o.has("descricao")) for (JsonElement d : o.getAsJsonArray("descricao")) descricao.add(d.getAsString());
                List<JsonObject> bonus = new ArrayList<>();
                if (o.has("bonus")) for (JsonElement b : o.getAsJsonArray("bonus")) bonus.add(b.getAsJsonObject());
                Conjunto c = new Conjunto(o.get("id").getAsString(), o.get("nome").getAsString(), List.copyOf(pecas), descricao, bonus);
                lidos.add(c);
                for (Set<ResourceLocation> slot : pecas) for (ResourceLocation id : slot) mapa.putIfAbsent(id, c);
            } catch (Exception e) {
                HabilidadesFragmentadas.LOGGER.error("[Habilidades Fragmentadas] Conjunto ignorado ({}): {}", el, e.getMessage());
            }
        }
        conjuntos = List.copyOf(lidos);
        porItem = Map.copyOf(mapa);
        HabilidadesFragmentadas.LOGGER.info("[Habilidades Fragmentadas] {} conjuntos de armadura carregados.", conjuntos.size());
    }
}
