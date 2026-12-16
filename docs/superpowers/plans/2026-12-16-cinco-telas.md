# Revisão visual de 5 grupos de telas — Plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Corrigir cortes, sobreposições e inconsistências da Home, Gaveta, tela do Carro, telas pequenas e Painel sobre o Android Auto, comprovando cada correção por captura no emulador nos três tamanhos e nos dois temas.

**Architecture:** Cada grupo de telas é uma branch própria (`feat/home-visual`, `feat/gaveta-visual`, `feat/carro-visual`, `feat/telas-pequenas-visual`, `feat/overlay-visual`) saindo de `main`, com versão própria. Regras com lógica ficam em objetos puros testados na JVM (padrão do projeto); o resto é Compose conferido por prévia de debug + `adb screencap`. Antes de corrigir, cada tarefa audita com mock e guarda as capturas "antes".

**Tech Stack:** Kotlin, Jetpack Compose (sem Material3), JUnit na JVM, emulador `JancarCentral32` (1024×600), adb.

**Spec:** `docs/superpowers/specs/2026-12-16-cinco-telas-design.md` (achados, decisões, não-metas). Capturas "antes" já existentes em `docs/superpowers/specs/2026-12-16-cinco-telas-img/`.

## Global Constraints

- minSdk 27; sem Material3; Kotlin/Compose como já no projeto.
- Tamanhos de interface: Normal 1,0 · **Grande 1,12 (padrão)** · Extra 1,3; área útil da central ≈ 1024×534 dp. Conferir a Home com `--ei top 66`.
- Alvo de toque ≥ 48 dp (`Dimens.MinTouch`); botões do topo da Home ≥ **56 dp** e iguais entre si dentro de cada tema.
- Textos de interface em português do Brasil.
- Prévias e ganchos de teste **só em `src/debug`** (manifesto de debug em `app/src/debug/AndroidManifest.xml`); nada de prévia na release.
- Comandos: testes `./gradlew testDebugUnitTest --tests "<classe>"` **da raiz do repo**; build `./gradlew assembleDebug`; adb com `MSYS_NO_PATHCONV=1` e `PATH` incluindo `$LOCALAPPDATA/Android/Sdk/platform-tools`; captura `adb exec-out screencap -p > arq.png`.
- Arquivos-fonte podem ser CRLF: edições multilinha por script node que normaliza `\r\n` e restaura (padrão já usado); nunca `${...}` dentro de `node -e "..."` no bash.
- Commit com o trailer `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>`. **Sem merge, push ou release sem o dono pedir.**
- Cada versão sobe `versionCode`/`versionName` em `app/build.gradle.kts` (hoje 47 / 2.8.0) e atualiza `app/CLAUDE.md` e `docs/superpowers/DONE.md`.

## Review Focus

Entradas e condições que a spec implica e que nenhum teste automático exercita; cada linha vira uma captura obrigatória na tarefa que cuida dela:

1. **Home sem mídia** ("Nada tocando" + Música · Rádio) nos 6 temas e nos 3 tamanhos: o cartão não pode empurrar chips ou blocos para fora (Tarefa 2).
2. **Título de faixa muito longo** (`--es media long`) em cada tema: cortar com reticências sem quebrar o layout (Tarefa 2).
3. **Gaveta com 0 apps instalados e com todos** (os 13 + extras): nenhum rótulo cortado, nenhuma linha vazia estranha (Tarefa 3).
4. **Tela do Carro sem foto, com foto retrato e com foto comum (fundo opaco)**: nada fora da caixa, balões legíveis, aviso claro quando não há foto (Tarefa 4).
5. **Painel sobre o AA sem nenhum dado** (sem CAN, sem OBD, sem mídia): a faixa não pode aparecer vazia nem tampar o Android Auto (Tarefa 6).

---

### Task 1: Botões do topo da Home (tamanho, largura igual, glifo do brilho)

**Branch:** `feat/home-visual` (criar de `main`; as Tarefas 1 e 2 formam a versão 2.9.0)

**Files:**
- Create: `app/src/main/java/com/rocha/jancarlauncher/ui/home/TopButtonMetrics.kt`
- Create: `app/src/test/java/com/rocha/jancarlauncher/ui/home/TopButtonMetricsTest.kt`
- Modify: `app/src/main/java/com/rocha/jancarlauncher/ui/home/HomeLayouts.kt` (`HomeParts.TopButtons` e as 5 chamadas, hoje em `:302`, `:331`, `:452`, `:507`, `:534`)
- Modify: `app/src/main/java/com/rocha/jancarlauncher/ui/icons/Icons.kt` (novo glifo `JIcons.Sliders`)

**Interfaces:**
- Produces:
  - `object TopButtonMetrics { const val MIN_DP = 56f; fun clamp(sizeDp: Float): Float; fun rowWidthDp(sizeDp: Float): Float }` — `clamp` = `max(sizeDp, MIN_DP)`; `rowWidthDp` = largura da fileira horizontal dos 6 botões em 4 grupos [1,2,2,1] = `6*size + 2*5 + 3*13` (5 dp dentro do grupo, 13 dp entre grupos, como em `TopButtons`).
  - `JIcons.Sliders: ImageVector` (dois controles deslizantes), usado no botão de brilho.
- Consumes: `HomeParts.TopButtons(size: Dp, iconSize: Dp, vertical: Boolean)`; `JIcons.Brightness`, `JIcons.ThemeToggle`.

- [ ] **Step 1: Write the failing test** `TopButtonMetricsTest`: `clamp(52f) == 56f`, `clamp(60f) == 60f`, `rowWidthDp(56f) == 385f`, `rowWidthDp(60f) == 409f`.
- [ ] **Step 2: Run test to verify it fails.** `./gradlew testDebugUnitTest --tests "*TopButtonMetricsTest"` — Expected: erro de compilação "Unresolved reference 'TopButtonMetrics'".
- [ ] **Step 3: Implement** `TopButtonMetrics` como acima.
- [ ] **Step 4: Run test to verify it passes.** Expected: 4 testes verdes.
- [ ] **Step 5: Audit (antes).** Capturar os 6 temas em Grande/escuro: `HomePreviewActivity --es layout <Atual|Dock|Tocando|Central|Carro|Grade> --es media music --es size Grande --ei top 66` (já feito em `…cinco-telas-img/`). Anotar, por tema, onde o último botão fica e a largura de cada botão.
- [ ] **Step 6: Apply `TopButtonMetrics.clamp` dentro de `HomeParts.TopButtons`** (o tamanho recebido nunca fica abaixo de 56 dp) e corrigir as chamadas que passavam 52 dp (Grade, `:534`). Onde a conta (`rowWidthDp`) não couber na largura do arranjo, mudar o **arranjo** (espaço entre grupos ou posição do bloco), não o tamanho do botão. Todos os botões de um tema com a mesma largura.
- [ ] **Step 7: Desenhar `JIcons.Sliders`** (duas linhas horizontais com um botão circular em cada, em posições diferentes; mesmo traço e proporção dos outros glifos do arquivo) e usá-lo em `JIconButton(JIcons.Sliders, "Ajustar brilho", …)`. `JIcons.Brightness` pode ficar sem uso ou ser removido se nada mais o usa (`grep`).
- [ ] **Step 8: Capturar (depois)** os 6 temas × Normal/Grande/Extra em escuro e Atual/Carro em claro. Expected: os 6 botões visíveis, mesma largura, nenhum cortado na borda direita; o de brilho distinguível do de claro/escuro. Salvar em `…cinco-telas-img/home-topo-*.png`.
- [ ] **Step 9: Commit** `feat(home): botoes do topo com tamanho minimo e glifo proprio para o brilho`.

---

### Task 2: Folgas e player da Home + prévia com foto (versão 2.9.0)

**Branch:** `feat/home-visual` (continua)

**Files:**
- Modify: `app/src/main/java/com/rocha/jancarlauncher/ui/home/HomeLayouts.kt` (arranjos Carro/F, Atual/A, Central/E)
- Modify: `app/src/main/java/com/rocha/jancarlauncher/ui/home/Player.kt` (só se o título precisar de regra nova)
- Modify: `app/src/debug/java/com/rocha/jancarlauncher/HomePreviewActivity.kt` (extra `--ez photo true`)
- Modify: `app/build.gradle.kts` (2.9.0 / 48), `app/CLAUDE.md`, `docs/superpowers/DONE.md`

**Interfaces:**
- Consumes: `HomeLayout`, `HomeParts`, `PlayerBar(np, a, modifier)` / `PlayerCard(np, a, modifier)` (a largura vem pelo `Modifier`, ex. `Modifier.width(560.dp)`); prévia `HomePreviewActivity` (`--es layout`, `--es media none|music|radio|long`, `--es size`, `--ei top`, `--ez light`).
- Produces: `HomePreviewActivity --ez photo true` (usa o fundo de verdade da Home com a foto embutida do Fox).

- [ ] **Step 1: Prévia com foto.** Acrescentar `--ez photo true` na `HomePreviewActivity` para desenhar o mesmo fundo que a Home real (foto do carro com o véu do tema). Build + uma captura para confirmar.
- [ ] **Step 2: Audit (antes), com foto.** Capturar os 6 temas em Grande/escuro com `--es media none` e com `--es media long`; mais Atual e Carro em Extra e claro. Listar: sobreposições, cortes, contraste do texto sobre a foto.
- [ ] **Step 3: Tema Carro (F):** 12 dp livres entre o `PlayerCard` e a fileira de chips. Conferir em Normal/Grande/Extra.
- [ ] **Step 4: Tema Atual (A) em Extra:** 12 dp entre os chips e os blocos principais; ícone e rótulo dos blocos sem se tocar.
- [ ] **Step 5: Tema Central (E):** barra do player com largura 560 dp para o título não ser cortado em `--es media music`; título longo termina com reticências.
- [ ] **Step 6: Contraste sobre a foto.** Se algum texto ficar abaixo de ~4,5:1 sobre a foto clara (relógio, data, título do player), reforçar o véu do tema **só naquele elemento** (sombra ou véu local), sem mudar o resto.
- [ ] **Step 7: Capturar a matriz da Review Focus 1 e 2** (sem mídia e título longo) nos 6 temas × 3 tamanhos × 2 temas de cor (36 capturas; salvar em `…cinco-telas-img/home-matriz/`, ver todas e anotar o que sobrou no ledger se algo não for corrigido).
- [ ] **Step 8: Suíte completa** `./gradlew testDebugUnitTest assembleDebug --rerun-tasks` — Expected: BUILD SUCCESSFUL, 0 falhas.
- [ ] **Step 9: Versão 2.9.0, docs, commit** `feat(home): folgas, player e contraste nos 6 temas (2.9.0)`. Parar e avisar o dono; **não** mesclar sem pedido.

---

### Task 3: Gaveta de apps (versão 2.10.0)

**Branch:** `feat/gaveta-visual` (de `main`)

**Files:**
- Create: `app/src/main/java/com/rocha/jancarlauncher/ui/drawer/DrawerTag.kt`
- Create: `app/src/test/java/com/rocha/jancarlauncher/ui/drawer/DrawerTagTest.kt`
- Modify: `app/src/main/java/com/rocha/jancarlauncher/ui/drawer/DrawerScreen.kt` (`DrawerItem.tag` em `:63`, blocos da grade e do estilo Atual)

**Interfaces:**
- Produces: `object DrawerTag { fun of(enabled: Boolean, kind: Kind): String }` — `false` → `"Não instalado"`, `true` + `Kind.App` → `"App"`, senão `"Sistema"`. (`Kind` = `launch/AppTarget.kt`: `enum class Kind { App, System }`, o mesmo de `DrawerEntry.tag`.)
- Consumes: `DrawerEntry`, `DrawerItem`, `DrawerCatalog`.

- [ ] **Step 1: Write the failing test** `DrawerTagTest` com os 3 casos acima.
- [ ] **Step 2: Run test to verify it fails.** `./gradlew testDebugUnitTest --tests "*DrawerTagTest"` — Expected: "Unresolved reference 'DrawerTag'".
- [ ] **Step 3: Implement `DrawerTag.of`** e usar em `DrawerItem.tag` (o texto sai de `DrawerTag`, a caixa-alta vem do estilo, como hoje).
- [ ] **Step 4: Run test to verify it passes.**
- [ ] **Step 5: Audit (antes):** Gaveta nos estilos Grade e Atual (temas A/B), Normal/Grande/Extra, escuro/claro, com 0 apps instalados (emulador atual) e com vários (instalar 2–3 apps de teste ou simular a lista; se preciso, extra de prévia). Já visto: rótulos "NÃO INST…" e "Música…".
- [ ] **Step 6: Nome e legenda em até 2 linhas** (`maxLines = 2`, sem reticências no caso comum); legenda dos ausentes com contraste maior e blocos ausentes com opacidade suficiente para ler o nome (≥ 60%).
- [ ] **Step 7: Capturar (depois)** a matriz da Review Focus 3 (0 apps e todos) em Grade e Atual × 3 tamanhos × 2 temas.
- [ ] **Step 8: Suíte completa, versão 2.10.0 (49), docs, commit** `feat(gaveta): rotulos sem corte e blocos ausentes legiveis (2.10.0)`.

---

### Task 4: Tela do Carro: prévia genérica e correções (versão 2.11.0)

**Branch:** `feat/carro-visual` (de `main`)

**Files:**
- Modify: `app/src/debug/java/com/rocha/jancarlauncher/CarPreviewActivity.kt` (extras `--es size`, `--es profile generic`, `--es photo png|jpg|portrait|none`, `--ez marks true`)
- Modify: `app/src/main/java/com/rocha/jancarlauncher/ui/car3d/` (tela genérica e o que a auditoria apontar)
- Create (debug): fotos de teste geradas em tempo de execução a partir de `assets/car/photo.png` (PNG recortado) e de uma imagem comum (a foto de fundo `res/drawable-nodpi/home_wallpaper.jpg`); retrato = a mesma imagem girada em memória. Nada de binário novo no repo.
- Modify: `app/build.gradle.kts` (2.11.0 / 50), `app/CLAUDE.md`, `docs/superpowers/DONE.md`

**Interfaces:**
- Consumes: `CarScreenMode.of(perfil)`, `rememberCarPhoto(perfil, generic = true)`, `PhotoFrame` (em `profile/`), `ClusterScale`, `CarMarkers`/`CarPhoto.Spec`, `CarProfile` (confirmar as assinaturas em `ui/car3d/` antes de usar). A prévia atual já aceita `--es open`, `--ez lights`, `--es turn`, `--ei rpm|speed|fuel`, `--ez obd|light|demo`, `--es paint`.
- Produces: `CarPreviewActivity` com um `CarProfile` falso em memória (`id = "preview"`, nome "Meu carro", `ClusterScale` de um motor diesel de 6 mil rpm), sem gravar em `ProfileStore`.

- [ ] **Step 1: Prévia.** Aceitar `--es size` (via `UiScaleProvider`) e o modo genérico com perfil falso e as 4 variações de foto; `--ez marks true` põe marcas de exemplo (farol, setas, 4 portas, porta-malas). Build e uma captura de cada.
- [ ] **Step 2: Audit (antes).** Capturar o genérico com foto PNG recortada, foto comum, foto retrato e sem foto, em Normal/Grande/Extra, com `--es open fl,fr,rl,rr,trunk --ez lights true --es turn left`. Listar cortes, balões fora da caixa, foto esticada, aviso sem foto.
- [ ] **Step 3: Corrigir o que a auditoria achar**, com estes critérios fixos: foto sempre dentro da caixa (`ContentScale.Fit`, sem cortar o carro), balões dentro da tela e sem sobreposição, escala dos relógios legível nos 3 tamanhos, sem foto = aviso curto e legível (não uma caixa vazia). Escrever, antes de cada correção de regra pura (por exemplo posição de balão), o teste que falha.
- [ ] **Step 4: Capturar (depois)** a mesma matriz do Step 2 + o modo Fox em 3 tamanhos (Review Focus 4).
- [ ] **Step 5: Suíte completa, versão 2.11.0, docs, commit** `feat(carro): tela generica conferida e corrigida nos 3 tamanhos (2.11.0)`.

---

### Task 5: Telas pequenas (versão 2.12.0)

**Branch:** `feat/telas-pequenas-visual` (de `main`)

**Files:**
- Create (debug): `app/src/debug/java/com/rocha/jancarlauncher/ScreensPreviewActivity.kt` + entrada no `app/src/debug/AndroidManifest.xml`
- Modify: `ui/welcome/WelcomeScreen.kt`, `ui/home/ThemePicker.kt`, `ui/home/BrightnessPanel.kt`, `ui/dash/SpeedLimitPanel.kt`, `ui/dash/PricePanel.kt`, `ui/settings/CrashReportScreen.kt` (composable `CrashReportSection`), `ui/screenoff/ScreenOffScreen.kt` (só o que a auditoria apontar)
- Modify: `app/build.gradle.kts` (2.12.0 / 51), `app/CLAUDE.md`, `docs/superpowers/DONE.md`

**Interfaces:**
- Produces: `ScreensPreviewActivity --es screen brilho|limite|preco|erros|galeria|boasvindas|apagada [--es size …] [--ez light true]`, cada uma montando a tela com estado falso (sem gravar preferências reais: usar `remember { mutableStateOf(...) }`; no relatório de erros, um `CrashStore(dir)` num diretório temporário com 3 arquivos falsos (`CrashEntry(file, wallMs, firstLine)`); como `CrashReportSection` lê `app.crashes`, a prévia injeta o store por um parâmetro novo com padrão `app.crashes`).
- Consumes: os composables listados acima com os parâmetros que já têm (`onClose`, `onSave`, etc., vazios na prévia); `CrashReportSection` (hoje sem parâmetros) ganha `store: CrashStore` com padrão `(LocalContext.current.applicationContext as JancarApp).crashes`.

- [ ] **Step 1: Prévia única** com as 7 telas; build e uma captura de cada em Grande/escuro.
- [ ] **Step 2: Audit (antes):** as 7 telas × Normal/Grande/Extra × escuro/claro (42 capturas em `…cinco-telas-img/pequenas-antes/`). Listar cortes, alvos < 48 dp, contraste fraco, texto que não cabe (principalmente os painéis de limite e preço e o relatório de erros com muitas linhas).
- [ ] **Step 3: Corrigir por tela**, uma por vez, na ordem: painel de brilho, limite de velocidade, preço, galeria, relatório de erros, Boas-vindas, tela apagada. Para cada regra pura nova (por exemplo passo do −/+ do preço), teste que falha primeiro.
- [ ] **Step 4: Capturar (depois)** a mesma matriz e comparar lado a lado com o "antes".
- [ ] **Step 5: Suíte completa, versão 2.12.0, docs, commit** `feat(telas): paineis e telas pequenas conferidos nos 3 tamanhos (2.12.0)`.

---

### Task 6: Painel sobre o Android Auto (versão 2.13.0)

**Branch:** `feat/overlay-visual` (de `main`)

**Files:**
- Modify: `app/src/main/java/com/rocha/jancarlauncher/overlay/AutoOverlay.kt` (desenho dos 3 estilos) e `OverlayStyle.kt` se preciso
- Modify (debug): `OverlayPreviewActivity.kt` (extras para estágio, sem dados, sem mídia, tamanho)
- Modify: `app/build.gradle.kts` (2.13.0 / 52), `app/CLAUDE.md`, `docs/superpowers/DONE.md`

**Interfaces:**
- Consumes: `OverlayPreviewActivity --es pkg <app> --es style Cartao|Barra|Compacto [--es stage near|shift] [--es track …] [--ez noplayer true] [--ez off true]`; `OverlayPolicy`, `OverlayPlayer`.
- Produces: extras novos de prévia `--ez nodata true` (sem velocidade, giro, consumo) e `--ez longtrack true`.

- [ ] **Step 1: Audit (antes).** Com `--es pkg com.google.android.deskclock` por trás (o emulador não tem AA), capturar os 3 estilos × normal/near/shift × com e sem player × `--ez nodata true`. Lembrar: o emulador Android 12+ limita a opacidade; anotar essa diferença da central (8.1).
- [ ] **Step 2: Corrigir** o que a auditoria achar. Critérios fixos: texto legível sobre fundo claro e escuro do app de trás; ⏮⏯⏭ com alvo de 48 dp; **sem nenhum dado a faixa some** (já é a regra: confirmar que continua valendo e que não sobra uma barra vazia, Review Focus 5); título longo com reticências sem empurrar os botões.
- [ ] **Step 3: Teste unitário** para toda regra pura que mudar (`OverlayPolicy`/`OverlayStyle` já têm testes; estender, não substituir).
- [ ] **Step 4: Capturar (depois)** a mesma matriz.
- [ ] **Step 5: Suíte completa, versão 2.13.0, docs, commit** `feat(overlay): painel sobre o Android Auto conferido nos 3 estilos (2.13.0)`.

---

### Fechamento

- [ ] **Cada branch** termina com a suíte verde e um resumo ao dono (o que mudou, o que ficou sem conferir). **Mesclar em `main`, enviar e apagar a branch só quando o dono pedir**, uma por vez, como nas rodadas anteriores. Releases (`gh release create`) só a pedido.
- [ ] **Registrar no `docs/superpowers/ledger.md`** o que a matriz de capturas mostrou e não foi corrigido (decisão consciente), para a próxima rodada.
