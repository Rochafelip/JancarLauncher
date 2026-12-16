# Aba OBD › Viagens: visual (2.1.2)

Pedido do dono: rever a aba Viagens como se fez na Sensores (dados falsos, capturas, ajuste) e deixá-la mais bonita para o usuário.
Capturas antes/depois em `2026-12-15-obd-viagens-visual-img/`. Prévia: `ObdClientPreviewActivity --es tab Viagens --ez mock true [--es size Extra] [--ez light true]` (8 viagens + 1 ao vivo, só debug).

## O que estava ruim (capturas "antes")
1. Resumo e viagens eram frases em texto ("45,0 km · 1 h 38 min · R$ 19,45"); o km/L, o número que o motorista quer, ficava no meio da frase.
2. Nenhuma viagem dizia se foi boa ou ruim; só números iguais em cartões iguais.
3. A viagem atual era 4 linhas cinzas.
4. "toque para ver detalhes" repetido em todo cartão; "Melhor/Pior" solto entre o resumo e a atual.

## Decisões
- **Resumo**: Distância, Tempo, Gasto e Média em números grandes; Média na cor do nível e com "▲/▼ n vs. média" (só Hoje/Semana); barras do km/L das últimas 10 viagens (a mais nova mais clara). Em largura curta (Extra) o gráfico desce para baixo dos números. Sai a linha "Melhor/Pior" (o gráfico mostra, e o detalhe tem melhor/pior trecho).
- **Cor** (`obd/TripVisual`): verde = 5% acima da sua média geral; vermelho = 8% abaixo; azul (acento) = no meio.
- **Viagem atual**: ponto verde "VIAGEM ATUAL", média e "agora" (km/L dos últimos 5 min) grandes, distância/tempo/gasto, selos (parado, giro, água, bateria) e melhor/pior trecho.
- **Anteriores**: km · tempo · R$ à esquerda; km/L colorido com barra de comparação (melhor viagem = barra cheia) à direita; seta que gira ao abrir; um aviso (ex. "Água chegou a 108 °C") aparece já fechado.
- Sem mudar dados nem regras de gravação; o texto de `TripText` continua (usado também no CSV e nos testes).
