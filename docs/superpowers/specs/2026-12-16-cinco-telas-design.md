# Revisão visual de 5 grupos de telas (Home, Carro, Gaveta, Painel sobre o AA, telas pequenas)

Data: 2026-12-16. Continuação das revisões já feitas (Sensores, Viagens, Falhas, Conexão, Painel, Ajustes, Assistente). Capturas do estado atual em `2026-12-16-cinco-telas-img/` (Home nos 6 temas, Extra e claro; Carro; Gaveta).

## Intenção e por quê

O dono pediu para continuar melhorando o UX/UI tela por tela, sempre com dados de mock e capturas antes/depois. Restam as telas que o motorista mais vê (**Home**) e as que nunca foram revisadas com mock. O produto é para vários clientes (carros e centrais diferentes), então defeito de encaixe em tamanho Grande/Extra ou tema claro vira problema de suporte.

**Sucesso** = em cada tela, nos três tamanhos de interface (Normal, Grande, Extra) e nos temas claro e escuro, nada cortado, nada sobreposto, alvos de toque ≥ 48 dp e texto legível, comprovado por captura no emulador (1024×600, barra da central simulada com `--ei top 66` na Home).

## Metas, não-metas, anti-metas

- **Metas:** corrigir cortes, sobreposições e inconsistências visíveis; dar acabamento (espaçamento, hierarquia); deixar cada tela capturável com mock (prévias de debug).
- **Não-metas:** mudar a estrutura dos 6 temas da Home, o conteúdo e a ordem dos botões, cores dos tokens, regras de negócio (avisos, troca de marcha, consumo), navegação.
- **Anti-metas (seria falha mesmo funcionando):** perder a identidade de algum tema; botão menor que 48 dp; qualquer mudança que faça a Home pior com a central real (barra de status de ~66 px no topo); regressão nos testes.

## Restrições

- minSdk 27, Compose sem Material3; tela útil ~1024×534 dp na central; Grande (1,12, padrão) e Extra (1,3) reduzem a área útil.
- Previews só em debug; nenhum código de prévia vai para a release.
- Nada testado na central real: tudo é conferido no emulador `JancarCentral32` e por testes de unidade das regras puras.
- Sem merge, push ou release sem o dono pedir.

## Achados (da auditoria com mock, antes de mexer)

### 1. Home (6 temas)
1. **Botões do topo** (chave inglesa, claro/escuro, brilho, apps, Painel, power) são só ícones; o tamanho muda por tema (`HomeParts.TopButtons(size=…)`: 60 dp no padrão, 56 dp em três arranjos, 52 dp no Grade). No Grade os botões saem **de larguras diferentes entre si** (o último, o de apagar tela, fica visivelmente mais estreito que os outros): é aperto de espaço, não escolha.
2. **Dois ícones de sol quase iguais** lado a lado: "claro/escuro" (meio-sol) e "brilho" (sol com raios); não dá para distinguir sem tocar.
3. **Tema Carro:** o cartão do player encosta nos chips Wi-Fi/Bluetooth/GPS/Ajustes (sem folga).
4. **Extra (tema Atual):** chips e blocos principais colados, sem respiro; ícone e rótulo dos blocos apertados.
5. **Tema Central:** o título do player aparece cortado ("Garota de Ipanema · Tom …") e os botões laterais (48 dp) ficam longe do centro.
6. A **prévia da Home não mostra a foto de fundo**, então o contraste real do texto sobre a foto não é conferido (na Home real a foto do carro aparece; no emulador o perfil antigo tem uma foto de painel interno que enfraquece o contraste do player "Nada tocando").
7. Não conferido ainda: tema claro nos 6 temas (só Atual e Carro vistos), mídia ausente ("Nada tocando") em todos, título muito longo, rádio.

### 2. Tela do Carro
1. A prévia (`CarPreviewActivity`) **ignora o tamanho** (`--es size`) e só abre no modo Fox: o modo genérico (foto do perfil, marcas tocadas pelo cliente) **nunca foi visto rodando**.
2. O modo Fox está bom nos 3 tamanhos aparentes; título "FOX" fraco; seta de giro e balões legíveis.
3. Não conferido: foto comum (com fundo) em cartão, foto em retrato, perfil sem foto, balões com várias portas abertas, tema claro (a tela é sempre escura).

### 3. Gaveta de apps
1. **Rótulos cortados:** "NÃO INSTALADO" vira "NÃO INST…" em todos os blocos e "Música BT" vira "Música…".
2. Contraste fraco dos blocos de apps ausentes sobre a foto (ficam quase invisíveis); com nenhum app instalado a tela parece vazia.
3. Não conferido: estilo "Atual" (7 colunas, só nos temas A e B), tema claro, Extra.

### 4. Painel sobre o Android Auto (3 estilos)
Não auditado ainda (precisa de `OverlayPreviewActivity` com um app por trás). Pontos a verificar: Cartão, Barra e Compacto em cada estágio de aviso (normal, perto da troca, SHIFT), com e sem player, com e sem OBD, texto da faixa de aviso e o alvo de toque dos ⏮⏯⏭ (48 dp desenhado à mão).

### 5. Telas pequenas
Boas-vindas (4 posições do relógio), galeria de temas, painel de brilho, painéis de limite de velocidade e de preço, relatório de erros, tela apagada. Nenhuma tem prévia; várias exigem estado do app. Auditar com uma prévia única por tela.

## Abordagens consideradas

- **A. Uma tela de cada vez, auditoria → correção → captura** (escolhida): é o que funcionou nas 7 revisões anteriores; cada tela vira uma branch pequena e revisável, e o dono decide o merge de cada uma.
- **B. Redesenhar a Home com um sistema único de botões do topo para todos os temas:** mais bonito e consistente, mas muda a identidade dos 6 temas aprovados pelo dono. Rejeitada; fica só a **uniformização de tamanho e ícones**.
- **C. Só consertar os defeitos mais graves e parar:** rápido, mas deixa de fora as telas nunca vistas (Carro genérico, overlay, telas pequenas), que são as de maior risco para clientes novos.

## Decisões

- **Ordem:** Home → Gaveta → Carro (genérico) → Telas pequenas → Painel sobre o AA. (Home pelo uso; Gaveta é barata e tem o defeito mais claro; Carro precisa de prévia nova; Painel sobre o AA por último por ser difícil de verificar no emulador.)
- **Botões do topo da Home:** nunca menores que **56 dp** (o Grade sobe de 52) e **todos iguais entre si dentro de cada tema** (sem botão espremido); a conta das larguras de cada arranjo é refeita para o último botão não sair da tela. O ícone de **brilho** (`JIcons.Brightness`) troca para um glifo próprio (controles deslizantes) para não parecer o de claro/escuro (`JIcons.ThemeToggle`). Mantém a ordem e os grupos.
- **Folgas mínimas:** 12 dp entre o player e os chips (tema Carro) e entre chips e blocos (Extra).
- **Player no tema Central:** barra mais larga (560) para o título caber.
- **Gaveta:** nome e legenda em até 2 linhas (sem reticências); legenda dos ausentes passa a "Não instalado" com contraste maior; blocos ausentes com mais opacidade.
- **Prévias de debug novas/ampliadas:** `CarPreviewActivity --es size … --es profile generic [--es photo png|jpg|portrait|none]`; `ScreensPreviewActivity --es screen brilho|limite|preco|erros|galeria|boasvindas|apagada`; `HomePreviewActivity --ez photo true`.
- **Regras com teste de unidade** onde houver lógica pura (por exemplo: tamanho mínimo e largura igual dos botões do topo por tema; rótulo dos blocos da Gaveta). O resto é conferido por captura e registrado na spec/ledger.

## O que fica a critério de quem implementa

Valores finos de espaçamento e o desenho exato do novo glifo de brilho, desde que cumpram os critérios de sucesso e passem pela captura nos três tamanhos e dois temas.

## Riscos

- A Home tem 6 arranjos com layouts próprios: uma mudança no `TopButtons` pode empurrar o último botão para fora (a soma das larguras foi calibrada na 1.17.0).
- Telas pequenas dependem de estado do app (permissões, perfil); as prévias precisam fingir esse estado sem gravar dados reais.
- O Painel sobre o AA é uma `View` desenhada à mão fora do Compose; o emulador não tem Android Auto.
