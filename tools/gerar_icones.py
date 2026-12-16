# Desenha os icones 16x16 das habilidades (pixel art simples).
from PIL import Image, ImageDraw
import math, os
OUT='src/main/resources/assets/habilidadesfragmentadas/textures/spell'
os.makedirs(OUT, exist_ok=True)
def base(c1, c2):
    im=Image.new('RGBA',(16,16)); px=im.load()
    for y in range(16):
        for x in range(16):
            t=((x-7.5)**2+(y-7.5)**2)**0.5/10.6
            px[x,y]=tuple(int(c1[i]*(1-t)+c2[i]*t) for i in range(3))+(255,)
    d=ImageDraw.Draw(im); d.rectangle([0,0,15,15],outline=(15,12,18,255))
    return im,d
W=(255,255,255,255)
def flame(d,col,hot):
    d.polygon([(8,2),(12,8),(12,12),(8,14),(4,12),(4,8),(6,5),(7,8)],fill=col)
    d.polygon([(8,7),(10,10),(10,12),(8,13),(6,12),(6,10)],fill=hot)
def cone(d,col,hot):
    d.polygon([(2,8),(14,3),(14,13)],fill=col); d.polygon([(2,8),(11,6),(11,10)],fill=hot)
def slam(d,col,hot):
    d.rectangle([5,2,11,6],fill=(150,150,160,255)); d.line([(8,6),(8,10)],fill=(110,75,45,255),width=2)
    d.line([(1,13),(14,13)],fill=col); 
    for x in (2,5,11,14): d.line([(x,12),(x-1 if x<8 else x+1,10)],fill=hot)
def quake(d,col,hot):
    d.line([(1,11),(5,9),(8,12),(11,8),(14,10)],fill=hot,width=2)
    for x,y in [(4,5),(8,4),(12,5)]: d.rectangle([x-1,y-1,x,y],fill=col)
def vortex(d,col,hot):
    for i in range(60):
        a=i*0.32; r=1+i*0.11
        d.point((round(8+r*math.cos(a)),round(8+r*math.sin(a))),fill=col if i%2 else hot)
def fist(d,col,hot):
    d.rounded_rectangle([3,5,11,12],2,fill=col); d.line([(5,5),(5,8)],fill=hot); d.line([(8,5),(8,8)],fill=hot)
    for y in (6,9,12): d.line([(12,y),(15,y)],fill=W)
def shield(d,col,hot):
    d.polygon([(8,2),(13,4),(13,9),(8,14),(3,9),(3,4)],fill=col); d.polygon([(8,4),(11,5),(11,9),(8,12)],fill=hot)
def spin(d,col,hot):
    d.arc([2,2,13,13],0,300,fill=col,width=2); d.polygon([(13,7),(15,10),(11,10)],fill=hot)
def slashes(d,col,hot):
    for o in (-3,0,3): d.line([(3+o,13),(13+o,3)],fill=col)
    d.line([(4,12),(12,4)],fill=hot)
def soul(d,col,hot):
    d.ellipse([4,3,12,11],fill=col); d.rectangle([5,10,11,13],fill=col)
    d.point((6,7),fill=(20,20,30,255)); d.point((10,7),fill=(20,20,30,255)); d.line([(2,14),(14,2)],fill=hot)
def wave(d,col,hot):
    for y,c in ((6,hot),(10,col)):
        for x in range(1,15): d.point((x,round(y+2*math.sin(x*0.8))),fill=c)
def dune(d,col,hot):
    d.pieslice([2,6,14,18],180,360,fill=col); d.line([(3,4),(13,10)],fill=hot,width=2)
def shadow(d,col,hot):
    d.ellipse([3,3,9,9],fill=col); d.ellipse([7,7,13,13],outline=hot); d.point((10,10),fill=hot)
def spear(d,col,hot):
    d.line([(2,13),(11,4)],fill=(120,90,60,255),width=1); d.polygon([(11,4),(14,1),(13,6)],fill=hot)
    for y in (9,12): d.line([(5,y+1),(1,y+1)],fill=col)
def bolt(d,col,hot):
    d.polygon([(9,1),(4,9),(8,9),(6,15),(12,6),(8,6)],fill=hot); d.line([(9,1),(8,6)],fill=col)
def carrow(d,col,hot):
    d.line([(2,13),(12,3)],fill=(90,70,90,255)); d.polygon([(12,3),(9,4),(11,6)],fill=hot)
    for c in [(4,6),(6,3),(11,11)]: d.point(c,fill=col)
I={
 "erupcao_ardente":((90,20,10),(30,5,5),flame,(255,120,30,255),(255,230,120,255)),
 "sopro_do_imolador":((80,25,10),(25,5,5),cone,(255,90,20,255),(255,220,100,255)),
 "impacto_aniquilador":((60,40,40),(20,15,15),slam,(200,80,40,255),(255,160,60,255)),
 "terremoto":((70,45,25),(25,15,10),quake,(150,110,70,255),(255,120,40,255)),
 "colapso_do_vazio":((40,15,60),(10,5,20),vortex,(170,80,255,255),(90,230,255,255)),
 "soco_sismico":((55,45,40),(20,15,15),fist,(190,170,140,255),(120,100,80,255)),
 "postura_inabalavel":((40,50,70),(12,15,25),shield,(180,190,210,255),(255,210,90,255)),
 "redemoinho":((20,50,70),(5,15,25),spin,(110,200,255,255),(230,250,255,255)),
 "retalhar":((70,20,20),(25,5,5),slashes,(210,210,220,255),(255,80,80,255)),
 "ceifa_de_almas":((20,50,55),(5,15,20),soul,(90,220,230,255),(200,255,255,255)),
 "mare_cortante":((15,40,70),(5,10,25),wave,(60,140,255,255),(170,230,255,255)),
 "corte_do_deserto":((90,70,30),(35,25,10),dune,(230,190,110,255),(255,250,220,255)),
 "passo_sombrio":((35,20,45),(8,5,12),shadow,(120,60,170,255),(230,200,255,255)),
 "investida_ancestral":((60,60,30),(20,20,10),spear,(220,220,180,255),(240,230,120,255)),
 "onda_de_coral":((70,30,50),(20,8,15),wave,(255,120,150,255),(255,200,210,255)),
 "descarga_relampago":((30,40,70),(8,10,25),bolt,(150,200,255,255),(255,255,140,255)),
 "flecha_amaldicoada":((35,20,40),(10,5,12),carrow,(90,230,220,255),(170,255,240,255)),
}
for k,(c1,c2,fn,col,hot) in I.items():
    im,d=base(c1,c2); fn(d,col,hot); im.save(f'{OUT}/{k}.png')
print(len(I),'icones')
