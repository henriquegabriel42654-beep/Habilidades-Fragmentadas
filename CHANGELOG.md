# Changelog

## 0.5.0 — bônus de conjunto de armadura

- **Bônus de conjunto:** 89 conjuntos de armadura do pack (Minecraft, Cataclysm, Twilight Forest, Aether, Archers, Archers Expansion, Iron's Spells, Ars Elemental, Crystal Chronicles, Forbidden Arcanus, Ice and Fire, Fracture Atlas, Mystical Agriculture, Born in Chaos, Block Factory's Bosses e Create) dão um bônus passivo próprio quando as 4 peças estão vestidas.
- **Tipos de bônus:** atributos (vida, velocidade, armadura, dano, mana, poder de magia...), imunidades (fogo, raio, congelamento, queda, sufocar, veneno, lentidão), redução de dano por tipo ou por inimigo, dano extra contra alvos, efeitos ao golpear, roubo de vida, cura, XP, saque, flechas economizadas, tolerância no ponto fraco, furtividade, mobs que te ignoram e sem fome.
- **Balão das peças:** mostra "Conjunto <nome> (X/4)" e o bônus, em verde quando o conjunto está completo.
- **Config:** `config/habilidadesfragmentadas/conjuntos.json` (gerado de `conjuntos_padrao.json`; `versao_padrao` atualiza o arquivo e guarda o antigo como `.bak`). Peças de mods que não estão no pack são ignoradas.

## 0.4.8 — tiro perfeito e mira na superfície

- **Tiro perfeito (barra de carga do ReArm):** a flecha que sai no tempo perfeito ganha +0,2 bloco de tolerância no ponto fraco (fica 0,35 a 0,5 além da borda da mira). O tempo perfeito é o do próprio ReArm (Perfect Shot): é quando ele marca a flecha como crítica.
- **Mira nunca dentro do mob:** a mira agora fica na superfície da caixa de acerto do mob, no lugar exato em que a flecha vinda de você entra. Antes, olhando o mob na diagonal, ela ficava enterrada no canto.

## 0.4.7 — tolerância para quase-acertos

- **Ponto fraco:** um acerto um pouco fora da borda da mira também conta. A margem é invisível: 0,15 bloco até 12 blocos de distância, crescendo 0,01 por bloco depois disso, até 0,3. A mira na tela continua do mesmo tamanho.

## 0.4.6 — mira do tamanho exato do acerto

- **Mira do ponto fraco menor e exata:** a borda da mira agora é exatamente a área em que o acerto conta (antes a área era maior que o desenho). Ela também não pulsa mais de tamanho.
- **Teto de tamanho:** a área vai de 0,22 a 0,38 bloco de raio, conforme a largura do mob (antes chegava a 0,6+ e ficava enorme nos mobs grandes).

## 0.4.5 — ponto fraco do Forjonauta só racha a armadura

- **Forjonauta Férreo:** a flecha no ponto fraco não causa dano (desfeito o dano da 0.4.4). Ela some no ponto em vez de bater e voltar, e conta para o 3/3. O aviso na tela mostra "PONTO FRACO! ARMADURA RACHANDO" no lugar de "+75%". Para causar dano, continua sendo pelas costas quando ele fica frágil.

## 0.4.4 — flecha no ponto fraco do Forjonauta conta

- **Forjonauta Férreo:** a flecha que acerta o ponto fraco não bate mais na armadura e volta. Ela entra, causa o dano (com o +75%) e conta para o 3/3.

## 0.4.3 — flechas com efeito de volta e boss mais justo

- **Flechas espectrais e com efeito voltaram a funcionar:** o Archery Revamped troca toda flecha disparada pela flecha própria dele, que não aplicava o brilho da espectral nem a poção das flechas com efeito (em qualquer arco do pack). Agora, quando essa flecha causa dano, o efeito do item original é aplicado (brilho por 10 s; poção com a duração dividida por 8, igual ao Minecraft).
- **Aljava da Confusão:** a mesma flecha não conta mais como dois tipos (antes a espectral saía a cada dois tiros). Agora compara só o item e a poção.
- **Ponto fraco mais justo:** nos bosses ele troca de lugar a cada 5 s (antes 3 s); a área de acerto ficou maior (mínimo 0,6 bloco); e, se a flecha saiu antes de o ponto trocar, o lugar antigo ainda vale por 0,75 s.

## 0.4.2 — mira no lado certo

- **Ponto fraco sempre do lado de quem atira:** a mira agora fica na face do monstro virada para você, e não mais na frente do corpo dele. Antes, quando o monstro estava de costas, a mira aparecia "por cima" do corpo, mas o ponto de verdade ficava do outro lado.
- **Mais fácil de acertar:** área de acerto da mira um pouco maior (monstros 0,55 bloco; bosses 0,45).
- **Forjonauta Férreo:** com a mira certa, os acertos passam a contar. A cada 3 acertos ele fica frágil por 6 s, e mesmo assim só leva dano de quem estiver **atrás** dele (regra do próprio mod do Forjonauta).
- **Aljava da Confusão:** agora também funciona com a aljava do **Archery Revamped** (ela escolhia a flecha antes de qualquer outro mod). E ficou registrado no log do jogo (`latest.log`, linhas "[Aljava da Confusao]") o que a aljava faz nos primeiros tiros, para achar o problema com a aljava do Archers.

## 0.4.1 — aljava do Archers e acerto mais visível

- **Aljava da Confusão** agora também funciona com as aljavas do **Archers** (ex.: Aljava de Batalha, no slot "Aljava"), e com qualquer outra aljava que use o sistema do Spell Engine. As flechas guardadas nela entram na escolha (ordem: mão secundária, aljava, inventário), e a flecha escolhida sai de dentro da aljava.
- **Acerto no ponto fraco mais visível:**
  - Na tela de quem atirou aparece um **X vermelho em volta da mira** e o texto **"PONTO FRACO! +75%"**, que somem em menos de 1 segundo.
  - No mundo: um clarão no ponto atingido e muito mais partículas de crítico.
  - Som mais forte para quem atirou (o "ding" de acerto e um toque de ametista).

## 0.4.0 — Aljava da Confusão

- Novo item: **Aljava da Confusão**, com **slot próprio no Curios** ("Aljava da Confusão").
- Equipada, ela escolhe qual **tipo de flecha** sai a cada tiro de arco ou besta (normal, espectral, com poção, flechas de outros mods), entre as que você carrega. A flecha escolhida é a que é gasta.
- 3 modos:
  - **Sequência:** os tipos saem na ordem do inventário.
  - **Aleatório:** cada tiro sorteia um tipo (pode repetir).
  - **Baralho:** sorteia sem repetir até todos os tipos terem saído uma vez.
- Trocar o modo: tecla **V** (muda em Controles → Habilidades Fragmentadas) ou botão direito com a aljava na mão. O modo aparece na dica do item.
- **Compatível com a aljava do Supplementaries:** se ela estiver equipada, a Aljava da Confusão escolhe o espaço selecionado dela depois de cada tiro, seguindo o modo. Sem ela, usa as flechas do inventário.
- Receita: 3 couros em cima; flecha espectral, Núcleo de Fenda e flecha com efeito no meio; 3 couros embaixo.

## 0.3.6 — Forjonauta Férreo frágil

- **Forjonauta Férreo** (Mowzie's Mobs), o boss que só leva dano pelas costas e só quando está vulnerável: com o Monóculo do Caçador, cada **3 acertos no ponto fraco** deixam ele **frágil por 6 segundos**. Nesse tempo ele fica bem lento e pode ser ferido pelas costas, igual quando o machado dele fica preso no chão.
- Uma mensagem mostra o progresso ("Armadura do Forjonauta rachando: 2/3") e avisa quando ele fica frágil (som de escudo quebrando e partículas).
- As flechas no ponto fraco contam mesmo sem causar dano, porque fora do modo frágil ele não leva dano.

## 0.3.5 — bosses com a mira normal

- Os bosses voltaram a usar a mesma mira vermelha dos monstros comuns (desfeita a mira própria dos bosses da 0.3.3). A mira roxa nova fica só no núcleo das fendas.

## 0.3.4 — mira das fendas

- Trocada a textura da mira do núcleo instável das fendas pela arte nova (Mira-boss.png).

## 0.3.3 — mira dos bosses

- Os **bosses** agora mostram uma mira própria no ponto fraco (Mira-boss.png, roxa). Os monstros comuns continuam com a mira vermelha, e o núcleo das fendas com a mira dele.

## 0.3.2 — textura do monóculo

- Trocada a textura do item Monóculo do Caçador pela arte nova (Monóculo.png). O ícone do slot vazio no Curios continua o mesmo.

## 0.3.1 — mira nova

- Trocada a textura da mira do ponto fraco (Monóculo do Caçador) pela arte nova (Mira-habilidade.png). A mira roxa do núcleo das fendas continua igual.

## 0.3.0 — Monóculo do Caçador

- Novo item: **Monóculo do Caçador**, com **slot próprio no Curios** ("Monóculo").
- Com o monóculo equipado e um **arco ou besta na mão**, os monstros a até 24 blocos que você enxerga mostram uma **mira vermelha** no ponto fraco (cabeça, peito ou pernas).
- Flecha ou virote que passa pela mira causa **+75% de dano**, com som de crítico e partículas. O ponto muda de lugar a cada acerto e sozinho a cada 6 s (bosses: mira menor e troca a cada 3 s).
- Só as flechas de quem usa o monóculo contam.
- Nas fendas, o monóculo mostra o **núcleo instável** (mira roxa que gira em volta da fenda). Precisa do **Fendas do Colapso 1.7.0** ou mais novo: 5 acertos fecham uma fenda aleatória (recompensa pela metade) e, nas de território, cada acerto bane a onda atual (o boss continua obrigatório).
- Receita (mesa de trabalho): lingote de ouro em cima, painel de vidro + olho de aranha + painel de vidro no meio, um **Núcleo de Fenda** (qualquer tipo) embaixo.
- O mod agora precisa do **Curios** instalado (já está no pack).

## 0.2.2 — correção de travamento

- Corrigido: usar a **Saraivada** (besta) fechava o jogo (erro "cast.animation is null"). A habilidade estava sem animação de preparo; agora usa a animação de puxar e soltar.
- Conferidas todas as outras habilidades: nenhuma outra tinha esse problema.

## 0.2.1 — recarga mais visível

- A recarga das habilidades na barra do Spell Engine agora aparece em **vermelho**: o ícone fica escurecido em vermelho, um véu vermelho forte desce conforme a recarga acaba e uma borda vermelha fica em volta até a habilidade ficar pronta (antes era um véu branco fraco).
- Vale para todas as habilidades da barra, inclusive as do Spell Engine e do Archers.

## 0.2.0 — armas do Cataclysm

- 17 habilidades novas, uma temática para cada arma do L_Ender's Cataclysm (com ícone próprio):
  - **Incinerador**: Erupção Ardente (explosão de fogo ao redor que lança e queima).
  - **Imolador**: Sopro do Imolador (cone de fogo à frente).
  - **Aniquilador**: Impacto Aniquilador (golpe no chão, dano alto e lentidão).
  - **Forja Infernal** e **Brontes**: Terremoto (joga os inimigos para o alto e queima).
  - **Forja do Vazio**: Colapso do Vazio (vórtice que puxa e fere).
  - **Manopla da Guarda**: Soco Sísmico (avanço com soco de dano dobrado).
  - **Manopla do Baluarte**: Postura Inabalável (Resistência II e Absorção II).
  - **Manopla do Redemoinho**: Redemoinho (giro contínuo que puxa e corta).
  - **Retalhador**: Retalhar (5 cortes rápidos).
  - **Rasgador de Almas**: Ceifa de Almas (golpe largo com Murchar).
  - **Garras da Maré**: Maré Cortante (avanço com 3 golpes).
  - **Khopesh**: Corte do Deserto (avanço com corte largo).
  - **Athame**: Passo Sombrio (teleporta para trás do alvo, golpeia e enfraquece).
  - **Lança Ancestral**: Investida Ancestral (estocada longa).
  - **Lança e Bardiche de Coral**: Onda de Coral (varredura que empurra e deixa lento).
  - **Astrape e Ceraunus**: Descarga Relâmpago (eletricidade ao redor, lentidão forte e brilho).
  - **Arco Amaldiçoado**: Flecha Amaldiçoada (aplica Murchar) e Salto Evasivo.
- Nenhuma delas usa o botão direito das armas que já têm poder próprio: ficam nas teclas Spell Hotbar e não colocam a arma em recarga.
- Khopesh e Athame não recebem a Investida das espadas comuns, só a habilidade delas.
- O arquivo `atribuicoes.json` é atualizado sozinho quando o mod traz regras padrão novas (o antigo fica salvo como `atribuicoes.json.bak`).

## 0.1.0 — primeira versão (teste)

- Mod criado: **Habilidades Fragmentadas** (Minecraft 1.21.1, NeoForge), feito sobre o Spell Engine.
- 4 habilidades novas:
  - **Investida** (espadas): avança e golpeia tudo à frente com +50% de dano. Recarga 8 s.
  - **Flecha Perfurante** (arcos): flecha veloz que atravessa até 4 inimigos, +50% de dano. Recarga 10 s.
  - **Salto Evasivo** (arcos): salto para trás. Recarga 6 s.
  - **Saraivada** (bestas): 4 virotes em sequência que empurram. Recarga 12 s.
- As habilidades são somadas às que o Spell Engine já dá (o giro e as outras continuam).
- Arquivo `config/habilidadesfragmentadas/atribuicoes.json` decide quais armas recebem quais habilidades (por tipo, `#tag`, `~regex` ou id).
