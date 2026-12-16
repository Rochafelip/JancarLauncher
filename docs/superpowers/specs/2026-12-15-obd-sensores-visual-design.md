# OBD › Sensores: visualização melhor (spec)

Data: 2026-12-15 · Versão alvo: 2.1.1 · Origem: pedido do dono, "analisar a tela OBD Sensores e ajustar para uma melhor visualização dos sensores".

## Como foi analisada

A prévia de debug `ObdClientPreviewActivity` ganhou `--ez mock true`: 30 sensores com valores plausíveis de um carro flex em marcha lenta quente, mini-gráficos de 120 leituras e um alerta ativo (água acima de 85 °C). Capturas em `docs/superpowers/specs/2026-12-15-obd-sensores-visual-img/` (emulador 1024×600, tamanho Grande; a 5ª no tamanho Extra). Os valores são falsos; o gráfico serrilhado dos contadores vem em parte do ruído que o simulado põe, mas mostra um defeito real do desenho (item 5).

## O que se vê hoje

A aba é: card "Sensores (o que o app usa)" + uma frase + uma lista única em 2 colunas, em ordem de número do PID, com 30 sensores = 15 fileiras de ~112 dp.

## Problemas (do mais ao menos grave)

1. **Os sensores começam fora da tela.** O card do checklist ocupa a primeira tela inteira (6 linhas ✓ + resumo) e a grade só aparece depois de rolar (`1-topo-checklist.png`). Quem abre a aba para ver o motor vê uma lista de ✓.
2. **Tudo tem o mesmo peso, na ordem do número do PID.** Giro, água, tensão e carga (o que se olha dirigindo ou na oficina) ficam espalhados entre "Ajuste de combustível banco 2" e "Distância desde apagar falhas". São 3 telas de rolagem sem agrupamento nem atalho para ir a um grupo (`2-grade-alerta.png`, `3-fim-da-lista.png`).
3. **Alerta some quando se rola.** O único sinal é a borda vermelha da célula; se o sensor em alerta está fora da tela, a aba parece normal. Não há contagem nem lista de alertas.
4. **Editar um alerta abre um buraco.** O painel de limites cresce dentro da célula; a vizinha da coluna do lado fica com a altura antiga e sobra um vazio (`5-editando-buraco.png`). No tamanho Extra só 3 fileiras cabem na tela (`4-tamanho-extra.png`).
5. **O mini-gráfico engana.** A escala vai do menor ao maior valor mostrado, então uma variação de 0,01 V ocupa a altura toda e um sensor parado ("0 km/h", "0 min") desenha uma serra. **Contadores** (tempo desde a partida, distância com a luz acesa, tempo com a luz acesa, distância desde apagar falhas) são monótonos ou constantes: o gráfico não diz nada e só gasta espaço. O mínimo e o máximo repetem o que o gráfico já sugere.
6. **Nomes longos quebram em duas linhas** ("Ajuste curto de combustível (banco 1)", "Distância com luz da injeção acesa"), deixando fileiras de alturas diferentes; o "PID 0C" aparece em todas as células embora só ajude quem sabe o que é.
7. **Sensores quase iguais repetidos.** Borboleta (11, 45, 47, 4C) e pedal (49, 4A) mostram o mesmo valor em seis células seguidas.

O que está bom e fica: valor grande e legível com unidade, o alerta por borda e número vermelhos, a leitura só com a aba aberta, o −/+ sem teclado, a lista "Também informados" no fim.

## Objetivos

1. Ao abrir a aba, **os sensores principais aparecem na primeira tela**, grandes.
2. Os demais ficam **agrupados** (Motor, Acelerador, Combustível, Ar e admissão, Escapamento e emissões, Elétrica, Contadores) com um filtro por grupo, sem rolar 3 telas até o que se procura.
3. **Alerta sempre visível**: contagem no topo e os sensores em alerta fixados no começo.
4. **Gráficos honestos**: escala com variação mínima, e sem gráfico onde não faz sentido.
5. Editar um alerta **sem estragar a grade**.

## Não objetivos

PIDs novos, fabricante, escrita no carro, som ou aviso no Painel, histórico gravado em disco, mudar o que o app lê ou o ritmo da leitura (continua um PID por vez, só com a aba aberta), mexer no Painel ou nas outras abas.

## Antiobjetivos

Mostrar menos sensores do que hoje (todos continuam acessíveis); esconder um alerta por filtro (o grupo "Alertas" e a contagem sempre existem); depender de teclado.

## Desenho

**Topo**: uma linha de estado, `Conectado · 30 sensores · 1 em alerta` (a parte do alerta em vermelho, só se houver), e o checklist "o que o app usa" **recolhido** numa linha de selos (`Giro ✓ Velocidade ✓ MAF ✓ Água ✓ Etanol ✓ Bateria ✓`). Toque na linha abre a lista completa de hoje. Abre sozinha se algum item faltar (✗), porque aí importa.

**Principais** (faixa de 6 cartões grandes, 3 por fileira, número em 44 sp com mini-gráfico): Giro (0C), Velocidade (0D), Água (05), Tensão do módulo (42), Carga do motor (04), Acelerador (49, senão 11). Só os que o carro informa; faltando algum, a faixa tem menos cartões. Estes não se repetem nos grupos.

**Filtro**: fileira de selos `Todos · Alertas (n) · Motor · Acelerador · Combustível · Ar · Escapamento · Elétrica · Contadores`; só aparecem grupos com sensores. `Todos` mostra os grupos em seções com título; escolher um grupo mostra só ele. `Alertas` mostra só os em alerta. A seção "Em alerta" também abre `Todos`, antes dos grupos.

**Célula** (2 ou 3 colunas, conforme a largura útil: 3 acima de 900 dp, senão 2): nome curto numa linha, valor grande e unidade à direita; mini-gráfico e "mín · máx" só em sensor que varia; o código do PID e o limite vão para o painel de edição.

**Mini-gráfico**: eixo com variação mínima por unidade (a escala nunca é menor que o piso: 1 para %, °C e km/h, 0,2 para V e g/s, 0,05 para lambda, ...). Linha reta quando a variação é menor que o piso. **Contadores não têm gráfico.**

**Editar alerta**: a célula tocada passa a ocupar a **fileira inteira** (as outras fileiras não mudam de altura) e mostra "PID xx", "Alerta abaixo de" e "acima de" com −/+ e "limpar".

## Decisões minhas (a confirmar)

- Os 6 principais e os grupos (tabela no plano) são escolha minha; trocar é editar uma lista.
- Nomes curtos: uma tabela explícita no código, com teste de que nenhum nome passa de 28 caracteres.
- Selos de filtro em vez de abas: mais perto do polegar na central e já é o padrão dos selos da tela OBD.

## Como saberemos

Com o simulado (`--ez mock true`), nos três tamanhos e no tema claro: a 1ª tela mostra os 6 principais; sem rolar chega-se a qualquer grupo pelo selo; o alerta aparece no topo sem rolar; editar não deixa buraco; o contador não desenha gráfico; sensor parado desenha linha reta. **Não testado no carro** (o carro real manda o que tiver).
