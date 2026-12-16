# Viagens: meta de gasto do mês e dicas de economia (2.2.0)

Pedido do dono: "adicione uma feature para exportar esses dados, adicione alguma feature para ajudar o usuário nessas viagens". Uso principal que ele escolheu: **controlar o gasto**; começar por dicas e metas. **Exportação fica para a etapa seguinte** (o CSV atual grava numa pasta que ninguém alcança na central; ideias: pendrive, relatório mensal, mais colunas).

## Metas
- Cartão "META DO MÊS" na aba Viagens (entre o resumo e a viagem atual): gasto do mês em R$ (viagens do mês corrente, inclusive a atual), meta, barra de progresso, **projeção até o fim do mês** (gasto ÷ dias corridos × dias do mês), dias restantes e **custo por km** do mês.
- Estado: verde = projeção dentro da meta; âmbar = projeção passa da meta; vermelho = gasto já passou da meta.
- Meta definida tocando o cartão: −50 / −10 / +10 / +50 / desligar (sem teclado), R$ 0 a R$ 20.000, salva em `SettingsStore.monthlyGoalCents`.
- Sem preço do litro: o cartão pede os preços (que se definem no Painel) em vez de mostrar R$ errado. Sem meta: convite para definir.

## Dicas ("COMO ECONOMIZAR")
Regras puras (`obd/TripTips`) sobre as viagens guardadas; só aparecem com dado suficiente (≥ 2 viagens em cada grupo, com km/L válido):
1. **Tempo parado**: viagens com ≥ 25% parado rendem ≥ 15% menos que as outras.
2. **Viagens curtas** (< 5 km) rendem ≥ 15% menos que as longas.
3. **Quanto vale 1 km/L**: "subir a média 1 km/L economiza ~R$ N por mês nesse ritmo" (gasto do mês ÷ (média + 1)); só com gasto do mês e média.
No máximo 3 dicas; sem nenhuma, o cartão não aparece.

## Não-objetivos
Aviso fora da aba (sem som, sem Painel); metas por semana; exportação; qualquer mudança no que se grava por viagem.
