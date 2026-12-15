# Produto multi-carro: plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Entregar as 5 fases da spec: Android Auto estável, logs em arquivo, apagar códigos seguro com biblioteca maior, Viagens/sensores com mais detalhe e perfil do carro com assistente.

**Architecture:** Regras puras em objetos Kotlin testáveis (padrão do projeto: `OverlayPolicy`, `RestartPolicy`, `Scanner`) e a UI Compose só liga as regras. Escrita no carro (modo 04) passa pela mesma `ElmGate` (`ObdClient.exclusive`) da leitura. O perfil do carro é um JSON versionado em `filesDir`; o Fox é o primeiro perfil, migrado das configurações atuais.

**Tech Stack:** Kotlin, Jetpack Compose, DataStore (`SettingsStore`), JUnit 4 em `app/src/test`. minSdk 27.

**Spec:** `docs/superpowers/specs/2026-12-15-produto-multicarro-design.md`

## Global Constraints
- Android 8.1/API 27, 1024×600, 2 GB RAM, sem root, só OpenGL ES 2.0; Kotlin + Compose.
- Textos para o usuário em português.
- Todo comportamento novo = regra pura com teste unitário.
- O perfil do Fox não pode mudar de comportamento após atualizar (tema, escolhas e foto mantidos).
- Nenhum dado pessoal nem placa nos logs.
- Fotos: só a que o cliente escolhe; nenhuma foto de terceiros embutida.
- Sem licença/pagamento. Versões: 1.18.0 (fases 1–2), 1.19.0 (fase 3), 1.20.0 (fase 4), 2.0.0 (fase 5).
- Comando de teste: `./gradlew testDebugUnitTest --tests "<classe>"` (a partir da raiz do repositório).
- Pacote base: `com.rocha.jancarlauncher` (abreviado `…` abaixo), fontes em `app/src/main/java/com/rocha/jancarlauncher/`, testes em `app/src/test/java/com/rocha/jancarlauncher/`.

## Review Focus
1. Crash com o Android Auto à frente não pode gastar o limite de 3 reinícios/min (a checagem do AA vem antes de `RestartPolicy.allow`). Teste na Task 1.
2. Sem permissão de uso (`foreground == null`) o modo seguro não pode quebrar nem travar a consulta. Teste na Task 1.
3. Adaptador que responde `NO DATA`, `?`, vazio, ou cai no meio do modo 04 nunca vira "apagado"; códigos permanentes (0A) que continuam não contam como "voltou". Testes na Task 8.
4. O log em arquivo falhando (pasta sem escrita, arquivo estragado) não pode gerar crash do app. Teste na Task 5.
5. Perfil/foto corrompidos ou ausentes caem no Fox/papel de parede embutido, sem crash; foto enorme é reduzida. Testes nas Tasks 16, 19 e 20.

---

# Fase 1 · Android Auto estável

### Task 1: Regras do AA (`AaGuard`) e crash sem puxar a Home
**Files:**
- Create: `…/overlay/AaGuard.kt`
- Modify: `…/boot/CrashRestarter.kt` (handler, hoje chama `policy.allow` direto)
- Test: `…/overlay/AaGuardTest.kt`

**Interfaces:**
- Produces: `object AaGuard { fun isProjection(pkg: String?): Boolean; fun pollMs(safeMode: Boolean, foreground: String?): Long; fun overlayAllowed(safeMode: Boolean, foreground: String?): Boolean; fun shouldReopenAfterCrash(foreground: String?, policy: RestartPolicy, nowMs: Long): Boolean }`. `isProjection` = `pkg in OverlayPolicy.TARGETS`.

- [ ] **Step 1: Testes** em `AaGuardTest`: `isProjection(null)==false`; `isProjection("com.google.android.projection.sink")==true`; `pollMs(true, aaPkg)==5_000`, `pollMs(true, null)==1_000`, `pollMs(false, aaPkg)==1_000`; `overlayAllowed(true, aaPkg)==false`, `overlayAllowed(true,"outro.app")==true`, `overlayAllowed(false, aaPkg)==true`; `shouldReopenAfterCrash(aaPkg, policy, now)==false` **e** depois de 3 chamadas assim `policy.allow(now)` ainda é `true` (não gastou o limite), usando `RestartLog` em memória; `shouldReopenAfterCrash("outro.app", …)` = resultado de `policy.allow`.
- [ ] **Step 2:** Rodar `--tests "…overlay.AaGuardTest"`; esperado: FAIL (classe não existe).
- [ ] **Step 3:** Implementar `AaGuard` (checa `isProjection` antes de chamar `policy.allow`). No `CrashRestarter`, trocar `policy.allow(...)` por `AaGuard.shouldReopenAfterCrash((app as? JancarApp)?.autoOverlay?.foregroundPackage, policy, now)`; no ramo negado por AA, `Log.w` e `log.add("aa", "crash com o AA na frente: Home não reaberta")`.
- [ ] **Step 4:** Rodar o teste; esperado: PASS.
- [ ] **Step 5:** Commit `feat(aa): AaGuard e crash não reabre a Home por cima do Android Auto`.

### Task 2: Registro de eventos do AA
**Files:**
- Create: `…/overlay/AaEvents.kt`
- Modify: `…/overlay/AutoOverlay.kt` (`updateForeground`, loop de `showView/hideView`), `…/power/ScreenStateTracker.kt` (SCREEN_ON/OFF e `showWelcome`), `…/MainActivity.kt` (`onStart`)
- Test: `…/overlay/AaEventsTest.kt`

**Interfaces:**
- Produces: `object AaEvents { fun foregroundChange(prev: String?, now: String?): String?; fun overlay(shown: Boolean): String; fun screen(on: Boolean): String; fun homeOpened(source: String): String }`. Todos devolvem o texto da linha (tag `aa` é posta por quem chama via `app.log.add("aa", text)`); `foregroundChange` devolve `null` se `prev == now`.

- [ ] **Step 1: Testes:** `foregroundChange("a","a")==null`; `foregroundChange("a","b")=="na frente: b (era a)"`; `foregroundChange(null,"b")=="na frente: b (era ?)"`; `overlay(true)=="faixa mostrada"`, `overlay(false)=="faixa escondida"`; `screen(true)=="tela ligou"`; `homeOpened("boas-vindas")=="Home aberta: boas-vindas"`.
- [ ] **Step 2:** Rodar; esperado: FAIL.
- [ ] **Step 3:** Implementar `AaEvents`. Ligar: em `updateForeground` (onde hoje há `Log.i(TAG, "app na frente…")`) adicionar `app.log.add("aa", …)`; logar só na **transição** de mostrar/esconder a faixa; nos receivers de tela e em `MainActivity.onStart` (`source` = "launcher"/"boas-vindas"/"crash" conforme extras).
- [ ] **Step 4:** Rodar; esperado: PASS.
- [ ] **Step 5:** Commit `feat(aa): registro de eventos do Android Auto no log`.

### Task 3: Modo seguro do Android Auto
**Files:**
- Modify: `…/settings/SettingsStore.kt`, `…/overlay/AutoOverlay.kt` (loop usa `AaGuard.pollMs` e `overlayAllowed`), `…/ui/settings/SettingsScreen.kt` ou nova `…/ui/settings/AaSafeModeSection.kt` (seguir `MusicResumeSection.kt`)
- Test: cobertura já na Task 1 (regra pura); aqui, verificação manual.

**Interfaces:**
- Consumes: `AaGuard.pollMs/overlayAllowed` (Task 1).
- Produces: `SettingsStore.aaSafeMode: Flow<Boolean>` (padrão `true`), `suspend fun setAaSafeMode(Boolean)`.

- [ ] **Step 1:** Adicionar a chave e o Flow no `SettingsStore` no padrão das outras (`booleanPreferencesKey("aa_safe_mode")`, `?: true`).
- [ ] **Step 2:** No `AutoOverlay.start()` coletar `aaSafeMode` num `@Volatile var safeMode`; trocar o `1_000` da consulta por `AaGuard.pollMs(safeMode, foreground)` e `show` por `show && AaGuard.overlayAllowed(safeMode, foreground)`.
- [ ] **Step 3:** Seção nos Ajustes: chave "Modo seguro do Android Auto" com texto "Sem faixa por cima do Android Auto e consulta mais lenta, para ele não reiniciar. Desligue só para testar."
- [ ] **Step 4:** `./gradlew testDebugUnitTest` completo (PASS) e `./gradlew assembleDebug` (BUILD SUCCESSFUL).
- [ ] **Step 5:** Commit `feat(aa): modo seguro do Android Auto (ligado por padrão)`.

---

# Fase 2 · Logs completos

### Task 4: Níveis no `RingLog`
**Files:**
- Modify: `…/system/RingLog.kt`
- Test: `…/system/RingLogTest.kt` (criar se não existir)

**Interfaces:**
- Produces: `enum class LogLevel { I, W, E }`; `RingLog(capacity: Int = 200, sink: ((String) -> Unit)? = null)`; `fun add(tag: String, msg: String, wallMs: Long = …, level: LogLevel = LogLevel.I)`; linha vira `"HH:mm:ss L tag: msg"` (L = I/W/E). Chamadas antigas continuam compilando.

- [ ] **Step 1: Testes:** `add("obd","x", wallMs=0L)` gera linha terminando `"I obd: x"`; com `level=E` termina `"E obd: x"`; o `sink` recebe exatamente a mesma linha; um `sink` que lança `RuntimeException` não propaga (a linha ainda entra em `lines()`).
- [ ] **Step 2:** Rodar `--tests "…system.RingLogTest"`; esperado: FAIL.
- [ ] **Step 3:** Implementar (sink dentro de `runCatching`).
- [ ] **Step 4:** Rodar; PASS. **Step 5:** Commit `feat(log): níveis e sink no RingLog`.

### Task 5: Log em arquivo com rotação
**Files:**
- Create: `…/system/FileLog.kt`
- Modify: `…/JancarApp.kt` (`val log = RingLog(sink = fileLog::append)`; `val fileLog by lazy { FileLog(File(filesDir, "log")) }`)
- Test: `…/system/FileLogTest.kt`

**Interfaces:**
- Produces: `class FileLog(dir: File, maxFileBytes: Long = 256 * 1024, files: Int = 3) { fun append(line: String); fun readAll(): List<String> }` — `readAll` do mais antigo ao mais novo; arquivos `log-0.txt` (atual), `log-1.txt`, …

- [ ] **Step 1: Testes** (com `TemporaryFolder`): gravar 3 linhas e `readAll()` devolve na ordem; com `maxFileBytes=100` e muitas linhas, nunca existem mais de 3 arquivos e o total ≤ 3×100 + 1 linha, e as linhas mais novas sobrevivem; um `FileLog` novo na mesma pasta lê o que o anterior gravou (sobrevive a reinício); **pasta apontando para um arquivo comum (sem escrita)**: `append` não lança e `readAll()` devolve vazio; arquivo com bytes inválidos não lança.
- [ ] **Step 2:** Rodar; FAIL. **Step 3:** Implementar com `@Synchronized` e tudo dentro de `runCatching`; rotação ao passar `maxFileBytes`.
- [ ] **Step 4:** Rodar; PASS. **Step 5:** Commit `feat(log): log em arquivo com rotação`.

### Task 6: Exportar para o suporte
**Files:**
- Create: `…/system/SupportReport.kt`
- Modify: `…/ui/settings/CrashReportScreen.kt` (botão "Exportar para suporte")
- Test: `…/system/SupportReportTest.kt`

**Interfaces:**
- Consumes: `FileLog.readAll()`, `CrashStore.list()/read()`, `ScanHistory.list()`.
- Produces: `object SupportReport { fun build(version: String, profileName: String?, adapter: String?, log: List<String>, crashes: List<String>, scans: List<ScanResult>, nowMs: Long): String }`.

- [ ] **Step 1: Testes:** a saída contém `"versão 1.18.0"`, o nome do perfil, o adaptador (ou `"adaptador: nenhum"` se `null`), as linhas do log na ordem, o primeiro crash, e uma linha por scan com os códigos; com todas as listas vazias não lança e traz cabeçalhos.
- [ ] **Step 2:** FAIL. **Step 3:** Implementar `build`. No botão: gravar em `getExternalFilesDir("suporte")/jancar-suporte-<yyyyMMdd-HHmm>.txt` (sem permissão extra) e mostrar o caminho completo na tela.
- [ ] **Step 4:** PASS + `assembleDebug`. **Step 5:** Commit `feat(log): exportar relatório para o suporte`.
- [ ] **Step 6 (fechamento das fases 1–2):** `versionName = "1.18.0"`, `versionCode` +1 em `app/build.gradle.kts`; atualizar `app/CLAUDE.md` (seção AA e logs) e `docs/superpowers/DONE.md`; commit `chore: versão 1.18.0`. **Validação no carro (dono):** Waze 10 min com modo seguro ligado e desligado; exportar o relatório.

---

# Fase 3 · OBD2: apagar códigos e biblioteca

### Task 7: Resposta do modo 04
**Files:**
- Modify: `…/obd/Dtc.kt` (e atualizar o KDoc "nunca o modo 04")
- Test: `…/obd/DtcClearParseTest.kt`

**Interfaces:**
- Produces: `Dtc.parseClear(raw: String): Boolean?` — `true` = positivo (`44`), `false` = recusado (`7F04..`), `null` = sem resposta útil (vazio, `?`, `UNABLE`, `NO DATA`, `STOPPED`, `ERROR`, `CANERROR`, `BUSBUSY`).

- [ ] **Step 1: Testes:** `"44"`→true; `"44\r\r"`→true; `"7F0422"`→false; `"NO DATA"`, `"?"`, `""`, `"UNABLE TO CONNECT"`, `"SEARCHING...\rSTOPPED"`→null.
- [ ] **Step 2:** FAIL. **Step 3:** Implementar (reaproveitar a limpeza de linhas e `ERRORS` de `parse`). **Step 4:** PASS. **Step 5:** Commit `feat(obd): interpreta a resposta do modo 04`.

### Task 8: Fluxo de apagar (`ClearDtc`) e bloqueios (`ClearGate`)
**Files:**
- Create: `…/obd/ClearDtc.kt`
- Test: `…/obd/ClearDtcTest.kt` (com `ElmLink` falso que responde por comando)

**Interfaces:**
- Consumes: `Dtc.parseClear`, `Scanner.run(link, wallMs): ScanResult`, `ElmLink`.
- Produces:
  - `sealed interface ClearOutcome { data class Cleared(val after: ScanResult) ; data class StillThere(val codes: List<String>, val after: ScanResult) ; object NotAccepted ; object NoAnswer }`
  - `object ClearDtc { fun run(link: ElmLink, before: ScanResult, nowMs: Long, settleMs: Long = 1_500, sleep: (Long) -> Unit = Thread::sleep): ClearOutcome }`
  - `sealed interface ClearGate { object Ok; data class Warn(val text: String); data class Blocked(val text: String) }` e `ClearGate.check(connected: Boolean, milAnswered: Boolean, speedKmh: Float?, rpm: Float?): ClearGate`.

- [ ] **Step 1: Testes:** (a) 04→`44`, releitura sem códigos → `Cleared`; (b) 04→`44`, releitura com `P0301` confirmado → `StillThere(["P0301"])`; (c) 04→`7F0422` → `NotAccepted`; (d) 04→`NO DATA`, `""`, `"?"` e `link` que lança exceção → `NoAnswer`, **nunca** `Cleared`; (e) releitura só com permanente (0A) `P0420` e 03/07 vazios → `Cleared` (permanentes ignorados na comparação); (f) `ClearGate`: `connected=false`→Blocked; `milAnswered=false`→Blocked (ignição desligada); `speedKmh>0`→Blocked; `rpm>400` com velocidade 0→Warn; resto→Ok.
- [ ] **Step 2:** FAIL. **Step 3:** Implementar: `link.send("04", 6_000)` → `parseClear` → espera `settleMs` → `Scanner.run` → compara só `confirmed + pending`; erro de `Scanner.run` (campo `error`) → `NoAnswer`.
- [ ] **Step 4:** PASS. **Step 5:** Commit `feat(obd): fluxo de apagar códigos com releitura e bloqueios`.

### Task 9: Relatório salvo antes de apagar (e quadro congelado)
**Files:**
- Create: `…/obd/ClearStore.kt`, `…/obd/FreezeFrame.kt`
- Modify: `…/JancarApp.kt` (`val clearStore by lazy { ClearStore(File(filesDir, "obd")) }`)
- Test: `…/obd/ClearStoreTest.kt`, `…/obd/FreezeFrameTest.kt`

**Interfaces:**
- Produces:
  - `data class FreezeFrame(val dtc: String?, val values: Map<String, String>)`; `object FreezeFrame.read(link: ElmLink): FreezeFrame?` — modo 02, frame 00: PIDs 02 (código), 04, 05, 0C, 0D; `null` se o carro não responde ao 02.
  - `data class ClearRecord(val wallMs: Long, val profileName: String?, val before: ScanResult, val freeze: FreezeFrame?, val outcome: String)`; `class ClearStore(dir: File, keep: Int = 20) { fun add(r: ClearRecord); fun list(): List<ClearRecord> }` em `clears.json` (mais novo primeiro; arquivo estragado → lista vazia), mesmo estilo de `ScanHistory`.

- [ ] **Step 1: Testes:** `ClearStore` ida e volta (`add` → `list` igual), respeita `keep`, arquivo estragado → vazio; `FreezeFrame.read` com link falso: `0202`→`4202000301` devolve `dtc="P0301"`; link que só devolve `NO DATA` → `null`.
- [ ] **Step 2:** FAIL. **Step 3:** Implementar (a resposta do modo 02 tem tag `42` + PID + número do quadro; adaptar o parse sem mexer em `ElmProtocol.parse`, que é do modo 01).
- [ ] **Step 4:** PASS. **Step 5:** Commit `feat(obd): relatório antes de apagar e quadro congelado`.

### Task 10: Botão Apagar na aba Falhas
**Files:**
- Create: `…/ui/obd/ClearConfirm.kt` (diálogo Compose com `focusRing`, controlável por D-pad), `…/obd/ClearText.kt`
- Modify: `…/obd/ObdClient.kt` (nova `suspend fun clearCodes(profileName: String?): ClearOutcome?`), `…/ui/obd/FaultsTab.kt`, `…/ui/obd/ObdScreen.kt`
- Test: `…/obd/ClearTextTest.kt`

**Interfaces:**
- Consumes: `ClearGate.check`, `ClearDtc.run`, `FreezeFrame.read`, `ClearStore.add`, `ObdClient.exclusive`.
- Produces: `object ClearText { fun confirmBody(confirmed: Int, pending: Int, permanent: Int): String; fun outcomeLine(o: ClearOutcome): String }`.

- [ ] **Step 1: Testes:** `confirmBody(2,1,1)` contém `"luz de injeção"`, `"monitores de emissões"` e, por haver permanente, `"permanentes"`; sem permanentes não cita "permanentes"; `outcomeLine(Cleared)` = `"Códigos apagados. Releitura sem códigos."`; `StillThere(["P0301"])` contém `"P0301"` e `"voltou"`; `NotAccepted` contém `"recusou"`; `NoAnswer` contém `"não respondeu"` e **não** contém `"apagados"`.
- [ ] **Step 2:** FAIL. **Step 3:** Implementar `ClearText` e `ObdClient.clearCodes`: dentro de `exclusive`, lê o quadro congelado, grava `ClearRecord` (antes do 04), roda `ClearDtc.run`, grava o desfecho em `log` (tag `obd`, com a resposta crua) e devolve. Na `FaultsTab`: botão "Apagar códigos" (só com resultado de leitura em tela), diálogo de confirmação e linha de resultado; mostrar `ClearGate.Blocked/Warn`.
- [ ] **Step 4:** PASS + `assembleDebug`. **Step 5:** Commit `feat(obd): apagar códigos com confirmação e conferência`.

### Task 11: Campos novos da biblioteca (sistema e urgência)
**Files:**
- Modify: `…/obd/DtcCatalog.kt` (`DtcInfo`), `…/ui/obd/FaultsTab.kt` (mostrar)
- Test: `…/obd/DtcCatalogTest.kt` (estender o existente, se houver)

**Interfaces:**
- Produces: `enum class Urgency { PodeRodar, EviteRodar }`; `DtcInfo` ganha `val system: String? = null`, `val urgency: Urgency? = null`; JSON: `"sy"` (texto) e `"u"` (`"ok"`/`"evite"`), ambos opcionais.

- [ ] **Step 1: Teste:** JSON `{"P0301":{"t":"x","s":"alta","c":["a"],"v":["b"],"sy":"Motor","u":"evite"}}` → `describe("P0301")` com `system=="Motor"`, `urgency==EviteRodar`; sem `sy`/`u` → ambos `null`.
- [ ] **Step 2:** FAIL. **Step 3:** Implementar e mostrar na linha de detalhe. **Step 4:** PASS. **Step 5:** Commit `feat(obd): sistema e urgência na biblioteca de códigos`.

### Task 12: Conteúdo da biblioteca
**Files:**
- Modify: `app/src/main/assets/obd/dtc_pt.json`
- Test: `…/obd/DtcAssetTest.kt` (lê `src/main/assets/obd/dtc_pt.json`, o diretório de trabalho do Gradle é `app/`)

**Interfaces:** formato `t/s/c/v` (+ `sy`, `u`) da Task 11.

- [ ] **Step 1: Teste de qualidade:** toda chave casa `^[PBCU][0-3][0-9A-F]{3}$`; `t` não vazio; `s` ∈ {baixa, media, alta}; `c` e `v` com ≥ 1 item; sem chaves repetidas; contagens mínimas: P0 ≥ 300, P2 ≥ 100, P1 ≥ 80, B+C+U ≥ 60.
- [ ] **Step 2:** Rodar; FAIL (contagens).
- [ ] **Step 3:** Preencher em lotes, um commit por lote, rodando o teste a cada um: (1) P0 genéricos completos; (2) P2; (3) P1 mais comuns de VW, GM, Fiat e Hyundai; (4) B/C/U padronizados pela SAE. Redigir com palavras próprias a partir dos significados públicos da SAE J2012; não copiar texto de produto comercial.
- [ ] **Step 4:** PASS. **Step 5:** Commit por lote `feat(obd): biblioteca de códigos <lote>`.
- [ ] **Step 6 (fechamento):** versão `1.19.0`, `app/CLAUDE.md`, `DONE.md`. **Validação no carro (dono):** apagar um código e ver o relatório salvo.

---

# Fase 4 · Viagens e sensores

Fora desta fase (decisão do plano): gráfico de velocidade/consumo por viagem, porque `TripRecord` guarda só totais, sem amostras; exigiria gravar séries, o que pesa no armazenamento da central. Os mini-gráficos ficam nos sensores ao vivo (Task 15).

Base já existente (1.17.3): `TripRecord` (km, litros, `movingS`, `stoppedS`, `maxKmh`, média de rpm), `TripSummary`, `TripText`, aba Viagens. Só entra o que falta.

### Task 13: Estatísticas e comparação entre viagens
**Files:**
- Create: `…/obd/TripStats.kt`
- Modify: `…/ui/obd/TripsTab.kt`
- Test: `…/obd/TripStatsTest.kt`

**Interfaces:**
- Produces: `object TripStats { fun avgSpeedKmh(r: TripRecord): Double?; fun bestWorst(records: List<TripRecord>): Pair<TripRecord, TripRecord>?; fun compare(prev: TripRecord, cur: TripRecord): TripDelta }`; `data class TripDelta(val kmPerLiterPct: Double?, val avgSpeedPct: Double?)`.

- [ ] **Step 1: Testes:** velocidade média = `km / (movingS/3600)`; `movingS == 0` → `null`; `bestWorst` ignora viagens sem km/L válido (`< Trip.MIN_KM`) e devolve `null` com menos de 2 válidas; `compare` de 10 → 12 km/L = `+20.0`; anterior sem km/L → `null`.
- [ ] **Step 2:** FAIL. **Step 3:** Implementar e mostrar "melhor/pior" e "vs. anterior" no detalhe da viagem. **Step 4:** PASS. **Step 5:** Commit `feat(viagens): média, melhor/pior e comparação`.

### Task 14: Exportar viagens em CSV
**Files:**
- Create: `…/obd/TripCsv.kt`
- Modify: `…/ui/obd/TripsTab.kt` (botão "Exportar CSV")
- Test: `…/obd/TripCsvTest.kt`

**Interfaces:**
- Produces: `object TripCsv { fun build(records: List<TripRecord>, ethanolPricePerLiter: Double?): String }` — separador `;`, decimais com vírgula (pt-BR), cabeçalho `inicio;fim;km;litros;km_por_litro;vel_max;vel_media;parado_s;custo`.

- [ ] **Step 1: Testes:** lista vazia → só o cabeçalho; uma viagem de 10 km e 1 L → linha com `10,0` e `10,0` no km/L; sem preço → `custo` vazio; nada de aspas ou quebra de linha dentro dos campos.
- [ ] **Step 2:** FAIL. **Step 3:** Implementar; botão grava em `getExternalFilesDir("viagens")/viagens-<data>.csv` e mostra o caminho. **Step 4:** PASS. **Step 5:** Commit `feat(viagens): exportar CSV`.

### Task 15: Sensores: mín/máx, mini-gráfico, mais PIDs e alerta
**Files:**
- Create: `…/obd/SampleRing.kt`, `…/obd/SensorAlertRule.kt`, `…/ui/components/Sparkline.kt`
- Modify: `…/obd/PidCatalog.kt` (PIDs que faltarem entre 0B, 0F, 10, 11, 2F, 42, 46, 5C), `…/settings/SettingsStore.kt` (limites por PID), `…/ui/obdclient/ObdSensorsScreen.kt`
- Test: `…/obd/SampleRingTest.kt`, `…/obd/SensorAlertRuleTest.kt`, `…/obd/PidCatalogTest.kt`

**Interfaces:**
- Produces: `class SampleRing(capacity: Int = 120) { fun add(v: Float); val min: Float?; val max: Float?; fun values(): List<Float> }`; `object SensorAlertRule { fun check(value: Float?, min: Float?, max: Float?): Boolean }` (`true` = fora do limite; `value == null` → `false`).

- [ ] **Step 1: Testes:** `SampleRing` vazio → `min/max == null`; passando da capacidade descarta o mais antigo mas **mín/máx continuam os da sessão** (guardar separado do buffer); `check(5f, min=6f, max=null)==true`; `check(null, 6f, 9f)==false`; cada PID novo do catálogo decodifica um exemplo da norma (ex.: `0x5C` byte `0x50` → 40 °C; `0x2F` byte `0xFF` → 100 %).
- [ ] **Step 2:** FAIL. **Step 3:** Implementar; na tela, cada sensor mostra mín/máx e a `Sparkline` (Canvas simples, sem biblioteca); limite editável por sensor (long-press abre campo numérico). **Step 4:** PASS + `assembleDebug`. **Step 5:** Commit `feat(obd): sensores com mín/máx, gráfico, mais PIDs e alerta`.
- [ ] **Step 6 (fechamento):** versão `1.20.0`, docs. Verificar na central que a tela de Sensores não perde fluidez com 8 sensores.

---

# Fase 5 · Perfil do carro

### Task 16: Modelo e armazenamento do perfil
**Files:**
- Create: `…/profile/CarProfile.kt`, `…/profile/ProfileStore.kt`
- Modify: `…/JancarApp.kt` (`val profiles by lazy { ProfileStore(File(filesDir, "profile")) }`), `…/settings/SettingsStore.kt` (`activeProfileId: Flow<String?>`, `setActiveProfileId`)
- Test: `…/profile/ProfileStoreTest.kt`

**Interfaces:**
- Produces:
  - `enum class DataSource { Obd, CanRaisePq }`
  - `data class Palette(val primary: Int, val background: Int, val accent: Int)` (ARGB)
  - `data class CarProfile(val id: String, val name: String, val brand: String?, val model: String?, val year: Int?, val photo: String?, val palette: Palette?, val tankLiters: Float?, val displacementL: Float?, val flex: Boolean, val source: DataSource, val hasPaintMask: Boolean, val version: Int = 1)` — `photo` = `"file:<nome>"` (em `filesDir/profile/`) ou `"asset:<nome>"`.
  - `class ProfileStore(dir: File) { fun save(p: CarProfile); fun load(id: String): CarProfile?; fun list(): List<CarProfile> }` (`profile-<id>.json`).

- [ ] **Step 1: Testes:** ida e volta de um perfil completo e de um só com `id/name/source`; JSON estragado, vazio ou de `version` maior que a conhecida → `load` devolve `null` e `list` o ignora **sem lançar**; `id` com `../` não escapa da pasta (`save` recusa/sanitiza).
- [ ] **Step 2:** FAIL. **Step 3:** Implementar com `org.json` (como `ScanHistory`). **Step 4:** PASS. **Step 5:** Commit `feat(perfil): CarProfile e ProfileStore`.

### Task 17: Perfil Fox e migração
**Files:**
- Create: `…/profile/ProfileMigration.kt`
- Modify: `…/JancarApp.kt` ou `…/MainActivity.kt` (rodar uma vez no início), `…/settings/SettingsStore.kt` (`profileMigrated: Flow<Boolean>`)
- Test: `…/profile/ProfileMigrationTest.kt`

**Interfaces:**
- Consumes: `ProfileStore`, `CarProfile`.
- Produces: `object ProfileMigration { fun foxProfile(): CarProfile; suspend fun runOnce(store: ProfileStore, settings: SettingsStore) }` — `foxProfile()`: `id="fox"`, `name="VW Fox"`, `photo="asset:home_wallpaper"`, `source=CanRaisePq`, `hasPaintMask=true`, `palette=null` (mantém os temas atuais), `flex=true`.

- [ ] **Step 1: Testes:** `runOnce` com armazenamento vazio grava o perfil `fox` e define `activeProfileId="fox"`; chamar duas vezes não duplica nem sobrescreve edições; `foxProfile().palette == null`.
- [ ] **Step 2:** FAIL. **Step 3:** Implementar. Para instalação **limpa** (sem nenhuma configuração anterior, p.ex. `homeLayout` nunca gravado) **não** migrar: o assistente (Task 21) cuida; detectar por `settings.homeLayout.first() == null && settings.dark.first()` padrão. Documentar o critério no KDoc.
- [ ] **Step 4:** PASS. **Step 5:** Commit `feat(perfil): perfil Fox e migração única`.

### Task 18: Extração de paleta
**Files:**
- Create: `…/profile/PaletteExtractor.kt`, `…/profile/ColorContrast.kt`
- Test: `…/profile/PaletteExtractorTest.kt`

**Interfaces:**
- Produces: `object ColorContrast { fun ratio(a: Int, b: Int): Double }` (WCAG); `object PaletteExtractor { fun extract(pixels: IntArray, width: Int, height: Int): Palette }` (puro, sem `Bitmap`; amostra no máximo ~4.096 pixels em grade).

- [ ] **Step 1: Testes:** imagem toda vermelha (`0xFFC8141D`) → `accent` com matiz vermelho (R > G e R > B) e `ratio(accent, background) >= 3.0`; cinza uniforme → `accent` cai no azul-aço padrão do app (`0xFF5E9FE0`); toda preta ou toda branca → não lança e respeita `ratio(primary, background) >= 4.5`; `pixels.size != width*height` ou vazio → paleta padrão, sem lançar.
- [ ] **Step 2:** FAIL. **Step 3:** Implementar: histograma com 4 bits por canal; `accent` = faixa mais frequente entre as de saturação ≥ 0,35 e luminância entre 0,25 e 0,8; `background` = escurecida do predominante; `primary` = branco/preto conforme contraste ≥ 4,5 com o fundo.
- [ ] **Step 4:** PASS. **Step 5:** Commit `feat(perfil): paleta automática a partir da foto`.

### Task 19: Importar a foto do cliente
**Files:**
- Create: `…/profile/PhotoImporter.kt`, `…/ui/setup/PhotoPickerSheet.kt`
- Test: `…/profile/PhotoImporterTest.kt`

**Interfaces:**
- Produces: `object PhotoImporter { fun targetSize(w: Int, h: Int, maxW: Int = 1024, maxH: Int = 600): Pair<Int, Int>; fun import(context: Context, uri: Uri, id: String): File?; fun listLocal(context: Context): List<File> }`. `listLocal` lista imagens em `getExternalFilesDir("fotos")` (o cliente copia a foto por pendrive/USB, pois a central pode não ter galeria). `import` grava JPEG q85 em `filesDir/profile/photo-<id>.jpg`.

- [ ] **Step 1: Testes (`targetSize`):** `12000×8000` → cabe em 1024×600 mantendo proporção (`900×600`); `800×400` → `800×400` (nunca amplia); `0×0` ou negativos → `1×1` sem lançar.
- [ ] **Step 2:** FAIL. **Step 3:** Implementar com `BitmapFactory` em dois passos (`inJustDecodeBounds` + `inSampleSize`) para não estourar a RAM; `import` devolve `null` em qualquer falha. A folha de escolha tenta `ActivityResultContracts.GetContent("image/*")` e, se não houver app para abrir, mostra a lista de `listLocal`.
- [ ] **Step 4:** PASS. **Step 5:** Commit `feat(perfil): importar foto do cliente`.

### Task 20: Perfil aplicado ao visual e aos dados
**Files:**
- Modify: `…/ui/home/HomeWallpaper.kt`, `…/ui/home/ThemePreset.kt` e a origem das cores do tema (acento/fundo vindos de `Palette` quando existir), `…/ui/car3d/CarScreen.kt` e `PaintPicker.kt` (fileira de cores só se `hasPaintMask`), `…/obd/FuelModel.kt` (tanque/cilindrada do perfil quando houver), `…/JancarApp.kt` (iniciar `canBus` só com `source == CanRaisePq`)
- Test: `…/profile/ActiveProfileTest.kt`

**Interfaces:**
- Consumes: `ProfileStore.load`, `SettingsStore.activeProfileId`.
- Produces: `object ActiveProfile { fun wallpaperSource(p: CarProfile?, fileExists: (String) -> Boolean): String }` — devolve `"asset:home_wallpaper"` se `p == null`, se `photo == null` ou se o arquivo de `file:` não existe; senão o `photo` do perfil.

- [ ] **Step 1: Testes:** perfil `null` → asset embutido; `photo="file:x.jpg"` com `fileExists=false` → asset embutido (foto sumiu = sem crash); `photo="file:x.jpg"` existente → `"file:x.jpg"`; `photo="asset:home_wallpaper"` → ele mesmo.
- [ ] **Step 2:** FAIL. **Step 3:** Implementar e ligar nos pontos acima; o véu e os 6 temas continuam por cima da foto. Primeiro mapear onde o tema pega o acento (ver `ThemeSection.kt` e `ThemePreset.kt`) e sobrepor só se `palette != null`.
- [ ] **Step 4:** PASS + `assembleDebug`; conferir no emulador que o perfil Fox fica idêntico à 1.20.0 (captura antes/depois).
- [ ] **Step 5:** Commit `feat(perfil): foto, paleta e dados do perfil ativo`.

### Task 21: Assistente de primeira abertura e perfis embutidos
**Files:**
- Create: `…/ui/setup/SetupFlow.kt`, `…/ui/setup/SetupScreen.kt`, `…/profile/BuiltInProfiles.kt`, `app/src/main/assets/profiles/.gitkeep`
- Modify: `…/ui/AppRoot.kt` (mostrar o assistente quando não há perfil ativo e o assistente não foi pulado), `…/settings/SettingsStore.kt` (`setupSkipped`), Ajustes (entrada "Refazer assistente")
- Test: `…/ui/setup/SetupFlowTest.kt`, `…/profile/BuiltInProfilesTest.kt`

**Interfaces:**
- Produces:
  - `enum class SetupStep { Nome, Foto, Paleta, Combustivel, Adaptador, Permissoes }`; `class SetupFlow { val step: SetupStep; fun next(): Boolean; fun back(): Boolean; fun skip(): Boolean; val canFinish: Boolean }` — `Nome` não pode ser pulado; os demais sim; `canFinish` só no último passo.
  - `object BuiltInProfiles { fun list(assets: (String) -> List<String>, read: (String) -> String?): List<CarProfile> }` — lê `assets/profiles/*.json` no mesmo formato do `CarProfile`; arquivo inválido é ignorado.

- [ ] **Step 1: Testes:** `SetupFlow` começa em `Nome`; `skip()` em `Nome` devolve `false`; `skip()` em `Foto` avança; `back()` em `Nome` devolve `false`; `canFinish` só em `Permissoes`. `BuiltInProfiles.list` com dois arquivos (um válido, um lixo) devolve só o válido.
- [ ] **Step 2:** FAIL. **Step 3:** Implementar a máquina de passos e a tela (um passo por tela, botões grandes com `focusRing` para D-pad): Nome/modelo → Foto (`PhotoPickerSheet`) → Paleta (`PaletteExtractor` + trocar o acento) → Combustível/tanque → Adaptador (`AdapterFinder`) → Permissões (uso de apps, sobreposição, acesso a notificações, o que o app já pede hoje). Ao concluir: salvar `CarProfile`, definir `activeProfileId`.
- [ ] **Step 4:** PASS + `assembleDebug`. **Step 5:** Commit `feat(perfil): assistente de primeira abertura e perfis embutidos`.
- [ ] **Step 6 (fechamento):** versão `2.0.0`, `app/CLAUDE.md`, `DONE.md`. **Validação:** instalar sobre a 1.20.0 mantém o Fox sem mudança visível; instalação limpa abre o assistente; uma foto qualquer gera um tema legível.
