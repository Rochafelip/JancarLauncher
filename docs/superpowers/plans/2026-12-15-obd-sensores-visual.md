# OBD › Sensores: visualização melhor — plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A aba Sensores mostra os 6 principais na primeira tela, agrupa o resto com filtro, fixa os alertas no topo, desenha gráficos com escala honesta e edita limites sem abrir buraco na grade.

**Architecture:** Regras puras (grupos, nomes curtos, escala do gráfico, resumo, colunas) em objetos testáveis; `ObdSensorsBody` só liga as regras e desenha. A leitura dos PIDs, os limites salvos e o simulado da prévia não mudam.

**Tech Stack:** Kotlin, Jetpack Compose, JUnit 4. minSdk 27.

**Spec:** `docs/superpowers/specs/2026-12-15-obd-sensores-visual-design.md`

## Global Constraints
- Android 8.1/API 27, 1024×600, Mali-450, 2 GB. Sem teclado: tudo por toque, selos e −/+; foco de D-pad nos novos elementos clicáveis (`focusRing`).
- Textos em português. Regra nova = objeto puro com teste. Comando: `./gradlew testDebugUnitTest --tests "<classe>"` **da raiz do repositório**.
- Pacote `com.rocha.jancarlauncher` (`…`); fontes em `app/src/main/java/com/rocha/jancarlauncher/`, testes em `app/src/test/java/com/rocha/jancarlauncher/`.
- Continua **somente leitura**, um PID por vez, só com a aba aberta (`ObdSensorsTab` não muda). Todos os sensores de hoje continuam alcançáveis.
- Versão 2.1.1, versionCode 39. Commits terminam com `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>`. Sem merge nem push sem pedir.
- Simulado para ver a tela: `ObdClientPreviewActivity --es tab Sensores --ez mock true [--es size Normal|Grande|Extra] [--ez light true]` (já existe no branch).

## Review Focus
1. Carro que informa poucos sensores (só 3 ou nenhum dos principais): a faixa de principais some ou encolhe, sem cartão vazio nem divisão por zero. Teste na Task 1.
2. Sensor sem leitura (`null`) ou com `NaN`/valor enorme: o gráfico e a escala não quebram. Testes na Task 2.
3. Filtro em grupo que ficou vazio depois de a lista de suportados mudar (reconexão): volta para `Todos`. Teste na Task 4.
4. Alerta que aparece e some enquanto se olha: a seção "Em alerta" e a contagem acompanham sem pular o foco. Teste na Task 4.
5. Largura útil estranha (Extra ≈ 780 dp, tela de 7" de 800 dp): colunas e cartões não passam da tela. Teste na Task 2.

---

### Task 1: Grupos e principais
**Files:**
- Create: `…/obd/SensorGroups.kt`
- Test: `…/obd/SensorGroupsTest.kt`

**Interfaces:**
- Consumes: `PidCatalog.all`, `PidInfo` (em `…/obd/PidCatalog.kt`).
- Produces: `enum class SensorGroup(val title: String) { Motor("Motor"), Acelerador("Acelerador"), Combustivel("Combustível"), Ar("Ar e admissão"), Escape("Escapamento"), Eletrica("Elétrica"), Contadores("Contadores") }`; `object SensorGroups { val KEY_PIDS: List<Int> /* 0x0C, 0x0D, 0x05, 0x42, 0x04, 0x49 */; fun groupOf(pid: Int): SensorGroup; class Plan(val keys: List<PidInfo>, val groups: Map<SensorGroup, List<PidInfo>>); fun plan(known: List<PidInfo>): Plan }`.
  Grupos: Motor = 0x0E, 0x5C, 0x43, 0x05, 0x04, 0x0C, 0x0D (os que não forem principais aparecem aqui); Acelerador = 0x11, 0x45, 0x47, 0x49, 0x4A, 0x4C; Combustível = 0x06, 0x07, 0x08, 0x09, 0x0A, 0x2F, 0x52, 0x5E; Ar = 0x0B, 0x0F, 0x10, 0x33, 0x46; Escapamento = 0x14–0x1B, 0x2C, 0x2D, 0x2E, 0x3C–0x3F, 0x44; Elétrica = 0x42; Contadores = 0x1F, 0x21, 0x30, 0x31, 0x4D, 0x4E. `Plan.keys` = os de `KEY_PIDS` que estão em `known` (nessa ordem, no máximo 6, com 0x11 no lugar do 0x49 se só ele existir); `groups` = o resto de `known`, agrupado, com cada grupo na ordem do PID e sem grupos vazios.

- [ ] **Step 1: Testes que falham** (`SensorGroupsTest`): `everyCatalogPid_hasAGroup` (nenhum `groupOf` lança para `PidCatalog.all`); `keyPids_areNotRepeatedInGroups` (nenhum pid de `plan.keys` em `plan.groups`); `plan_withAllSensors_hasSixKeys`; `plan_withOnlyThree_hasThreeKeysAndNoEmptyGroup` (known = 0C, 0D, 5C); `plan_empty_isEmpty` (sem divisão por zero); `throttle_fallsBackToBodyWhenNoPedal` (known sem 0x49 mas com 0x11 → 0x11 é principal); `groupsKeepPidOrder`.
- [ ] **Step 2:** `./gradlew testDebugUnitTest --tests "com.rocha.jancarlauncher.obd.SensorGroupsTest"`. Esperado: FALHA (não compila).
- [ ] **Step 3: Implementar** `SensorGroup` e `SensorGroups` conforme a interface.
- [ ] **Step 4:** Mesmo comando. Esperado: PASSA.
- [ ] **Step 5: Commit** `feat(obd): grupos e principais dos sensores`.

### Task 2: Nome curto, gráfico e colunas
**Files:**
- Create: `…/obd/SensorDisplay.kt`
- Test: `…/obd/SensorDisplayTest.kt`

**Interfaces:**
- Consumes: `PidCatalog.all`, `PidInfo`.
- Produces: `object SensorDisplay { fun shortName(info: PidInfo): String; fun hasGraph(pid: Int): Boolean; fun columns(widthDp: Float): Int; fun floor(unit: String): Float; fun range(values: List<Float>, unit: String): ClosedFloatingPointRange<Float>?; fun showMinMax(min: Float?, max: Float?, unit: String): Boolean }`.
  - `shortName`: tabela explícita para os nomes com mais de 28 caracteres ("Ajuste curto (banco 1)", "Ajuste longo (banco 2)", "Distância com injeção acesa", "Tempo com injeção acesa", "Partidas a quente (sem falhas)", "Distância sem falhas", "Tempo sem falhas", "Lambda comandada", "Catalisador B1S1"…); nome já curto devolve o próprio. Nunca passa de 28 caracteres.
  - `hasGraph`: falso para os contadores 0x1F, 0x21, 0x30, 0x31, 0x4D, 0x4E.
  - `columns`: 3 se `widthDp ≥ 900`, senão 2.
  - `floor(unit)`: `"%"`, `"°C"`, `"km/h"`, `"rpm"`, `"kPa"`, `"°"` = 1 (rpm = 50, kPa = 2); `"V"`, `"g/s"`, `"L/h"` = 0,2; qualquer outra = 1.
  - `range`: `null` se há menos de 2 valores finitos; senão do menor ao maior valor finito, alargado ao redor do centro até a largura ser pelo menos `floor(unit)`. `NaN` e infinitos são ignorados.
  - `showMinMax`: verdadeiro só se `max - min ≥ floor(unit)`.

- [ ] **Step 1: Testes que falham** (`SensorDisplayTest`): `shortNames_neverExceed28` (para todo `PidCatalog.all`); `shortName_keepsAlreadyShort` ("Giro do motor"); `counters_haveNoGraph` e `rpm_hasGraph`; `columns_threeAt900_twoBelow` (900 → 3, 899 → 2, 780 → 2, 0 → 2); `range_flatSeries_hasFloorWidth` (todos 0 km/h → largura 1); `range_noise_isNotAmplified` (0,45…0,46 V → largura ≥ 0,2); `range_ignoresNaN`; `range_lessThanTwoValues_isNull`; `showMinMax_falseWhenFlat`.
- [ ] **Step 2:** `./gradlew testDebugUnitTest --tests "com.rocha.jancarlauncher.obd.SensorDisplayTest"`. Esperado: FALHA (não compila).
- [ ] **Step 3: Implementar** `SensorDisplay`.
- [ ] **Step 4:** Mesmo comando. Esperado: PASSA.
- [ ] **Step 5: Commit** `feat(obd): nome curto, gráfico e colunas dos sensores`.

### Task 3: Mini-gráfico com escala própria
**Files:**
- Modify: `…/ui/components/Sparkline.kt`
- Test: `…/ui/components/SparklineTest.kt`

**Interfaces:**
- Consumes: `SensorDisplay.range`.
- Produces: `Sparkline(values: List<Float>, color: Color, modifier: Modifier = Modifier, range: ClosedFloatingPointRange<Float>? = null)` — com `range` fixa o eixo vertical nele; sem `range` mantém a escala de hoje. `internal fun sparkY(v: Float, range: ClosedFloatingPointRange<Float>, height: Float): Float` (0 = topo; valor fora do eixo é cortado nas bordas).

- [ ] **Step 1: Testes que falham** (`SparklineTest`): `sparkY_maxIsTop_minIsBottom`; `sparkY_clampsOutOfRange`; `sparkY_flatRangeMiddle` (faixa de largura 0 → meio da altura, sem divisão por zero).
- [ ] **Step 2:** `./gradlew testDebugUnitTest --tests "com.rocha.jancarlauncher.ui.components.SparklineTest"`. Esperado: FALHA.
- [ ] **Step 3: Implementar** `sparkY` e usar no `Sparkline` quando houver `range`.
- [ ] **Step 4:** Mesmo comando. Esperado: PASSA.
- [ ] **Step 5: Commit** `feat(obd): mini-gráfico com eixo fixo`.

### Task 4: Resumo, alertas e filtro
**Files:**
- Create: `…/obd/SensorSummary.kt`
- Test: `…/obd/SensorSummaryTest.kt`

**Interfaces:**
- Consumes: `Limit`, `SensorAlertRule.check(value: Float?, min: Float?, max: Float?): Boolean`, `SensorChecklist.rows(...)` (`.mark` = `Mark.Yes|No|Unknown`), `SensorGroup`.
- Produces: `object SensorSummary { fun alertPids(values: Map<Int, Float?>, limits: Map<Int, Limit>): Set<Int>; fun statusLine(connected: Boolean, total: Int, alerts: Int): String; fun checklistExpanded(marks: List<Mark>): Boolean }`; `sealed interface SensorFilter { data object All; data object Alerts; data class Group(val g: SensorGroup) }` com `fun SensorFilter.valid(groupsAvailable: Set<SensorGroup>, alerts: Int): SensorFilter` (grupo que sumiu ou `Alerts` sem alerta volta para `All`).
  - `statusLine`: `"Adaptador desconectado"` sem conexão; `"Conectado · 30 sensores"`; `"Conectado · 30 sensores · 1 em alerta"` (singular/plural: "1 em alerta", "3 em alerta").
  - `checklistExpanded`: verdadeiro se algum `Mark.No`.

- [ ] **Step 1: Testes que falham** (`SensorSummaryTest`): `alertPids_onlyOutsideLimits`; `alertPids_nullValueIsNotAlert`; `statusLine_disconnected`; `statusLine_withAndWithoutAlerts`; `checklist_expandsOnlyWhenSomethingMissing`; `filter_groupGone_backToAll`; `filter_alertsWithoutAlerts_backToAll`; `filter_validGroup_stays`.
- [ ] **Step 2:** `./gradlew testDebugUnitTest --tests "com.rocha.jancarlauncher.obd.SensorSummaryTest"`. Esperado: FALHA.
- [ ] **Step 3: Implementar** `SensorSummary` e `SensorFilter`.
- [ ] **Step 4:** Mesmo comando. Esperado: PASSA.
- [ ] **Step 5: Commit** `feat(obd): resumo, alertas e filtro dos sensores`.

### Task 5: Reorganizar `ObdSensorsBody`
**Files:**
- Modify: `…/ui/obdclient/ObdSensorsScreen.kt` (`ObdSensorsBody`, `SensorCell`), `…/ui/obdclient/ObdClientScreen.kt` (`SensorsCard` recolhível; hoje é só aquele card)

**Interfaces:**
- Consumes: `SensorGroups.plan`, `SensorDisplay.*`, `SensorSummary.*`, `Sparkline(range=)`.
- Produces: mesma assinatura pública `ObdSensorsBody(live, connected, known, other, values, rings, limits, onLimit)` e `ObdSensorsTab()` (a prévia de debug e a tela OBD não mudam).

- [ ] **Step 1: Estrutura da tela** (um `Column` que já rola dentro da tela OBD): (1) linha de estado `SensorSummary.statusLine` (parte do alerta em vermelho); (2) linha de selos do checklist recolhida, que ao tocar mostra o `SensorsCard` atual, aberta sozinha se `checklistExpanded`; (3) faixa dos principais: até 6 cartões (`BoxWithConstraints`: 3 por fileira com `SensorDisplay.columns`), número 44 sp, mini-gráfico 36 dp com `range`; (4) fileira de selos de filtro (`All`, `Alerts (n)`, os grupos de `plan.groups`; `filter.valid(...)` a cada recomposição); (5) conteúdo: com `All`, seção "Em alerta" (se houver) e depois cada grupo com título; com grupo ou `Alerts`, só ele; (6) "Também informados…" no fim, como hoje.
- [ ] **Step 2: Célula**: `shortName` numa linha, valor 30 sp e unidade à direita; mini-gráfico (22 dp, `range`) só se `hasGraph` e `ring` tem ≥ 2 leituras; "mín · máx" só se `showMinMax`; sem "PID xx" na célula. Borda e número vermelhos em alerta, como hoje. Todo clicável com `focusRing` e `role = Button`.
- [ ] **Step 3: Edição na fileira inteira**: o estado `editing` sobe para o corpo (um pid por vez, `rememberSaveable`); a fileira em que está a célula editada passa a ter só ela, em largura total, com "PID xx", os dois `LimitRow` e "limpar"; as demais fileiras não mudam. Tocar outra célula fecha a anterior.
- [ ] **Step 4:** `./gradlew testDebugUnitTest assembleDebug`. Esperado: BUILD SUCCESSFUL, 0 falhas.
- [ ] **Step 5:** Conferir no emulador com o simulado, tirando captura de cada um: `--es tab Sensores --ez mock true` em **Normal, Grande e Extra**, tema **claro** e escuro; sem rolar aparecem os 6 principais; selo "Alertas (1)" mostra só a água; "Contadores" não desenha gráfico; tocar uma célula não deixa buraco; `--ez mock false` (padrão) com `state=connected` continua sem quebrar (sensores vazios). Anotar no ledger.
- [ ] **Step 6: Commit** `feat(obd): aba Sensores com principais, grupos, filtro e alertas no topo`.

### Task 6: Versão e documentação
**Files:**
- Modify: `app/build.gradle.kts` (versionCode 39, versionName "2.1.1"), `app/CLAUDE.md`, `docs/superpowers/DONE.md`

- [ ] **Step 1:** Subir a versão. `app/CLAUDE.md`: em "Viagens e sensores com mais detalhe", trocar a descrição da aba Sensores pela nova (principais, grupos, filtro, alerta no topo, gráfico com eixo mínimo, contadores sem gráfico, edição em fileira inteira; spec e plano) e registrar o simulado `--ez mock true`.
- [ ] **Step 2:** `DONE.md`: roteiro de teste da 2.1.1 no carro (a 1ª tela mostra giro/velocidade/água/tensão/carga/acelerador ao vivo; abrir cada grupo; definir um alerta baixo para ele disparar e ver o contador e a seção; o carro que não informa algum dos principais; fluidez com 30 sensores).
- [ ] **Step 3:** `./gradlew testDebugUnitTest assembleDebug --rerun-tasks`. Esperado: BUILD SUCCESSFUL, 0 falhas.
- [ ] **Step 4: Commit** `chore: versão 2.1.1 (versionCode 39), aba Sensores reorganizada`.
