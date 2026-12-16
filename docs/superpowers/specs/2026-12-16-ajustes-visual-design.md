# Ajustes: menos rolagem e interruptores (2.7.0)

Pedido do dono: continuar o desenvolvimento, revisando as telas com dados falsos como nas outras. Capturas em `2026-12-16-ajustes-visual-img/` (`SettingsPreviewActivity [--es size Normal|Grande|Extra] [--ez light true]`, só debug).

## O que encontrei
1. Os 13 cartões ficam numa coluna só, de largura total: cada um tem um parágrafo curto e um botão, então cabe ~1,5 cartão por tela e a lista toda dá umas 5 telas de rolagem, com a tela larga (1024 dp) meio vazia.
2. "Ligado · toque para desligar" é um botão comum: o estado não aparece de relance.

## Decisões
- Com **720 dp ou mais** de largura útil: **2 colunas** de cartões, com os cabeçalhos de grupo (Aparência, Carro, Sistema) em linha inteira e cartões da mesma fileira com a mesma altura. Abaixo disso (Extra) segue 1 coluna. Regra pura em `SettingsLayout`.
- `SettingsToggle`: interruptor desenhado (trilho + bolinha, azul ligado) com o texto Ligado/Desligado; usado em "Retomar a música" e "Modo seguro do Android Auto".
- A tela do assistente (`SetupScreen`) usa os mesmos cartões e **não muda** (1 coluna).

## Não-objetivos
Conteúdo, textos e ordem das seções; navegação; novas opções.
