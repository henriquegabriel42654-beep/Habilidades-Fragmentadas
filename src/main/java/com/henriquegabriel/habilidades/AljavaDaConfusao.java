package com.henriquegabriel.habilidades;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingGetProjectileEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

/**
 * Aljava da Confusão: escolhe qual tipo de flecha sai a cada tiro.
 * Modos: Sequência, Aleatório e Baralho (sorteia sem repetir até todos os tipos saírem).
 * Com a aljava do Supplementaries equipada, troca o espaço selecionado dela depois de cada tiro.
 */
public final class AljavaDaConfusao {
    public static final String[] MODOS = {"sequencia", "aleatorio", "baralho"};
    private static final String CHAVE_MODO = "modo";
    private static final String DADO_TIROS = "habilidadesfragmentadas.aljava_tiros";
    private static final String DADO_ULTIMO_TICK = "habilidadesfragmentadas.aljava_tick";

    private AljavaDaConfusao() { }

    /** O item: botão direito com ele na mão também troca o modo. */
    public static class ItemAljava extends Item {
        public ItemAljava(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide()) trocarModo(stack, player);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }

        @Override
        public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable("item.habilidadesfragmentadas.aljava_da_confusao.dica1").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("item.habilidadesfragmentadas.aljava_da_confusao.modo",
                    Component.translatable("modo.habilidadesfragmentadas." + MODOS[modo(stack)]).withStyle(ChatFormatting.GOLD))
                    .withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("item.habilidadesfragmentadas.aljava_da_confusao.dica2").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /** Pedido do jogo para trocar o modo (tecla). */
    public record TrocarModoPayload() implements CustomPacketPayload {
        public static final Type<TrocarModoPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(HabilidadesFragmentadas.MODID, "trocar_modo_aljava"));
        public static final StreamCodec<ByteBuf, TrocarModoPayload> CODEC = StreamCodec.unit(new TrocarModoPayload());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void registrar(IEventBus modBus) {
        modBus.addListener(RegisterPayloadHandlersEvent.class, event -> event.registrar("1")
                .optional()
                .playToServer(TrocarModoPayload.TYPE, TrocarModoPayload.CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player) {
                                ItemStack aljava = equipada(player);
                                if (!aljava.isEmpty()) trocarModo(aljava, player);
                                else player.displayClientMessage(Component.translatable("mensagem.habilidadesfragmentadas.sem_aljava"), true);
                            }
                        })));
        NeoForge.EVENT_BUS.addListener(LivingGetProjectileEvent.class, AljavaDaConfusao::escolherFlecha);
        NeoForge.EVENT_BUS.addListener(EntityJoinLevelEvent.class, AljavaDaConfusao::flechaDisparada);
    }

    // ---------- modo ----------

    public static int modo(ItemStack aljava) {
        CompoundTag tag = aljava.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        int m = tag.getInt(CHAVE_MODO);
        return m >= 0 && m < MODOS.length ? m : 0;
    }

    private static void trocarModo(ItemStack aljava, Player player) {
        int novo = (modo(aljava) + 1) % MODOS.length;
        CustomData.update(DataComponents.CUSTOM_DATA, aljava, tag -> tag.putInt(CHAVE_MODO, novo));
        player.getPersistentData().putInt(DADO_TIROS, 0);
        player.displayClientMessage(Component.translatable("mensagem.habilidadesfragmentadas.modo_aljava",
                Component.translatable("modo.habilidadesfragmentadas." + MODOS[novo]).withStyle(ChatFormatting.GOLD)), true);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.8F, 1.3F);
    }

    public static ItemStack equipada(LivingEntity entity) {
        try {
            return CuriosApi.getCuriosInventory(entity)
                    .flatMap(inventario -> inventario.findFirstCurio(Registro.ALJAVA.get()))
                    .map(SlotResult::stack)
                    .orElse(ItemStack.EMPTY);
        } catch (Throwable e) {
            return ItemStack.EMPTY;
        }
    }

    // ---------- escolha do tipo ----------

    /** Qual posição (0..n-1) sai no tiro número {@code tiros}. */
    static int escolher(int modo, long tiros, int n, long semente) {
        if (n <= 1) return 0;
        switch (modo) {
            case 1: { // aleatório
                return (int) Math.floorMod(misturar(semente ^ (tiros * 0x9E3779B97F4A7C15L)), (long) n);
            }
            case 2: { // baralho: uma ordem embaralhada por rodada, sem repetir dentro da rodada
                long rodada = Math.floorDiv(tiros, (long) n);
                int posicao = (int) Math.floorMod(tiros, (long) n);
                int[] ordem = new int[n];
                for (int i = 0; i < n; i++) ordem[i] = i;
                long r = misturar(semente ^ (rodada * 0xC2B2AE3D27D4EB4FL));
                for (int i = n - 1; i > 0; i--) {
                    r = misturar(r + i);
                    int j = (int) Math.floorMod(r, (long) (i + 1));
                    int t = ordem[i]; ordem[i] = ordem[j]; ordem[j] = t;
                }
                return ordem[posicao];
            }
            default: // sequência
                return (int) Math.floorMod(tiros, (long) n);
        }
    }

    /** Sem a aljava do Supplementaries: escolhe a flecha no inventário. */
    private static void escolherFlecha(LivingGetProjectileEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) return;
        ItemStack arma = event.getProjectileWeaponItemStack();
        if (!(arma.getItem() instanceof ProjectileWeaponItem weapon)) return;
        ItemStack aljava = equipada(player);
        if (aljava.isEmpty() || SupplementariesAljava.ativa(player)) return;

        Predicate<ItemStack> aceita = weapon.getAllSupportedProjectiles(arma);
        List<ItemStack> tipos = new ArrayList<>();      // primeira pilha de cada tipo, na ordem do inventário
        List<ItemStack> candidatos = new ArrayList<>();
        candidatos.add(player.getOffhandItem());
        List<ItemStack> daAljava = AljavasDoSpellEngine.flechas(player);   // aljavas do Archers e outras do Spell Engine
        candidatos.addAll(daAljava);
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) candidatos.add(player.getInventory().getItem(i));
        for (ItemStack stack : candidatos) {
            if (stack.isEmpty() || !aceita.test(stack)) continue;
            boolean novo = true;
            for (ItemStack t : tipos) {
                if (mesmoTipo(t, stack)) { novo = false; break; }
            }
            if (novo) tipos.add(stack);
        }
        long tiros = player.getPersistentData().getLong(DADO_TIROS);
        if (tipos.size() <= 1) {
            diagnostico("escolha: so {} tipo(s) de flecha (aljava do Spell Engine: {} pilhas) - nada a trocar",
                    tipos.size(), daAljava.size());
            return;
        }
        int i = escolher(modo(aljava), tiros, tipos.size(), player.getUUID().getLeastSignificantBits());
        event.setProjectileItemStack(tipos.get(i));
        diagnostico("escolha: {} tipos (aljava do Spell Engine: {} pilhas), modo {}, tiro {}, saiu {}",
                tipos.size(), daAljava.size(), MODOS[modo(aljava)], tiros, tipos.get(i).getHoverName().getString());
    }

    /** Depois de cada disparo, avança para a próxima escolha. */
    private static void flechaDisparada(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.loadedFromDisk()) return;
        if (!(event.getEntity() instanceof AbstractArrow arrow) || !(arrow.getOwner() instanceof Player player)) return;
        ItemStack aljava = equipada(player);
        if (aljava.isEmpty()) return;

        // tiro múltiplo (besta com Multishot) conta como um só
        CompoundTag dados = player.getPersistentData();
        long agora = player.level().getGameTime();
        if (dados.getLong(DADO_ULTIMO_TICK) == agora && dados.contains(DADO_ULTIMO_TICK)) return;
        dados.putLong(DADO_ULTIMO_TICK, agora);

        long tiros = dados.getLong(DADO_TIROS) + 1;
        dados.putLong(DADO_TIROS, tiros);

        long semente = player.getUUID().getLeastSignificantBits();
        if (SupplementariesAljava.ativa(player)) {
            SupplementariesAljava.selecionarProxima(player, modo(aljava), tiros, semente);
            diagnostico("disparo {}: aljava do Supplementaries ajustada", tiros);
        } else if (ArcheryRevampedAljava.ativa(player)) {
            ArcheryRevampedAljava.selecionarProxima(player, modo(aljava), tiros, semente);
            diagnostico("disparo {}: aljava do Archery Revamped ajustada", tiros);
        } else {
            diagnostico("disparo {} contado ({})", tiros, arrow.getName().getString());
        }
    }

    private static int diagnosticos;

    /** Registros no log para conferir a aljava (só os primeiros, para não lotar o arquivo). */
    private static void diagnostico(String mensagem, Object... args) {
        if (diagnosticos >= 40) return;
        diagnosticos++;
        HabilidadesFragmentadas.LOGGER.info("[Aljava da Confusao] " + mensagem, args);
    }

    /**
     * Aljava do Archery Revamped: ela escolhe a flecha antes de qualquer outro mod (pula o evento normal),
     * então trocamos o espaço selecionado dela depois de cada tiro.
     */
    static final class ArcheryRevampedAljava {
        private static boolean procurou;
        private static Method ativa;
        private static Method conteudo;
        private static Method selecionar;
        private static Method ehFlecha;

        private static boolean carregar() {
            if (!procurou) {
                procurou = true;
                try {
                    Class<?> qm = Class.forName("me.lemonboi439.archeryRevamped.quiver.QuiverManager");
                    ativa = qm.getMethod("getActiveQuiver", Player.class);
                    conteudo = qm.getMethod("getContents", ItemStack.class);
                    selecionar = qm.getMethod("setSelectedSlot", ItemStack.class, int.class);
                    ehFlecha = qm.getMethod("isArrow", ItemStack.class);
                } catch (Throwable e) {
                    ativa = null;
                }
            }
            return ativa != null;
        }

        private static ItemStack aljava(Player player) {
            if (!carregar()) return ItemStack.EMPTY;
            try {
                Object r = ativa.invoke(null, player);
                return r instanceof ItemStack s ? s : ItemStack.EMPTY;
            } catch (Throwable e) {
                return ItemStack.EMPTY;
            }
        }

        static boolean ativa(Player player) {
            return !aljava(player).isEmpty();
        }

        @SuppressWarnings("unchecked")
        static void selecionarProxima(Player player, int modo, long tiros, long semente) {
            ItemStack q = aljava(player);
            if (q.isEmpty()) return;
            try {
                List<ItemStack> itens = (List<ItemStack>) conteudo.invoke(null, q);
                List<Integer> cheios = new ArrayList<>();
                for (int i = 0; i < itens.size(); i++) {
                    ItemStack it = itens.get(i);
                    if (!it.isEmpty() && (Boolean) ehFlecha.invoke(null, it)) cheios.add(i);
                }
                if (cheios.size() <= 1) return;
                selecionar.invoke(null, q, cheios.get(escolher(modo, tiros, cheios.size(), semente)));
            } catch (Throwable e) {
                HabilidadesFragmentadas.LOGGER.debug("[Habilidades Fragmentadas] Falha na aljava do Archery Revamped: {}", e.toString());
            }
        }
    }

    /** Mesmo tipo de flecha: mesmo item e mesma poção (ignora outros dados, como os de outros mods). */
    static boolean mesmoTipo(ItemStack a, ItemStack b) {
        return a.is(b.getItem()) && java.util.Objects.equals(
                a.get(DataComponents.POTION_CONTENTS), b.get(DataComponents.POTION_CONTENTS));
    }

    static long misturar(long x) {
        x ^= (x >>> 33);
        x *= 0xff51afd7ed558ccdL;
        x ^= (x >>> 33);
        x *= 0xc4ceb9fe1a85ec53L;
        x ^= (x >>> 33);
        return x;
    }

    /**
     * Aljavas do Spell Engine (ex.: Aljava de Batalha do Archers, no slot "Aljava" do Curios).
     * O Spell Engine procura nelas quando não há flecha na mão e, no disparo, tira de lá o mesmo tipo de flecha.
     * Aqui só lemos o conteúdo delas, por reflexão (o Spell Engine é obrigatório, mas a API interna pode mudar).
     */
    static final class AljavasDoSpellEngine {
        private static boolean procurou;
        private static List<?> provedores;
        private static Method adaptador;
        private static Method tamanho;
        private static Method pegar;

        private static boolean carregar() {
            if (!procurou) {
                procurou = true;
                try {
                    Class<?> compat = Class.forName("net.spell_engine.compat.container.ContainerCompat");
                    provedores = (List<?>) compat.getField("providers").get(null);
                    adaptador = compat.getMethod("getContainerComponent", ItemStack.class);
                    Class<?> adapter = Class.forName("net.spell_engine.compat.container.ContainerCompat$Adapter");
                    tamanho = adapter.getMethod("size");
                    pegar = adapter.getMethod("get", int.class);
                } catch (Throwable e) {
                    provedores = null;
                    HabilidadesFragmentadas.LOGGER.debug("[Habilidades Fragmentadas] Aljavas do Spell Engine indisponíveis: {}", e.toString());
                }
            }
            return provedores != null;
        }

        @SuppressWarnings("unchecked")
        static List<ItemStack> flechas(Player player) {
            List<ItemStack> resultado = new ArrayList<>();
            if (!carregar()) return resultado;
            try {
                for (Object provedor : provedores) {
                    List<ItemStack> recipientes = ((Function<Player, List<ItemStack>>) provedor).apply(player);
                    if (recipientes == null) continue;
                    for (ItemStack recipiente : recipientes) {
                        Object conteudo = adaptador.invoke(null, recipiente);
                        if (conteudo == null) continue;
                        int n = (Integer) tamanho.invoke(conteudo);
                        for (int i = 0; i < n; i++) {
                            Object item = pegar.invoke(conteudo, i);
                            if (item instanceof ItemStack stack && !stack.isEmpty()) resultado.add(stack);
                        }
                    }
                }
            } catch (Throwable e) {
                HabilidadesFragmentadas.LOGGER.debug("[Habilidades Fragmentadas] Falha ao ler aljava do Spell Engine: {}", e.toString());
            }
            return resultado;
        }
    }

    /** Compatibilidade com a aljava do Supplementaries, por reflexão (o Supplementaries é opcional). */
    static final class SupplementariesAljava {
        private static boolean procurou;
        private static Method achar;
        private static Method modificar;

        private static boolean carregar() {
            if (!procurou) {
                procurou = true;
                try {
                    Class<?> quiver = Class.forName("net.mehvahdjukaar.supplementaries.common.items.QuiverItem");
                    achar = quiver.getMethod("findActiveQuiver", LivingEntity.class);
                    modificar = quiver.getMethod("modifyActiveQuiver", LivingEntity.class, Function.class);
                } catch (Throwable e) {
                    achar = null;
                    modificar = null;
                }
            }
            return achar != null && modificar != null;
        }

        static boolean ativa(LivingEntity entity) {
            if (!carregar()) return false;
            try {
                Object stack = achar.invoke(null, entity);
                return stack instanceof ItemStack s && !s.isEmpty();
            } catch (Throwable e) {
                return false;
            }
        }

        static void selecionarProxima(LivingEntity entity, int modo, long tiros, long semente) {
            if (!carregar()) return;
            Function<Object, Boolean> mudar = mut -> {
                try {
                    @SuppressWarnings("unchecked")
                    List<ItemStack> stacks = (List<ItemStack>) mut.getClass().getMethod("getStacks").invoke(mut);
                    List<Integer> cheios = new ArrayList<>();
                    for (int i = 0; i < stacks.size(); i++) if (!stacks.get(i).isEmpty()) cheios.add(i);
                    if (cheios.size() <= 1) return false;
                    int escolhido = cheios.get(escolher(modo, tiros, cheios.size(), semente));
                    Method setSel = mut.getClass().getMethod("setSelectedSlot", int.class);
                    return (Boolean) setSel.invoke(mut, escolhido);
                } catch (Throwable e) {
                    return false;
                }
            };
            try {
                modificar.invoke(null, entity, mudar);
            } catch (Throwable e) {
                HabilidadesFragmentadas.LOGGER.debug("[Habilidades Fragmentadas] Falha ao mexer na aljava do Supplementaries: {}", e.toString());
            }
        }
    }
}
