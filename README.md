# Habilidades Fragmentadas

Mod do modpack **Minecraft fragmentado** (Minecraft 1.21.1, NeoForge 21.1).
Expande as habilidades de armas do **Spell Engine** (obrigatório) com habilidades novas.

## Como funciona

- Cada habilidade é um arquivo JSON em `src/main/resources/data/habilidadesfragmentadas/spell/`,
  no mesmo formato das habilidades do Spell Engine e do Archers.
- Ícones: `assets/habilidadesfragmentadas/textures/spell/<habilidade>.png` (16x16).
- Nomes e descrições: `assets/habilidadesfragmentadas/lang/pt_br.json` e `en_us.json`.
- Ao iniciar o mundo, o mod soma as habilidades às armas conforme
  `config/habilidadesfragmentadas/atribuicoes.json` (criado na primeira vez).

### Regras do arquivo de atribuições

```json
{ "nome": "Arcos", "tipo": "arco", "itens": ["#c:tools/bow"], "excluir": [],
  "habilidades": ["habilidadesfragmentadas:flecha_perfurante"] }
```

- `tipo`: `espada`, `machado`, `maca`, `tridente`, `arco`, `besta`.
- `itens` / `excluir`: `#tag`, `~regex` (no id do item) ou id exato.
- Armas que já vêm com habilidades próprias de fábrica (ex.: armas do Archers) não são alteradas.
- `versao_padrao`: quando o mod traz regras padrão com número maior, o arquivo é trocado (o antigo vira `.bak`). Para manter suas edições, aumente esse número no seu arquivo.
- Os scripts em `tools/` geram as habilidades e ícones das armas do Cataclysm.

## Como usar no jogo

As habilidades aparecem na barra de habilidades do Spell Engine quando a arma está na mão.
A primeira habilidade de uma espada fica no botão direito; as outras usam as teclas
**Spell Hotbar 1, 2, 3...** (Opções → Controles → Spell Engine), que vêm sem tecla definida.

## Versões

Cada push gera uma Release com o jar. Veja o [CHANGELOG](CHANGELOG.md).
