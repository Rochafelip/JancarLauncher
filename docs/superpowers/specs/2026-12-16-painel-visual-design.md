# Painel: defeitos de layout e acabamento visual (2.6.0)

Pedido do dono: fazer no Painel o mesmo das outras abas (analisar com dados falsos e melhorar o visual). Capturas em `2026-12-16-painel-visual-img/` (`DashPreviewActivity --ez obd true --ez moving true --ei rpm N --ei throttle N [--es mode Sport] [--es size Normal|Grande|Extra] [--ez light true]`).
O Painel é o desenho do dono (barra de giro, velocidade gigante, estilo GT): **identidade mantida**; a mudança é corrigir defeitos de encaixe e dar acabamento.

## O que encontrei
1. **Marcha cortada** (Grande, o tamanho padrão): o quadradinho da marcha fica com a metade de baixo cortada. O número da velocidade (156 sp com `lineHeight = size`) mais a linha "km/h + marcha" passa da altura da faixa; o texto ainda leva o espaçamento de fonte do Android.
2. **Extra**: o giro quebra em duas linhas ("240" / "0"); o botão vira "ZERA" / "R"; a linha de baixo estoura à direita (seta e carrinho das portas cortados).
3. **Faixa SHIFT/aviso ligada**: a faixa come a altura do meio e corta o bloco de consumo (a linha VIAGEM e o ZERAR ficam sob a faixa); a marcha com a seta de troca ("3 ↑4") empilha em duas linhas e encosta no "AGORA".
4. Detalhe: o gráfico do acelerador é fraco (área a 18%) e o rótulo "acelerador · 30 s" é minúsculo.

## Decisões
- Velocidade: `includeFontPadding = false` nos algarismos (tira o espaço que empurrava a marcha); a conta do `SpeedArea` não muda.
- Giro: tamanho = o menor entre o que a altura permite e o que a largura da coluna aguenta (`RpmArea.sp`), sem quebra de linha.
- ZERAR sem quebra de linha. Linha de baixo mais apertada (24 dp entre itens, em vez de 48) quando a largura útil é < 760 dp.
- Bloco de consumo **compacto** quando a faixa do meio tem < 200 dp (`ConsumptionSize.compact`): números 36/28 sp, sem a linha do R$ (continua tocável fora do aviso).
- Marcha ao lado da velocidade: "km/h" menor e a dica de troca sem quebra de linha.
- Gráfico do acelerador com área a 28%.

## Não-objetivos
Mudar a estrutura (colunas, barra de giro, botões do topo), cores, temas, o modo "cartões" do tema claro, ou qualquer regra de aviso/troca.
