# Gera as habilidades das armas do Cataclysm (JSON do Spell Engine) e os textos.
import json, os
B='src/main/resources/data/habilidadesfragmentadas/spell'
def P(id_, count, shape="SPHERE", mn=0.1, mx=0.4, origin=None):
    b={"count":float(count),"shape":shape,"anchor":"ENTITY","min_speed":mn,"max_speed":mx}
    if origin is not None: b["vertical_origin"]=origin
    return {"id":id_,"appearance":{},"batch":b}
def cost(cd, exhaust=0.3): return {"exhaust":exhaust,"cooldown":{"duration":cd,"hosting_item":False}}
def dmg(c, kb=0.6): return {"action":{"type":"DAMAGE","damage":{"spell_power_coefficient":c,"knockback":kb}}}
def eff(e, dur, amp=0): return {"action":{"type":"STATUS_EFFECT","status_effect":{"effect_id":e,"duration":dur,"amplifier":amp}}}
def fire(d): return {"action":{"type":"FIRE","fire":{"duration":d}}}
def vel(x,y,z,frame="ORIGIN",intent="HARMFUL"): return {"action":{"type":"VELOCITY","velocity":{"frame":frame,"push":{"x":x,"y":y,"z":z},"intent":intent}}}
def cast(dur, anim, sound=None):
    c={"duration":dur,"animation":{"id":anim}}
    if sound: c["start_sound"]={"id":sound}
    return {"cast":c}
def area(radius, angle=0, vert=0.5):
    a={"vertical_range_multiplier":vert}
    if angle: a["angle_degrees"]=float(angle)
    return radius, {"type":"AREA","area":a}
def area_spell(radius, angle, castd, anim, sound, release_parts, impacts, cd, impact_parts=None):
    r,t=area(radius, angle)
    if impact_parts: impacts[0]["visuals"]={"particles":impact_parts}
    return {"school":"spell_power:physical_melee","range":float(r),"tier":2,"learn":{},
            "active":cast(castd, anim, None),
            "release":{"visuals":{"particles":release_parts},"sound":{"id":sound}},
            "target":t,"impacts":impacts,"cost":cost(cd)}
def melee(castd, anim_charge, attacks, cd, start_sound="spell_engine:weapon_shing_a", impacts=None):
    s={"school":"spell_power:physical_melee","range":0.0,"range_mechanic":"MELEE","tier":2,"learn":{},
       "active":cast(castd, anim_charge, start_sound),"target":{"type":"NONE"},
       "deliver":{"type":"MELEE","melee":{"allow_airborne":False,"attacks":attacks}},"cost":cost(cd)}
    if impacts: s["impacts"]=impacts
    return s
def atk(anim, swing, hit, bonus=0.5, momentum=0.0, strikes=0, sdelay=0.2, hb=(1.2,1.2,0.8,150.0), delay=0.15):
    return {"damage_bonus":bonus,"delay":delay,"forward_momentum":momentum,"additional_strikes":strikes,
            "additional_strike_delay":sdelay,"additional_hits_on_same_target":strikes>0,
            "hitbox":{"length":hb[0],"width":hb[1],"height":hb[2],"arc":hb[3]},
            "animation":{"id":anim},"swing_sound":{"id":swing},"impact_sound":{"id":hit}}

S={}
# Fogo (Ignis)
S["erupcao_ardente"]=area_spell(4.5,0,0.6,"spell_engine:one_handed_area_charge","spell_engine:generic_fire_release",
    [P("flame",40,"CIRCLE",0.2,0.35,0.1),P("lava",12,"SPHERE",0.1,0.3)],
    [dmg(1.6,0.4),fire(5),vel(0,0.7,0.3)],14,[P("flame",10)])
S["sopro_do_imolador"]=area_spell(6.0,70,0.5,"spell_engine:one_handed_projectile_charge","spell_engine:generic_fire_impact_2",
    [P("flame",50,"CIRCLE",0.4,0.8,1.0)],[dmg(1.3,0.3),fire(6)],10,[P("flame",8)])
# Martelos
S["impacto_aniquilador"]=area_spell(4.0,0,0.7,"spell_engine:weapon_slam_jump","spell_engine:weapon_ground_slam",
    [P("explosion",3,"CIRCLE",0.0,0.1,0.1),P("large_smoke",30,"CIRCLE",0.2,0.3,0.1)],
    [dmg(2.0,1.2),eff("minecraft:slowness",4,2)],16)
S["terremoto"]=area_spell(5.0,0,0.6,"spell_engine:weapon_one_handed_slam","spell_engine:weapon_mace_smash_impact",
    [P("campfire_cosy_smoke",20,"CIRCLE",0.1,0.2,0.1),P("lava",10)],
    [dmg(1.5,0.2),vel(0,0.9,0.1),fire(3)],14)
S["colapso_do_vazio"]=area_spell(7.0,0,0.8,"spell_engine:one_handed_area_charge","spell_engine:generic_soul_release",
    [P("reverse_portal",60,"CIRCLE",0.3,0.6,0.5),P("portal",40)],
    [vel(0,0.25,-1.2),dmg(1.2,0.0),eff("minecraft:slowness",3,1)],16)
# Manoplas
S["soco_sismico"]=melee(0.4,"spell_engine:weapon_thrust_charge",
    [atk("spell_engine:weapon_thrust_full","spell_engine:weapon_hammer_swing","spell_engine:weapon_mace_smash_impact",
         bonus=1.0,momentum=3.0,hb=(1.0,1.2,0.8,120.0))],10,"spell_engine:weapon_shing_a")
S["postura_inabalavel"]={"school":"spell_power:physical_melee","range":0.0,"tier":2,"learn":{},"active":{},
    "release":{"animation":{"id":"spell_engine:one_handed_shout_release"},"sound":{"id":"spell_engine:generic_healing_release"},
      "visuals":{"particles":[P("enchanted_hit",30,"PILLAR",0.1,0.3,0.1)]}},
    "target":{"type":"CASTER"},
    "impacts":[eff("minecraft:resistance",6,1),eff("minecraft:absorption",10,1)],"cost":cost(25,0.5)}
S["redemoinho"]={"school":"spell_power:physical_melee","range":0.0,"range_mechanic":"MELEE","tier":2,"learn":{},
    "active":{"cast":{"duration":3.0,"type":"CHANNEL","channel":{"ticks":8},
      "animation":{"id":"spell_engine:two_handed_spin_static"},"animation_pitch":False,"animation_spin":-18.0,
      "movement_speed":1.0,"sound":{"id":"spell_engine:whirlwind","randomness":0.0},
      "particles":[P("bubble_pop",3,"PIPE",0.1,0.2,0.1)]}},
    "target":{"type":"AREA","area":{"vertical_range_multiplier":0.4}},
    "impacts":[vel(0,0.1,-0.4),dmg(0.5,0.0)],
    "cost":{"exhaust":0.5,"cooldown":{"duration":18.0,"hosting_item":False}}}
# Laminas
S["retalhar"]=melee(0.3,"spell_engine:weapon_flurry_2h_charge",
    [atk("spell_engine:weapon_flurry_2h_slash_1","spell_engine:weapon_sword_swing","spell_engine:weapon_sickle_impact_small",
         bonus=-0.3,strikes=4,sdelay=0.15,hb=(1.0,1.4,0.8,160.0))],12)
S["ceifa_de_almas"]=area_spell(4.5,140,0.4,"spell_engine:weapon_cleave","spell_engine:generic_soul_release",
    [P("soul",25,"CIRCLE",0.3,0.5,1.0),P("sculk_soul",10)],[dmg(1.4,0.5),eff("minecraft:wither",5,1)],12)
S["mare_cortante"]=melee(0.3,"spell_engine:weapon_thrust_charge",
    [atk("spell_engine:weapon_twinstrike_slash_1","spell_engine:weapon_swipe_launch","spell_engine:weapon_sickle_impact_small",
         bonus=-0.2,strikes=2,sdelay=0.2,momentum=1.0,hb=(1.0,1.3,0.8,150.0))],9,
    impacts=None)
S["corte_do_deserto"]=melee(0.35,"spell_engine:weapon_thrust_charge",
    [atk("spell_engine:weapon_slash_uncross_swipe","spell_engine:weapon_swipe_launch","spell_engine:weapon_sickle_impact_large",
         bonus=0.8,momentum=2.5,hb=(1.2,1.5,0.8,180.0))],9)
S["passo_sombrio"]={"school":"spell_power:physical_melee","range":12.0,"tier":2,"learn":{},
    "active":{},"release":{"sound":{"id":"spell_engine:dodge"}},
    "target":{"type":"AIM","aim":{"required":True}},
    "impacts":[{"action":{"type":"TELEPORT","teleport":{"mode":"BEHIND_TARGET","intent":"HARMFUL",
        "behind_target":{"distance":1.5},"depart":{"particles":[P("portal",30)]},"arrive":{"particles":[P("reverse_portal",30)]}}}},
      dmg(1.5,0.2),eff("minecraft:weakness",4,0)],
    "cost":cost(12)}
S["investida_ancestral"]=melee(0.5,"spell_engine:weapon_thrust_charge",
    [atk("spell_engine:weapon_thrust_full","spell_engine:weapon_thrust_launch","spell_engine:weapon_spear_stab",
         bonus=1.2,momentum=4.0,hb=(1.5,0.8,0.6,60.0))],10)
S["onda_de_coral"]=area_spell(5.0,90,0.4,"spell_engine:weapon_cleave","spell_engine:weapon_swipe_launch",
    [P("bubble",30,"CIRCLE",0.3,0.6,1.0),P("splash",30,"CIRCLE",0.3,0.6,1.0)],
    [dmg(1.1,1.0),eff("minecraft:slowness",4,1)],10)
S["descarga_relampago"]=area_spell(5.0,0,0.6,"spell_engine:one_handed_sky_charge","spell_engine:generic_lightning_release",
    [P("electric_spark",60,"SPHERE",0.3,0.8,1.0)],
    [dmg(1.5,0.4),eff("minecraft:slowness",3,3),eff("minecraft:glowing",6,0)],14,[P("electric_spark",12)])
S["flecha_amaldicoada"]={"school":"spell_power:physical_ranged","range":0.0,"tier":2,"learn":{},
    "active":{"cast":{"duration":0.7,"animation":{"id":"spell_engine:archery_pull"},"animates_ranged_weapon":True}},
    "release":{"animation":{"id":"spell_engine:archery_release"},"sound":{"id":"spell_engine:generic_soul_release"}},
    "target":{"type":"AIM","aim":{}},
    "deliver":{"type":"SHOOT_ARROW","shoot_arrow":{"launch_properties":{"velocity":3.5}}},
    "impacts":[eff("minecraft:wither",6,1)],
    "arrow_perks":{"damage_multiplier":1.3,"bypass_iframes":True,
      "travel_particles":[{"id":"soul","appearance":{},"batch":{"count":1.0,"shape":"CIRCLE","anchor":"ENTITY","max_speed":0.05}}]},
    "cost":{"cooldown":{"duration":10.0,"hosting_item":False},"item":{"id":"arrow","consume":False}}}

for k,v in S.items(): json.dump(v,open(f"{B}/{k}.json","w"),indent=2,ensure_ascii=False)
print(len(S),"habilidades")
