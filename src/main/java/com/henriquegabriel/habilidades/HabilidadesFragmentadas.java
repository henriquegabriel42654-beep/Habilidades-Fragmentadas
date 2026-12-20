package com.henriquegabriel.habilidades;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import org.slf4j.Logger;

/**
 * Habilidades Fragmentadas: adiciona habilidades novas as armas, usando o Spell Engine.
 *
 * As habilidades em si sao arquivos de dados (data/habilidadesfragmentadas/spell/*.json).
 * Este codigo so decide quais armas recebem quais habilidades, lendo
 * config/habilidadesfragmentadas/atribuicoes.json.
 */
@Mod(HabilidadesFragmentadas.MODID)
public class HabilidadesFragmentadas {
    public static final String MODID = "habilidadesfragmentadas";
    public static final Logger LOGGER = LogUtils.getLogger();

    public HabilidadesFragmentadas(IEventBus modBus, ModContainer container) {
        Registro.registrar(modBus);
        Monoculo.registrar(modBus);
        AljavaDaConfusao.registrar(modBus);
        EfeitosDeFlecha.registrar();
        com.henriquegabriel.habilidades.conjunto.BonusDeConjunto.registrar();
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) {
            com.henriquegabriel.habilidades.client.MiraDoMonoculo.registrar();
            com.henriquegabriel.habilidades.client.TeclaDaAljava.registrar(modBus);
            com.henriquegabriel.habilidades.client.MarcadorDeAcerto.registrar(modBus);
            com.henriquegabriel.habilidades.client.DicaDeConjunto.registrar();
        }

        // O Spell Engine monta as habilidades das armas no inicio do servidor.
        // Com prioridade LOWEST, rodamos depois dele e so acrescentamos as nossas.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ServerStartingEvent.class,
                event -> AtribuidorDeHabilidades.aplicar(event.getServer()));
    }
}
