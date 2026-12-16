# Tela do carro genérica: plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Um perfil que não é o Fox ganha a tela do carro com a foto do cliente, relógios na escala do carro dele e portas/faróis marcados por ele; o Fox fica idêntico.

**Architecture:** Regras puras (escala, marcações, modo da tela, quadro da foto, fluxo da marcação) em objetos testáveis; a UI liga as regras. A tela do Fox não é tocada: `CarScreenMode` decide qual tela abrir. Os dados novos entram no perfil como campos opcionais, com o Fox como padrão.

**Tech Stack:** Kotlin, Jetpack Compose (Canvas), JUnit 4. minSdk 27.

**Spec:** `docs/superpowers/specs/2026-12-15-tela-do-carro-generica-design.md`

## Global Constraints
- Android 8.1/API 27, 1024×600, 2 GB RAM, Mali-450: só desenho 2D em Compose, sem ML nem processamento pesado de imagem.
- Textos para o usuário em português. Sem teclado: marcação e escala por toque e −/+.
- Regra nova = objeto puro com teste unitário. Comando: `./gradlew testDebugUnitTest --tests "<classe>"` **a partir da raiz do repositório**.
- Pacote base `com.rocha.jancarlauncher` (abreviado `…`); fontes em `app/src/main/java/com/rocha/jancarlauncher/`, testes em `app/src/test/java/com/rocha/jancarlauncher/`.
- O perfil `fox` e a tela do Fox (`CarScreen`, `FoxCluster`, `CarPhoto.SPEC`) ficam **sem mudança de comportamento**: valores padrão novos = os do Fox.
- Versão 2.1.0, versionCode 38. Commits terminam com `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>`. Sem merge nem push sem pedir.

## Review Focus
1. Arquivo de perfil antigo (sem `cluster`/`markers`) abre com o Fox como padrão; escala inválida (giro 0, faixa vermelha ≥ máximo, velocidade 0) é corrigida, nunca quebra o desenho. Testes nas Tasks 1 e 2.
2. Toque na foto com bordas (foto mostrada ajustada à caixa) vira fração certa da imagem; toque nas bordas fora da imagem é ignorado. Teste na Task 5.
3. Foto retrato, pequena ou enorme não passa da caixa nem estoura memória; sem foto ou arquivo sumido mostra o aviso e o resto da tela funciona. Testes nas Tasks 3 e 4.
4. Porta sem marca com a porta aberta ainda mostra balão; farol sem marca não desenha brilho. Teste na Task 2.
5. O Fox migrado (id `fox`) continua na tela antiga e nunca cai no genérico. Teste na Task 3.

---

### Task 1: Escala dos relógios no perfil
**Files:**
- Create: `…/ui/car3d/ClusterScale.kt`
- Modify: `…/profile/CarProfile.kt`, `…/profile/ProfileStore.kt`
- Test: `…/ui/car3d/ClusterScaleTest.kt`, `…/profile/ProfileStoreTest.kt`

**Interfaces:**
- Produces: `data class ClusterScale(val rpmMaxK: Int, val redFromK: Float, val speedMax: Int)` com `companion { val FOX = ClusterScale(8, 6.5f, 200); fun sanitized(rpmMaxK: Int, redFromK: Float, speedMax: Int): ClusterScale }`, `val speedLabelStep: Int` (20 até 200; 40 acima) e `val speedLabels: List<Int>` (0..speedMax no passo). `CarProfile.cluster: ClusterScale = ClusterScale.FOX` (último parâmetro com padrão, depois de `version`).

- [ ] **Step 1: Testes que falham**
  `ClusterScaleTest`: `fox_isEightSixPointFiveTwoHundred` (FOX = 8, 6.5, 200 e `speedLabels` = 0,20,…,200); `speedLabels_stepFortyAbove200` (`speedMax=260` → 0,40,…,240 e 260 não aparece se não for múltiplo: usar `speedMax=240` → 0,40,…,240); `sanitized_fixesInvalid` (`rpmMaxK=0`→8; `redFromK >= rpmMaxK` → `rpmMaxK-1.5f`; `speedMax=0`→200; `speedMax=300`→280; `rpmMaxK=12`→10).
  `ProfileStoreTest`: `roundTrip_keepsCluster` (perfil com `ClusterScale(9, 7f, 240)` salva e lê igual); `oldFile_withoutCluster_isFox` (JSON sem a chave `cluster` → `ClusterScale.FOX`).
- [ ] **Step 2:** Rodar `./gradlew testDebugUnitTest --tests "com.rocha.jancarlauncher.ui.car3d.ClusterScaleTest" --tests "com.rocha.jancarlauncher.profile.ProfileStoreTest"`. Esperado: FALHA de compilação (`ClusterScale` não existe).
- [ ] **Step 3: Implementar** `ClusterScale` (faixas: `rpmMaxK` 6–10, `redFromK` ≥ 3 e < `rpmMaxK`, `speedMax` 160–280 de 20 em 20, arredondar para o múltiplo de 20 mais próximo) e o campo no perfil. `ProfileStore`: chave `cluster` = `{"r":8,"f":6.5,"s":200}`; ausente ou estragada → `FOX`; sempre passar por `sanitized`.
- [ ] **Step 4:** Mesmo comando. Esperado: PASSA.
- [ ] **Step 5: Commit** `feat(carro): escala dos relógios no perfil`.

### Task 2: Marcações na foto e `CarPhoto.Spec` do cliente
**Files:**
- Create: `…/ui/car3d/CarMarkers.kt`
- Modify: `…/profile/CarProfile.kt` (campo `markers: CarMarkers? = null` depois de `cluster`), `…/profile/ProfileStore.kt`
- Test: `…/ui/car3d/CarMarkersTest.kt`, `…/profile/ProfileStoreTest.kt`

**Interfaces:**
- Consumes: `CarPhoto.Spec`, `CarPhoto.Glow`, `CarPhoto.Door` (em `ui/car3d/CarPhoto.kt`); `androidx.compose.ui.geometry.Offset`.
- Produces: `data class CarMarkers(val head: Offset?, val fog: Offset?, val turnLeft: Offset?, val turnRight: Offset?, val doors: Map<CarPhoto.Door, Offset>)` com `fun toSpec(): CarPhoto.Spec` (cada ponto limitado a 0..1). Regras: `head` null → `head = emptyList()`; um farol gera um brilho de raio 0,020; `fog` raio 0,014; setas raio 0,012; porta sem marca → âncora padrão (`fallbackAnchor(door)`) espalhada no topo da foto: `x` = 0,15 + 0,14 × índice da porta em `Door.values()`, `y` = 0,08; `provisional = false`.
  `object MarkerKind` / ordem dos pedidos fica na Task 6.

- [ ] **Step 1: Testes que falham** (`CarMarkersTest`): `unmarkedDoor_getsFallbackAnchor` (sem marcas, `toSpec().doors` tem as 6 portas, todas com `y = 0.08f`); `markedDoor_keepsPoint`; `noHead_meansNoGlow` (`head=null` → `toSpec().head.isEmpty()`); `points_areClampedToPhoto` (`Offset(1.4f,-0.2f)` → `(1f, 0f)`); `oneHead_oneGlowRadius002`. `ProfileStoreTest`: `roundTrip_keepsMarkers` (cabeça, uma porta, sem milha) e `oldFile_withoutMarkers_isNull`.
- [ ] **Step 2:** Rodar `./gradlew testDebugUnitTest --tests "com.rocha.jancarlauncher.ui.car3d.CarMarkersTest" --tests "com.rocha.jancarlauncher.profile.ProfileStoreTest"`. Esperado: FALHA de compilação.
- [ ] **Step 3: Implementar** `CarMarkers` e a (de)serialização (`markers`: `{"head":[x,y],"fog":…,"tl":…,"tr":…,"doors":{"FrontLeft":[x,y],…}}`; pontos ausentes ficam de fora; porta desconhecida é ignorada).
- [ ] **Step 4:** Mesmo comando. Esperado: PASSA.
- [ ] **Step 5: Commit** `feat(carro): marcações da foto no perfil`.

### Task 3: Qual tela do carro abrir, título e aviso sem foto
**Files:**
- Create: `…/ui/car3d/CarScreenMode.kt`
- Modify: `…/ui/car3d/CarScreen.kt` (`CarRoute`, `CarScreenContent`)
- Test: `…/ui/car3d/CarScreenModeTest.kt`

**Interfaces:**
- Consumes: `CarProfile`, `LocalActiveProfile` (em `…/profile/ActiveProfile.kt`), `ClusterScale`, `CarMarkers.toSpec`.
- Produces: `enum class CarScreenMode { Fox, Generic }` com `companion fun of(p: CarProfile?): CarScreenMode` (`p?.id == "fox"` → `Fox`; senão `Generic`) e `fun title(p: CarProfile?): String` (nome do perfil em maiúsculas; `"FOX"` no modo Fox; `"CARRO"` sem perfil).

- [ ] **Step 1: Testes que falham** (`CarScreenModeTest`): `foxProfile_isFox` (usa `ProfileMigration.foxProfile()`); `otherProfile_isGeneric`; `noProfile_isGeneric`; `title_usesProfileNameUppercase` ("Meu Gol" → "MEU GOL"); `title_foxStaysFox`.
- [ ] **Step 2:** Rodar `./gradlew testDebugUnitTest --tests "com.rocha.jancarlauncher.ui.car3d.CarScreenModeTest"`. Esperado: FALHA (não compila).
- [ ] **Step 3: Implementar** `CarScreenMode` e ligar em `CarScreenContent`: o título usa `CarScreenMode.title(perfil)` em vez de `"FOX"`; em modo `Generic` a foto é `PhotoLoad.Missing` até a Task 4 (o `rememberCarPhoto()` atual segue só no modo Fox), `CarPhoto.SPEC` é trocado por `markers.toSpec()` (ou `CarMarkers(null,null,null,null,emptyMap()).toSpec()` sem marcas), a troca de cor fica desligada (`enabled = false`) e os relógios recebem a escala na Task 4. `PhotoLoad.Missing` mostra "Sem foto do carro. Escolha uma em Ajustes › Carro › Refazer o assistente". Modo `Fox` não muda nada.
- [ ] **Step 4:** Mesmo comando. Esperado: PASSA. Compilar com `./gradlew assembleDebug`.
- [ ] **Step 5: Commit** `feat(carro): tela do carro escolhe Fox ou genérica pelo perfil`.

### Task 4: Relógios na escala do perfil e foto do cliente
**Files:**
- Modify: `…/ui/car3d/FoxCluster.kt` (`AnalogGauge`: parâmetro `scale: ClusterScale = ClusterScale.FOX`; hoje `max = if (tach) 8f else 200f` e a faixa vermelha `6.5f..8f`), `…/ui/car3d/CarPhoto.kt` (`rememberCarPhoto(profile)`)
- Create: `…/profile/PhotoFrame.kt`
- Test: `…/profile/PhotoFrameTest.kt`

**Interfaces:**
- Consumes: `ClusterScale`, `CarScreenMode`, `PhotoLoad`, `CarProfile.photo` (`"file:<nome>"` em `filesDir/profile/`).
- Produces: `object PhotoFrame { fun of(hasTransparency: Boolean): Frame }` com `enum Frame { Cutout, Card }`; `rememberCarPhoto(profile: CarProfile?)` devolve `PhotoLoad.Ready(image, body = null)` do arquivo do perfil no modo genérico (reduzido a no máximo 1024×600 na leitura, `inSampleSize`), e o `car/photo.png` do Fox como hoje no modo Fox; arquivo sumido ou ilegível → `PhotoLoad.Missing`.

- [ ] **Step 1: Testes que falham** (`PhotoFrameTest`): `transparentPng_isCutout`, `opaquePhoto_isCard`. `ClusterScaleTest` ganha `tickLabels_followScale` (`ClusterScale(10, 8f, 280).speedLabels.last() == 280`).
- [ ] **Step 2:** Rodar `./gradlew testDebugUnitTest --tests "com.rocha.jancarlauncher.profile.PhotoFrameTest"`. Esperado: FALHA (não compila).
- [ ] **Step 3: Implementar.** `AnalogGauge`: o máximo, a faixa vermelha (`scale.redFromK`..`scale.rpmMaxK`), os números do conta-giros (0..`rpmMaxK`) e os do velocímetro (`speedLabels`) vêm do `scale`; com `ClusterScale.FOX` o desenho é o mesmo de hoje. `CarScreenContent` passa `profile.cluster` no modo genérico. O quadro vem da extensão do arquivo (`.png` = `Cutout`, porque a Task 5 só grava PNG quando há transparência; `.jpg` = `Card`). `Card` desenha a foto com cantos de 16 dp e um filete; `Cutout` solta, como hoje.
- [ ] **Step 4:** Mesmo comando e `./gradlew testDebugUnitTest` completo. Esperado: PASSA (o resto da suíte não muda).
- [ ] **Step 5:** Conferir no emulador o Fox pela prévia `CarPreviewActivity` (deve estar igual: giro até 8, faixa vermelha em 6,5). Anotar o resultado no ledger.
- [ ] **Step 6: Commit** `feat(carro): relógios na escala do perfil e foto do cliente`.

### Task 5: Foto com transparência e conversão do toque
**Files:**
- Modify: `…/profile/PhotoImporter.kt` (`import`: guardar PNG quando a foto tem transparência real)
- Create: `…/ui/setup/PhotoTap.kt`
- Test: `…/profile/PhotoImporterTest.kt`, `…/ui/setup/PhotoTapTest.kt`

**Interfaces:**
- Consumes: `CarPhoto.fit(imageW: Int, imageH: Int, box: Size): Pair<Offset, Size>` (em `ui/car3d/CarPhoto.kt`, devolve canto e tamanho da imagem dentro da caixa).
- Produces: `PhotoImporter.hasTransparency(pixels: IntArray): Boolean` (amostra até 4096 pixels; verdadeiro se ≥ 2% têm alfa < 250); `PhotoTap.toFraction(tap: Offset, imageW: Int, imageH: Int, box: Size): Offset?` (fração 0..1 da imagem; `null` se o toque cai fora da imagem, nas bordas); `import` grava `photo-<id>.png` se `hasTransparency`, senão `photo-<id>.jpg` como hoje.

- [ ] **Step 1: Testes que falham.** `PhotoImporterTest`: `hasTransparency_trueForCutout` (metade dos pixels alfa 0), `hasTransparency_falseForOpaque`, `hasTransparency_ignoresTinyCorners` (1% transparente → falso). `PhotoTapTest`: `tap_insideLetterboxed_mapsToImage` (imagem 200×100 em caixa 400×400: toque no centro → `(0.5, 0.5)`); `tap_inBorder_isNull` (toque em y=10 → null); `tap_exactCorner_isZeroZero`.
- [ ] **Step 2:** Rodar `./gradlew testDebugUnitTest --tests "com.rocha.jancarlauncher.profile.PhotoImporterTest" --tests "com.rocha.jancarlauncher.ui.setup.PhotoTapTest"`. Esperado: FALHA (não compila).
- [ ] **Step 3: Implementar.** Guardar PNG só quando houver transparência (JPEG não tem alfa); o resto do `import` (tamanho ≤ 1024×600, rotação EXIF) não muda.
- [ ] **Step 4:** Mesmo comando. Esperado: PASSA.
- [ ] **Step 5: Commit** `feat(perfil): foto com transparência e conversão do toque`.

### Task 6: Passo "Marcar na foto" e escala no assistente
**Files:**
- Create: `…/ui/setup/MarkerFlow.kt`, `…/ui/setup/MarkerStep.kt`
- Modify: `…/ui/setup/SetupFlow.kt` (`SetupStep.Marcas` entre `Foto` e `Paleta`), `…/ui/setup/SetupScreen.kt`
- Test: `…/ui/setup/MarkerFlowTest.kt`, `…/ui/setup/SetupFlowTest.kt`

**Interfaces:**
- Consumes: `CarMarkers`, `ClusterScale.sanitized`, `PhotoTap.toFraction`.
- Produces: `enum class MarkerKind(val prompt: String) { Head("Toque no farol"), Fog("Toque no farol de milha"), TurnLeft("Toque na seta do lado do motorista"), TurnRight("Toque na seta do outro lado"), FrontLeft("Toque na porta do motorista"), FrontRight("Toque na porta do passageiro"), RearLeft("Toque na porta de trás do motorista"), RearRight("Toque na porta de trás do passageiro"), Trunk("Toque no porta-malas"), Hood("Toque no capô") }`; `class MarkerFlow { val current: MarkerKind?; fun place(p: Offset); fun skip(); fun undo(): Boolean; val done: Boolean; fun result(): CarMarkers }` (ordem = a do enum; `undo` volta ao pedido anterior e apaga sua marca/pulo; `result()` aceita fluxo incompleto).

- [ ] **Step 1: Testes que falham** (`MarkerFlowTest`): `place_advancesAndStores`; `skip_leavesNull`; `undo_returnsToPreviousAndClears`; `undo_atStart_isFalse`; `incompleteFlow_resultKeepsWhatWasPlaced`; `done_afterLast`. `SetupFlowTest`: a ordem passa a ser Nome, Foto, Marcas, Paleta, Combustivel, Adaptador, Permissoes e `Marcas` pode ser pulado.
- [ ] **Step 2:** Rodar `./gradlew testDebugUnitTest --tests "com.rocha.jancarlauncher.ui.setup.MarkerFlowTest" --tests "com.rocha.jancarlauncher.ui.setup.SetupFlowTest"`. Esperado: FALHA (não compila).
- [ ] **Step 3: Implementar.** `MarkerStep`: a foto do rascunho ajustada à caixa, o pedido atual em cima, botões "Não aparece" e "Desfazer", pontos já marcados desenhados com o nome; toque convertido por `PhotoTap.toFraction`. Sem foto escolhida o passo mostra "Escolha uma foto no passo anterior" e só deixa "Pular". Passo "Tanque, motor e dados": três −/+ (giro máximo 6–10, faixa vermelha em passos de 0,5, velocidade máxima de 20 em 20) gravando `ClusterScale.sanitized`. `SetupScreen` guarda `markers` e `cluster` no rascunho e grava no `CarProfile` ao concluir.
- [ ] **Step 4:** Mesmo comando. Esperado: PASSA. Depois `./gradlew testDebugUnitTest assembleDebug`. Esperado: BUILD SUCCESSFUL.
- [ ] **Step 5: Commit** `feat(perfil): marcar farol e portas na foto e escala dos relógios no assistente`.

### Task 7: Versão, documentação e roteiro de teste
**Files:**
- Modify: `app/build.gradle.kts` (versionCode 38, versionName "2.1.0"), `app/CLAUDE.md`, `docs/superpowers/DONE.md`, `docs/superpowers/teste-emulador-2.0.0.md`

- [ ] **Step 1:** Subir a versão. `app/CLAUDE.md`: na seção "Perfil do carro e assistente", trocar "Fica do Fox mesmo com outro perfil" pela regra nova (`CarScreenMode`, marcações, escala, foto com transparência) e deixar claro que a troca de cor continua só do Fox.
- [ ] **Step 2:** `DONE.md`: roteiro de teste da 2.1.0 (assistente com marcação em foto de celular e em PNG recortado; abrir Painel › carro; abrir portas/faróis pela prévia; conferir que o Fox não mudou; perfil sem foto). `teste-emulador-2.0.0.md`: marcar o item 6 como corrigido.
- [ ] **Step 3:** Rodar `./gradlew testDebugUnitTest assembleDebug`. Esperado: BUILD SUCCESSFUL, 0 falhas. Conferir no emulador, instalação limpa: assistente com marcação, depois a tela do carro com o perfil de teste, e o perfil `fox` migrado igual à 2.0.0.
- [ ] **Step 4: Commit** `chore: versão 2.1.0 (versionCode 38), tela do carro genérica`.
