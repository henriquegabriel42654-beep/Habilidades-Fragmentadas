"""Gera src/main/resources/habilidadesfragmentadas/conjuntos_padrao.json (bônus de conjunto de armadura).

Rodar da raiz do repositório: python3 tools/gerar_conjuntos.py
"""
import json

VERSAO = 1
C = []

HP = "minecraft:generic.max_health"
VEL = "minecraft:generic.movement_speed"
ARM = "minecraft:generic.armor"
TEN = "minecraft:generic.armor_toughness"
EMP = "minecraft:generic.knockback_resistance"
DANO = "minecraft:generic.attack_damage"
VATQ = "minecraft:generic.attack_speed"
MIN = "minecraft:player.block_break_speed"
NADO = "neoforge:swim_speed"
IR = "irons_spellbooks:"


def at(atributo, valor, operacao="somar", condicao=None):
    b = {"tipo": "atributo", "atributo": atributo, "valor": valor, "operacao": operacao}
    if condicao: b["condicao"] = condicao
    return b

def coracoes(n): return at(HP, 2 * n)
def imune(dano): return {"tipo": "imune", "dano": dano}
def imune_efeito(efeito): return {"tipo": "imune_efeito", "efeito": efeito}
def reduz(valor, categoria="qualquer", **extra): return {"tipo": "reduzir_dano", "categoria": categoria, "valor": valor, **extra}
def extra(valor, ataque="qualquer", **x): return {"tipo": "dano_extra", "valor": valor, "ataque": ataque, **x}
def golpe(ataque, **x): return {"tipo": "ao_golpear", "ataque": ataque, **x}
FOGO_NETHERITE = reduz(0.2, "fogo")


def pecas(cabeca, peito, pernas, pes):
    lista = lambda v: v if isinstance(v, list) else [v]
    return {"cabeca": lista(cabeca), "peito": lista(peito), "pernas": lista(pernas), "pes": lista(pes)}

def padrao(ns, mat, sufixos=("helmet", "chestplate", "leggings", "boots")):
    return pecas(*[f"{ns}:{mat}_{s}" for s in sufixos])

def varias(ns, mats, sufixos=("helmet", "chestplate", "leggings", "boots")):
    return pecas(*[[f"{ns}:{m}_{s}" for m in mats] for s in sufixos])

def add(id, nome, p, descricao, *bonus):
    C.append({"id": id, "nome": nome, "pecas": p, "descricao": descricao, "bonus": list(bonus)})

ARCHERS = ("head", "chest", "legs", "feet")

# ---------------- Minecraft ----------------
add("couro", "Couro", padrao("minecraft", "leather"), ["+10% de velocidade de movimento"], at(VEL, 0.10, "base"))
add("cota_de_malha", "Cota de Malha", padrao("minecraft", "chainmail"), ["-15% de dano de flechas e projéteis"], reduz(0.15, "projetil"))
add("cobre", "Cobre", padrao("minecraft", "copper"), ["Imune a raio"], imune("raio"))
add("ferro", "Ferro", padrao("minecraft", "iron"), ["+2 de armadura", "+10% de resistência a empurrão"], at(ARM, 2), at(EMP, 0.1))
add("ouro", "Ouro", padrao("minecraft", "golden"), ["+20% de XP ganho"], {"tipo": "xp", "valor": 0.2})
add("diamante", "Diamante", padrao("minecraft", "diamond"), ["+2 corações", "+1 de tenacidade"], coracoes(2), at(TEN, 1))
add("netherite", "Netherite", padrao("minecraft", "netherite"), ["-20% de dano de fogo e de explosão"], reduz(0.2, "fogo"), reduz(0.2, "explosao"))

# ---------------- Cataclysm ----------------
add("ignitium", "Ignitium", pecas("cataclysm:ignitium_helmet", ["cataclysm:ignitium_chestplate", "cataclysm:ignitium_elytra_chestplate"],
    "cataclysm:ignitium_leggings", "cataclysm:ignitium_boots"),
    ["Imune a fogo e lava", "Golpes deixam o alvo pegando fogo por 3 s"], imune("fogo"), golpe("corpo_a_corpo", fogo=3))
add("cursium", "Cursium", padrao("cataclysm", "cursium"), ["Cada mob que você mata cura 1 coração"], {"tipo": "cura_ao_matar", "valor": 2})

# ---------------- Twilight Forest ----------------
add("artica", "Ártica", padrao("twilightforest", "arctic"), ["Imune a lentidão e a congelamento"], imune_efeito("minecraft:slowness"), imune("congelamento"))
add("ignea", "Ígnea", padrao("twilightforest", "fiery"), ["Imune a fogo"], imune("fogo"))
add("ironwood", "Ironwood", padrao("twilightforest", "ironwood"), ["+15% de velocidade de mineração"], at(MIN, 0.15, "base"))
add("steeleaf", "Steeleaf", padrao("twilightforest", "steeleaf"), ["Cura meio coração a cada 10 s"], {"tipo": "cura_periodica", "valor": 1, "intervalo": 200})
add("knightmetal", "Knightmetal", padrao("twilightforest", "knightmetal"), ["-20% de dano corpo a corpo recebido"], reduz(0.2, "corpo_a_corpo"))
add("yeti", "Yeti", padrao("twilightforest", "yeti"), ["+2 corações", "Imune a congelamento"], coracoes(2), imune("congelamento"))

# ---------------- Aether ----------------
add("zanite", "Zanite", padrao("aether", "zanite"), ["+10% de velocidade de ataque"], at(VATQ, 0.10, "base"))
add("gravitite", "Gravitite", padrao("aether", "gravitite"), ["Sem dano de queda"], imune("queda"))
add("netuno", "Netuno", padrao("aether", "neptune"), ["Respira debaixo d'água"], {"tipo": "efeito_constante", "efeito": "minecraft:water_breathing"})
add("fenix", "Fênix", padrao("aether", "phoenix"), ["Pegando fogo, cura 1 coração a cada 3 s"], {"tipo": "cura_periodica", "valor": 2, "intervalo": 60, "condicao": "pegando_fogo"})
add("valquiria", "Valquíria", padrao("aether", "valkyrie"), ["+10% de dano corpo a corpo"], at(DANO, 0.10, "total"))
add("obsidiana_aether", "Obsidiana", padrao("aether", "obsidian"), ["Imune a empurrão"], at(EMP, 1))

# ---------------- Archers ----------------
add("arqueiro", "Arqueiro", padrao("archers", "archer_armor", ARCHERS), ["+10% de velocidade segurando arco ou besta"], at(VEL, 0.10, "base", "segurando_arco"))
add("patrulheiro", "Patrulheiro", padrao("archers", "ranger_armor", ARCHERS), ["25% de chance de não gastar a flecha"], {"tipo": "economizar_flecha", "chance": 0.25})
add("patrulheiro_netherite", "Patrulheiro de Netherite", padrao("archers", "netherite_ranger_armor", ARCHERS),
    ["35% de chance de não gastar a flecha", "-20% de dano de fogo"], {"tipo": "economizar_flecha", "chance": 0.35}, FOGO_NETHERITE)

# ---------------- Archers Expansion ----------------
AE = "archers_expansion"
add("caçador_de_recompensas".replace("ç", "c"), "Caçador de Recompensas", padrao(AE, "bounty_hunter", ARCHERS),
    ["Matar com flecha: +20% de XP e mais saque"], {"tipo": "xp", "valor": 0.2, "condicao": "matar_com_flecha"},
    {"tipo": "saque", "chance": 0.5, "condicao": "matar_com_flecha"})
add("deadeye", "Deadeye", padrao(AE, "deadeye", ARCHERS), ["+0,15 bloco de tolerância no ponto fraco"], {"tipo": "tolerancia_ponto_fraco", "valor": 0.15})
add("deadeye_netherite", "Deadeye de Netherite", padrao(AE, "netherite_deadeye", ARCHERS),
    ["+0,2 bloco de tolerância no ponto fraco", "-20% de dano de fogo"], {"tipo": "tolerancia_ponto_fraco", "valor": 0.2}, FOGO_NETHERITE)
add("cacador_da_tundra", "Caçador da Tundra", padrao(AE, "tundra_hunter", ARCHERS), ["Flechas deixam o alvo lento por 2 s"],
    golpe("flecha", efeito="minecraft:slowness", duracao=40))
add("cacador_da_tundra_netherite", "Caçador da Tundra de Netherite", padrao(AE, "netherite_tundra_hunter", ARCHERS),
    ["Flechas deixam o alvo lento por 3 s", "-20% de dano de fogo"], golpe("flecha", efeito="minecraft:slowness", duracao=60), FOGO_NETHERITE)
add("arqueiro_de_guerra", "Arqueiro de Guerra", padrao(AE, "war_archer", ARCHERS), ["+2 corações", "-10% de dano corpo a corpo recebido"],
    coracoes(2), reduz(0.10, "corpo_a_corpo"))
add("arqueiro_de_guerra_netherite", "Arqueiro de Guerra de Netherite", padrao(AE, "netherite_war_archer", ARCHERS),
    ["+3 corações", "-15% de dano corpo a corpo recebido", "-20% de dano de fogo"], coracoes(3), reduz(0.15, "corpo_a_corpo"), FOGO_NETHERITE)
add("espreitador_polar", "Espreitador Polar", padrao(AE, "polar_stalker", ARCHERS), ["Agachado, mobs a mais de 8 blocos não te veem"],
    {"tipo": "furtivo", "distancia": 8})
add("sentinela", "Sentinela", padrao(AE, "sentinel_archer", ARCHERS), ["Parado ou agachado: +15% de dano com flechas"],
    extra(0.15, "flecha", condicao="parado_ou_agachado"))

# ---------------- Iron's Spells ----------------
def poder(escola, v=0.15): return at(IR + escola + "_spell_power", v, "base")
add("arquievocador", "Arquievocador", padrao("irons_spellbooks", "archevoker"), ["+15% de poder de evocação"], poder("evocation"))
add("criomante", "Criomante", padrao("irons_spellbooks", "cryomancer"), ["+15% de poder de gelo", "Imune a congelamento"], poder("ice"), imune("congelamento"))
add("cultista", "Cultista", padrao("irons_spellbooks", "cultist"), ["+15% de poder de sangue", "+1 coração"], poder("blood"), coracoes(1))
add("eletromante", "Eletromante", padrao("irons_spellbooks", "electromancer"), ["+15% de poder de raio", "Imune a raio"], poder("lightning"), imune("raio"))
add("mago_netherite", "Mago de Netherite", padrao("irons_spellbooks", "netherite_mage"), ["+10% de mana máxima", "-15% de dano de fogo"],
    at(IR + "max_mana", 0.10, "base"), reduz(0.15, "fogo"))
add("pestilento", "Pestilento", padrao("irons_spellbooks", "plagued"), ["+15% de poder de natureza", "Imune a veneno"], poder("nature"), imune_efeito("minecraft:poison"))
add("sacerdote", "Sacerdote", padrao("irons_spellbooks", "priest"), ["+15% de poder sagrado", "+20% de cura recebida"], poder("holy"), {"tipo": "cura_recebida", "valor": 0.2})
add("abobora", "Abóbora", padrao("irons_spellbooks", "pumpkin"), ["+15% de poder de Ender", "Endermen não se irritam com o seu olhar"],
    poder("ender"), {"tipo": "ignorado_por", "entidades": ["minecraft:enderman"]})
add("piromante", "Piromante", padrao("irons_spellbooks", "pyromancer"), ["+15% de poder de fogo", "Imune a fogo"], poder("fire"), imune("fogo"))
add("andarilho_das_sombras", "Andarilho das Sombras", padrao("irons_spellbooks", "shadowwalker"), ["-15% de tempo de recarga dos feitiços"],
    at(IR + "cooldown_reduction", 0.15))
add("mago_andarilho", "Mago Andarilho", padrao("irons_spellbooks", "wandering_magician"), ["+15% de regeneração de mana"], at(IR + "mana_regen", 0.15, "base"))
add("feiticeiro", "Feiticeiro", padrao("irons_spellbooks", "wizard"), ["+10% de mana máxima", "-10% de recarga dos feitiços"],
    at(IR + "max_mana", 0.10, "base"), at(IR + "cooldown_reduction", 0.10))

# ---------------- Ars Elemental (vale chapéu/capuz/elmo, manto/peitoral, calça/perneira, sapato/bota do mesmo elemento) ----------------
def ars(el):
    return pecas([f"ars_elemental:{el}_{s}" for s in ("hat", "hood", "helmet")], [f"ars_elemental:{el}_{s}" for s in ("robes", "chestplate")],
                 [f"ars_elemental:{el}_{s}" for s in ("pants", "leggings")], [f"ars_elemental:{el}_{s}" for s in ("shoes", "boots")])
add("ars_ar", "Elemental do Ar", ars("air"), ["Sem dano de queda", "+10% de velocidade"], imune("queda"), at(VEL, 0.10, "base"))
add("ars_agua", "Elemental da Água", ars("aqua"), ["Respira debaixo d'água", "Nada mais rápido"],
    {"tipo": "efeito_constante", "efeito": "minecraft:water_breathing"}, at(NADO, 0.3, "base"))
add("ars_terra", "Elemental da Terra", ars("earth"), ["Imune a empurrão", "+2 de armadura"], at(EMP, 1), at(ARM, 2))
add("ars_fogo", "Elemental do Fogo", ars("fire"), ["Imune a fogo"], imune("fogo"))

# ---------------- Crystal Chronicles ----------------
CC = "crystal_chronicles"
add("cavaleiro_sangue", "Cavaleiro de Sangue", padrao(CC, "blood_knight"), ["Cura 10% do dano corpo a corpo que você causa"], {"tipo": "roubo_de_vida", "valor": 0.10})
add("mago_do_ender", "Mago do Ender", padrao(CC, "ender_mage"), ["+15% de regeneração de mana"], at(IR + "mana_regen", 0.15, "base"))
add("cavaleiro_evocacao", "Cavaleiro da Evocação", padrao(CC, "evocation_knight"), ["+15% de poder de evocação"], poder("evocation"))
add("cavaleiro_fogo", "Cavaleiro do Fogo", padrao(CC, "fire_knight"), ["Imune a fogo", "+10% de dano em alvos pegando fogo"],
    imune("fogo"), extra(0.10, alvo="pegando_fogo"))
add("cavaleiro_sagrado", "Cavaleiro Sagrado", padrao(CC, "holy_knight"), ["+25% de dano contra mortos-vivos"], extra(0.25, alvo="morto_vivo"))
add("cavaleiro_gelo", "Cavaleiro do Gelo", padrao(CC, "ice_knight"), ["Golpes deixam o alvo lento por 2 s"], golpe("corpo_a_corpo", efeito="minecraft:slowness", duracao=40))
add("cavaleiro_raio", "Cavaleiro do Raio", padrao(CC, "lightning_knight"), ["10% de chance de raio no alvo ao golpear"], golpe("corpo_a_corpo", raio=0.10))
add("cavaleiro_natureza", "Cavaleiro da Natureza", padrao(CC, "nature_knight"), ["Imune a veneno", "Cura meio coração a cada 8 s"],
    imune_efeito("minecraft:poison"), {"tipo": "cura_periodica", "valor": 1, "intervalo": 160})
add("cavaleiro_prismatico", "Cavaleiro Prismático", padrao(CC, "prismatic_knight"), ["+1 coração", "+5% de dano", "+5% de velocidade"],
    coracoes(1), at(DANO, 0.05, "total"), at(VEL, 0.05, "base"))

# ---------------- Forbidden Arcanus ----------------
add("draco_arcanus", "Draco Arcanus", padrao("forbidden_arcanus", "draco_arcanus"), ["Imune a fogo", "+2 corações"], imune("fogo"), coracoes(2))
add("mortem", "Mortem", padrao("forbidden_arcanus", "mortem"), ["-20% de dano de mortos-vivos"], reduz(0.2, fonte="morto_vivo"))
add("tyr", "Tyr", padrao("forbidden_arcanus", "tyr"), ["+20% de resistência a empurrão", "+1 de tenacidade"], at(EMP, 0.2), at(TEN, 1))

# ---------------- Ice and Fire ----------------
IF = "iceandfire"
for tipo, nome, cores, imun in (("fogo", "Fogo", ["red", "green", "bronze", "gray"], "fogo"),
                                ("gelo", "Gelo", ["blue", "white", "sapphire", "silver"], "congelamento"),
                                ("raio", "Raio", ["electric", "amethyst", "copper", "black"], "raio")):
    dragao = {"fogo": "fire_dragon", "gelo": "ice_dragon", "raio": "lightning_dragon"}[tipo]
    imun_txt = {"fogo": "Imune a fogo", "gelo": "Imune a congelamento", "raio": "Imune a raio"}[tipo]
    add(f"escamas_dragao_{tipo}", f"Escamas de Dragão de {nome}", varias(IF, [f"armor_{c}" for c in cores]),
        [imun_txt, f"-20% de dano de dragões de {nome.lower()}"], imune(imun), reduz(0.2, entidades=[f"{IF}:{dragao}"]))
add("aco_dragao_fogo", "Aço de Dragão de Fogo", padrao(IF, "dragonsteel_fire"), ["+2 corações", "Imune a fogo", "Golpes deixam o alvo pegando fogo por 4 s"],
    coracoes(2), imune("fogo"), golpe("corpo_a_corpo", fogo=4))
add("aco_dragao_gelo", "Aço de Dragão de Gelo", padrao(IF, "dragonsteel_ice"), ["+2 corações", "Imune a congelamento", "Golpes deixam o alvo lento por 3 s"],
    coracoes(2), imune("congelamento"), golpe("corpo_a_corpo", efeito="minecraft:slowness", duracao=60))
add("aco_dragao_raio", "Aço de Dragão de Raio", padrao(IF, "dragonsteel_lightning"), ["+2 corações", "Imune a raio", "15% de chance de raio no alvo ao golpear"],
    coracoes(2), imune("raio"), golpe("corpo_a_corpo", raio=0.15))
add("serpente_marinha", "Guardião da Maré", varias(IF, [f"tide_{c}" for c in ("blue", "bronze", "deepblue", "green", "purple", "red", "teal")]),
    ["Nada 30% mais rápido", "+15% de dano dentro da água"], at(NADO, 0.3, "base"), extra(0.15, condicao="na_agua"))
add("prata_iaf", "Prata", padrao(IF, "armor_silver_metal"), ["+20% de dano contra mortos-vivos"], extra(0.2, alvo="morto_vivo"))
add("cobre_iaf", "Cobre", padrao(IF, "armor_copper_metal"), ["Imune a raio"], imune("raio"))
add("verme_da_morte", "Verme da Morte", varias(IF, [f"deathworm_{c}" for c in ("yellow", "white", "red")]),
    ["+15% de velocidade na areia", "Imune a sufocar dentro de blocos"], at(VEL, 0.15, "base", "na_areia"), imune("sufocar"))
add("troll_floresta", "Troll da Floresta", padrao(IF, "forest_troll_leather"), ["+2 corações"], coracoes(2))
add("troll_gelo", "Troll do Gelo", padrao(IF, "frost_troll_leather"), ["Imune a congelamento", "+2 de armadura"], imune("congelamento"), at(ARM, 2))
add("troll_montanha", "Troll da Montanha", padrao(IF, "mountain_troll_leather"), ["Imune a empurrão"], at(EMP, 1))
add("ovelha", "Disfarce de Ovelha", padrao(IF, "sheep"), ["Os ciclopes não percebem você"], {"tipo": "ignorado_por", "entidades": [f"{IF}:cyclops"]})

# ---------------- Fracture Atlas ----------------
FA = "fractureatlas"
add("riftsteel", "Riftsteel", padrao(FA, "riftsteel"), ["+25% de dano contra monstros de fenda", "-15% de dano de monstros de fenda"],
    extra(0.25, alvo="fenda"), reduz(0.15, fonte="fenda"))
add("aurelite", "Aurelite", padrao(FA, "aurelite"), ["+20% de XP", "Mais saque dos mobs"], {"tipo": "xp", "valor": 0.2}, {"tipo": "saque", "chance": 0.5})
add("rubi", "Rubi", padrao(FA, "ruby"), ["-20% de dano de fogo", "+10% de dano corpo a corpo"], reduz(0.2, "fogo"), at(DANO, 0.10, "total"))
add("safira", "Safira", padrao(FA, "sapphire"), ["Respira debaixo d'água", "+10% de regeneração de mana"],
    {"tipo": "efeito_constante", "efeito": "minecraft:water_breathing"}, at(IR + "mana_regen", 0.10, "base"))

# ---------------- Mystical Agriculture ----------------
for id_, nome, hp, dano in (("inferium", "Inferium", 1, 0), ("prudentium", "Prudentium", 1, 0.05), ("tertium", "Tertium", 2, 0.05),
                            ("imperium", "Imperium", 2, 0.10), ("supremium", "Supremium", 3, 0.10), ("awakened_supremium", "Supremium Desperto", 4, 0.15)):
    desc = [f"+{hp} coraç{'ão' if hp == 1 else 'ões'}"]
    bonus = [coracoes(hp)]
    if dano:
        desc.append(f"+{int(dano * 100)}% de dano")
        bonus.append(at(DANO, dano, "total"))
    if id_ == "awakened_supremium":
        desc.append("Não perde fome")
        bonus.append({"tipo": "sem_fome"})
    add(id_, nome, padrao("mysticalagriculture", id_), desc, *bonus)

# ---------------- Born in Chaos ----------------
add("metal_sombrio", "Metal Sombrio", padrao("born_in_chaos_v1", "dark_metal_armor"), ["-15% de dano de monstros à noite"],
    reduz(0.15, fonte="monstro", condicao="noite"))
add("manto_do_pesadelo", "Manto do Pesadelo", padrao("born_in_chaos_v1", "nightmare_mantleofthe_night"), ["À noite: +15% de dano e visão noturna"],
    extra(0.15, condicao="noite"), {"tipo": "efeito_constante", "efeito": "minecraft:night_vision", "condicao": "noite"})

# ---------------- Block Factory's Bosses e Create ----------------
add("cavaleiro_bfb", "Cavaleiro", padrao("block_factorys_bosses", "knight"), ["Com escudo na mão: -15% de dano corpo a corpo recebido"],
    reduz(0.15, "corpo_a_corpo", condicao="segurando_escudo"))
add("papelao", "Papelão", padrao("create", "cardboard"), ["+15% de velocidade de movimento"], at(VEL, 0.15, "base"))

ids = [c["id"] for c in C]
assert len(ids) == len(set(ids)), "id repetido"
with open("src/main/resources/habilidadesfragmentadas/conjuntos_padrao.json", "w", encoding="utf-8") as f:
    json.dump({"versao_padrao": VERSAO, "conjuntos": C}, f, ensure_ascii=False, indent=2)
print(len(C), "conjuntos")
