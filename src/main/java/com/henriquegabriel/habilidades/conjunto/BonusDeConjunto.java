package com.henriquegabriel.habilidades.conjunto;

import static com.henriquegabriel.habilidades.conjunto.ConjuntosDeArmadura.bonus;
import static com.henriquegabriel.habilidades.conjunto.ConjuntosDeArmadura.lista;
import static com.henriquegabriel.habilidades.conjunto.ConjuntosDeArmadura.numero;
import static com.henriquegabriel.habilidades.conjunto.ConjuntosDeArmadura.texto;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.google.gson.JsonObject;
import com.henriquegabriel.habilidades.HabilidadesFragmentadas;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.EnderManAngerEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Aplica os bônus passivos dos conjuntos completos. Tudo roda no servidor. */
public final class BonusDeConjunto {
    private BonusDeConjunto() { }

    private static final String TAG_FENDA = "fendasdocolapso.mob";
    private static final Map<UUID, Vec3> ULTIMA_POSICAO = new HashMap<>();
    private static final Map<UUID, Integer> TICKS_PARADO = new HashMap<>();

    public static void registrar() {
        ConjuntosDeArmadura.carregar();
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(PlayerTickEvent.Post.class, BonusDeConjunto::tick);
        bus.addListener(LivingIncomingDamageEvent.class, BonusDeConjunto::danoChegando);
        bus.addListener(LivingDamageEvent.Post.class, BonusDeConjunto::depoisDoDano);
        bus.addListener(LivingDeathEvent.class, BonusDeConjunto::morte);
        bus.addListener(LivingDropsEvent.class, BonusDeConjunto::saque);
        bus.addListener(LivingExperienceDropEvent.class, BonusDeConjunto::xpDoMob);
        bus.addListener(PlayerXpEvent.XpChange.class, BonusDeConjunto::xpGanho);
        bus.addListener(LivingHealEvent.class, BonusDeConjunto::cura);
        bus.addListener(MobEffectEvent.Applicable.class, BonusDeConjunto::efeitoAplicavel);
        bus.addListener(LivingChangeTargetEvent.class, BonusDeConjunto::mudarAlvo);
        bus.addListener(EnderManAngerEvent.class, BonusDeConjunto::endermanBravo);
        bus.addListener(EntityJoinLevelEvent.class, BonusDeConjunto::flechaNova);
        bus.addListener(PlayerEvent.PlayerLoggedOutEvent.class, e -> {
            ULTIMA_POSICAO.remove(e.getEntity().getUUID());
            TICKS_PARADO.remove(e.getEntity().getUUID());
        });
    }

    // ---------------- Condições ----------------
    public static boolean condicao(LivingEntity e, String c) {
        if (c == null) return true;
        return switch (c) {
            case "segurando_arco" -> e.getMainHandItem().getItem() instanceof ProjectileWeaponItem
                    || e.getOffhandItem().getItem() instanceof ProjectileWeaponItem;
            case "agachado" -> e.isCrouching();
            case "parado_ou_agachado" -> e.isCrouching() || TICKS_PARADO.getOrDefault(e.getUUID(), 0) >= 5;
            case "noite" -> e.level().isNight();
            case "na_agua" -> e.isInWater();
            case "na_areia" -> e.getBlockStateOn().is(BlockTags.SAND);
            case "segurando_escudo" -> e.getMainHandItem().canPerformAction(ItemAbilities.SHIELD_BLOCK)
                    || e.getOffhandItem().canPerformAction(ItemAbilities.SHIELD_BLOCK);
            case "pegando_fogo" -> e.isOnFire();
            default -> true;
        };
    }

    private static double somar(LivingEntity e, String tipo, String campo) {
        double total = 0;
        for (JsonObject b : bonus(e, tipo)) if (condicao(e, texto(b, "condicao"))) total += numero(b, campo, 0);
        return total;
    }

    /** Soma de um bônus numérico do conjunto (ex.: tolerancia_ponto_fraco). */
    public static double valor(LivingEntity e, String tipo) {
        return somar(e, tipo, "valor");
    }

    private static boolean imune(LivingEntity e, String dano) {
        for (JsonObject b : bonus(e, "imune")) if (dano.equals(texto(b, "dano"))) return true;
        return false;
    }

    // ---------------- Tick: atributos, efeitos, cura ----------------
    private static void tick(PlayerTickEvent.Post event) {
        Player p = event.getEntity();
        if (p.level().isClientSide()) return;
        UUID id = p.getUUID();
        Vec3 antes = ULTIMA_POSICAO.put(id, p.position());
        TICKS_PARADO.put(id, antes != null && antes.distanceToSqr(p.position()) < 1.0E-4 ? TICKS_PARADO.getOrDefault(id, 0) + 1 : 0);

        if (p.tickCount % 5 == 0) atualizarAtributos(p);

        ConjuntosDeArmadura.Conjunto c = ConjuntosDeArmadura.completo(p);
        if (c == null) return;
        if (imune(p, "fogo") && p.isOnFire()) p.clearFire();
        if (imune(p, "congelamento")) p.setTicksFrozen(0);
        for (JsonObject b : c.bonus()) {
            String tipo = texto(b, "tipo");
            if (tipo == null || !condicao(p, texto(b, "condicao"))) continue;
            switch (tipo) {
                case "cura_periodica" -> {
                    int intervalo = Math.max(1, (int) numero(b, "intervalo", 200));
                    if (p.tickCount % intervalo == 0 && p.getHealth() < p.getMaxHealth()) p.heal((float) numero(b, "valor", 1));
                }
                case "efeito_constante" -> {
                    if (p.tickCount % 20 != 0) break;
                    efeito(texto(b, "efeito")).ifPresent(h -> {
                        MobEffectInstance atual = p.getEffect(h);
                        if (atual == null || (!atual.isInfiniteDuration() && atual.getDuration() < 240))
                            p.addEffect(new MobEffectInstance(h, 300, 0, true, false, true));
                    });
                }
                case "imune_efeito" -> efeito(texto(b, "efeito")).ifPresent(h -> { if (p.hasEffect(h)) p.removeEffect(h); });
                case "sem_fome" -> p.getFoodData().setExhaustion(0.0F);
                default -> { }
            }
        }
    }

    private static void atualizarAtributos(Player p) {
        ConjuntosDeArmadura.Conjunto ativo = ConjuntosDeArmadura.completo(p);
        for (ConjuntosDeArmadura.Conjunto c : ConjuntosDeArmadura.todos()) {
            List<JsonObject> lista = c.bonus();
            for (int i = 0; i < lista.size(); i++) {
                JsonObject b = lista.get(i);
                if (!"atributo".equals(texto(b, "tipo"))) continue;
                Optional<Holder.Reference<Attribute>> holder = atributo(texto(b, "atributo"));
                if (holder.isEmpty()) continue;
                AttributeInstance inst = p.getAttribute(holder.get());
                if (inst == null) continue;
                ResourceLocation idMod = ResourceLocation.fromNamespaceAndPath(HabilidadesFragmentadas.MODID, "conjunto/" + c.id() + "/" + i);
                boolean quer = c == ativo && condicao(p, texto(b, "condicao"));
                boolean tem = inst.getModifier(idMod) != null;
                if (quer && !tem) {
                    inst.addTransientModifier(new AttributeModifier(idMod, numero(b, "valor", 0), operacao(texto(b, "operacao"))));
                } else if (!quer && tem) {
                    inst.removeModifier(idMod);
                }
            }
        }
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    private static AttributeModifier.Operation operacao(String op) {
        if ("base".equals(op)) return AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
        if ("total".equals(op)) return AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
        return AttributeModifier.Operation.ADD_VALUE;
    }

    private static final Map<String, Optional<Holder.Reference<Attribute>>> CACHE_ATRIBUTOS = new HashMap<>();
    private static Optional<Holder.Reference<Attribute>> atributo(String id) {
        if (id == null) return Optional.empty();
        return CACHE_ATRIBUTOS.computeIfAbsent(id, k -> {
            ResourceLocation rl = ResourceLocation.tryParse(k);
            return rl == null ? Optional.empty() : BuiltInRegistries.ATTRIBUTE.getHolder(rl);
        });
    }

    private static Optional<Holder.Reference<MobEffect>> efeito(String id) {
        if (id == null) return Optional.empty();
        ResourceLocation rl = ResourceLocation.tryParse(id);
        return rl == null ? Optional.empty() : BuiltInRegistries.MOB_EFFECT.getHolder(rl);
    }

    // ---------------- Dano ----------------
    private static boolean categoria(DamageSource s, String cat) {
        if (cat == null || cat.equals("qualquer")) return true;
        return switch (cat) {
            case "fogo" -> s.is(DamageTypeTags.IS_FIRE);
            case "explosao" -> s.is(DamageTypeTags.IS_EXPLOSION);
            case "projetil" -> s.is(DamageTypeTags.IS_PROJECTILE);
            case "corpo_a_corpo" -> s.getEntity() instanceof LivingEntity && s.getDirectEntity() == s.getEntity()
                    && !s.is(DamageTypeTags.IS_PROJECTILE) && !s.is(DamageTypeTags.IS_EXPLOSION);
            default -> false;
        };
    }

    private static boolean ehFonte(Entity e, String fonte) {
        if (fonte == null) return true;
        if (e == null) return false;
        return switch (fonte) {
            case "monstro" -> e instanceof Enemy;
            case "morto_vivo" -> e.getType().is(EntityTypeTags.UNDEAD);
            case "fenda" -> e.getTags().contains(TAG_FENDA);
            case "pegando_fogo" -> e.isOnFire();
            default -> false;
        };
    }

    private static boolean daLista(Entity e, List<String> ids) {
        if (ids.isEmpty()) return true;
        if (e == null) return false;
        return ids.contains(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString());
    }

    private static boolean dano(String tipoAtaque, DamageSource s, LivingEntity atacante) {
        if (tipoAtaque == null || tipoAtaque.equals("qualquer")) return s.getEntity() == atacante;
        if (tipoAtaque.equals("flecha")) return s.getDirectEntity() instanceof AbstractArrow a && a.getOwner() == atacante;
        if (tipoAtaque.equals("corpo_a_corpo")) return s.getDirectEntity() == atacante && !s.is(DamageTypeTags.IS_PROJECTILE);
        return false;
    }

    private static void danoChegando(LivingIncomingDamageEvent event) {
        LivingEntity vitima = event.getEntity();
        if (vitima.level().isClientSide()) return;
        DamageSource s = event.getSource();

        // Quem apanha está com conjunto
        if (vitima instanceof Player) {
            if ((s.is(DamageTypeTags.IS_FIRE) && imune(vitima, "fogo"))
                    || (s.is(DamageTypeTags.IS_LIGHTNING) && imune(vitima, "raio"))
                    || (s.is(DamageTypeTags.IS_FREEZING) && imune(vitima, "congelamento"))
                    || (s.is(DamageTypeTags.IS_FALL) && imune(vitima, "queda"))
                    || (s.is(DamageTypes.IN_WALL) && imune(vitima, "sufocar"))) {
                event.setCanceled(true);
                return;
            }
            float mult = 1.0F;
            for (JsonObject b : bonus(vitima, "reduzir_dano")) {
                if (!condicao(vitima, texto(b, "condicao")) || !categoria(s, texto(b, "categoria"))) continue;
                if (!ehFonte(s.getEntity(), texto(b, "fonte")) || !daLista(s.getEntity(), lista(b, "entidades"))) continue;
                mult *= (float) (1.0 - numero(b, "valor", 0));
            }
            if (mult != 1.0F) event.setAmount(event.getAmount() * Math.max(0.0F, mult));
        }

        // Quem bate está com conjunto
        if (s.getEntity() instanceof Player atacante) {
            float extra = 0.0F;
            for (JsonObject b : bonus(atacante, "dano_extra")) {
                if (!condicao(atacante, texto(b, "condicao")) || !dano(texto(b, "ataque"), s, atacante)) continue;
                if (!ehFonte(vitima, texto(b, "alvo"))) continue;
                extra += (float) numero(b, "valor", 0);
            }
            if (extra != 0.0F) event.setAmount(event.getAmount() * (1.0F + extra));
        }
    }

    private static void depoisDoDano(LivingDamageEvent.Post event) {
        LivingEntity alvo = event.getEntity();
        if (!(alvo.level() instanceof ServerLevel level) || event.getNewDamage() <= 0) return;
        DamageSource s = event.getSource();
        if (!(s.getEntity() instanceof Player atacante) || atacante == alvo) return;

        for (JsonObject b : bonus(atacante, "ao_golpear")) {
            if (!dano(texto(b, "ataque"), s, atacante) || !condicao(atacante, texto(b, "condicao"))) continue;
            if (b.has("fogo")) alvo.igniteForSeconds((float) numero(b, "fogo", 3));
            if (b.has("efeito")) efeito(texto(b, "efeito")).ifPresent(h -> alvo.addEffect(
                    new MobEffectInstance(h, (int) numero(b, "duracao", 40), (int) numero(b, "nivel", 0)), atacante));
            if (b.has("raio") && alvo.isAlive() && level.random.nextDouble() < numero(b, "raio", 0)) {
                LightningBolt raio = EntityType.LIGHTNING_BOLT.create(level);
                if (raio != null) {
                    raio.moveTo(alvo.position());
                    raio.setVisualOnly(true);
                    level.addFreshEntity(raio);
                }
                alvo.invulnerableTime = 0;
                alvo.hurt(level.damageSources().lightningBolt(), 5.0F);
            }
        }
        if (dano("corpo_a_corpo", s, atacante)) {
            double roubo = somar(atacante, "roubo_de_vida", "valor");
            if (roubo > 0) atacante.heal((float) (event.getNewDamage() * roubo));
        }
    }

    private static void morte(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide() || !(event.getSource().getEntity() instanceof Player p)) return;
        double cura = somar(p, "cura_ao_matar", "valor");
        if (cura > 0) p.heal((float) cura);
    }

    private static boolean condicaoMorte(JsonObject b, DamageSource s) {
        String c = texto(b, "condicao");
        return c == null || !c.equals("matar_com_flecha") || s.getDirectEntity() instanceof AbstractArrow;
    }

    private static void saque(LivingDropsEvent event) {
        if (event.getEntity() instanceof Player || !(event.getSource().getEntity() instanceof Player p)) return;
        double chance = 0;
        for (JsonObject b : bonus(p, "saque")) if (condicaoMorte(b, event.getSource())) chance += numero(b, "chance", 0);
        if (chance <= 0) return;
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            if (stack.isStackable() && stack.getCount() < stack.getMaxStackSize() && p.getRandom().nextDouble() < chance) stack.grow(1);
        }
    }

    private static void xpDoMob(LivingExperienceDropEvent event) {
        Player p = event.getAttackingPlayer();
        if (p == null) return;
        DamageSource ultima = event.getEntity().getLastDamageSource();
        double extra = 0;
        for (JsonObject b : bonus(p, "xp")) {
            if (texto(b, "condicao") == null) continue; // os sem condição valem em todo XP ganho (xpGanho)
            if (ultima != null && condicaoMorte(b, ultima)) extra += numero(b, "valor", 0);
        }
        if (extra > 0) event.setDroppedExperience((int) Math.round(event.getDroppedExperience() * (1 + extra)));
    }

    private static void xpGanho(PlayerXpEvent.XpChange event) {
        if (event.getAmount() <= 0 || event.getEntity().level().isClientSide()) return;
        double extra = 0;
        for (JsonObject b : bonus(event.getEntity(), "xp")) if (texto(b, "condicao") == null) extra += numero(b, "valor", 0);
        if (extra > 0) {
            double total = event.getAmount() * (1 + extra);
            int inteiro = (int) total;
            if (event.getEntity().getRandom().nextDouble() < total - inteiro) inteiro++;
            event.setAmount(inteiro);
        }
    }

    private static void cura(LivingHealEvent event) {
        if (!(event.getEntity() instanceof Player p) || p.level().isClientSide()) return;
        double extra = somar(p, "cura_recebida", "valor");
        if (extra > 0) event.setAmount((float) (event.getAmount() * (1 + extra)));
    }

    private static void efeitoAplicavel(MobEffectEvent.Applicable event) {
        if (!(event.getEntity() instanceof Player p) || p.level().isClientSide()) return;
        ResourceLocation id = BuiltInRegistries.MOB_EFFECT.getKey(event.getEffectInstance().getEffect().value());
        if (id == null) return;
        for (JsonObject b : bonus(p, "imune_efeito")) {
            if (id.toString().equals(texto(b, "efeito"))) {
                event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
                return;
            }
        }
    }

    private static void mudarAlvo(LivingChangeTargetEvent event) {
        if (!(event.getNewAboutToBeSetTarget() instanceof Player p) || p.level().isClientSide()) return;
        LivingEntity mob = event.getEntity();
        for (JsonObject b : bonus(p, "ignorado_por")) {
            if (daLista(mob, lista(b, "entidades"))) { event.setCanceled(true); return; }
        }
        for (JsonObject b : bonus(p, "furtivo")) {
            double d = numero(b, "distancia", 8);
            if (p.isCrouching() && mob.distanceToSqr(p) > d * d) { event.setCanceled(true); return; }
        }
    }

    private static void endermanBravo(EnderManAngerEvent event) {
        for (JsonObject b : bonus(event.getPlayer(), "ignorado_por")) {
            if (lista(b, "entidades").contains("minecraft:enderman")) { event.setCanceled(true); return; }
        }
    }

    private static void flechaNova(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.loadedFromDisk()) return;
        if (!(event.getEntity() instanceof AbstractArrow flecha) || !(flecha.getOwner() instanceof Player p) || p.getAbilities().instabuild) return;
        if (flecha.pickup != AbstractArrow.Pickup.ALLOWED) return;
        double chance = 0;
        for (JsonObject b : bonus(p, "economizar_flecha")) chance += numero(b, "chance", 0);
        if (chance > 0 && p.getRandom().nextDouble() < chance) {
            ItemStack devolver = flecha.getPickupItemStackOrigin().copyWithCount(1);
            if (!devolver.isEmpty() && p.getInventory().add(devolver)) flecha.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
        }
    }
}
