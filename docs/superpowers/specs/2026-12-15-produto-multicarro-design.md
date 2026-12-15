# Produto multi-carro: perfil do carro, OBD2 completo, Android Auto estável, logs

Data: 2026-12-15 · Base: versão 1.17.3 · Status: aguardando aprovação do dono

## 1. Intenção
Hoje o app é feito sob medida para um VW Fox na central Jancar 8227L. O dono quer **vender para donos de centrais
Jancar/Raise, em carros diferentes**, deixando o visual com a cara do carro de cada cliente, o OBD2 e as Viagens
mais detalhados, o apagar códigos confiável, o Android Auto estável e logs que sirvam de suporte.

## 2. Objetivos, não-objetivos, anti-objetivos
**Objetivos**
- O cliente configura o carro dele na primeira abertura (foto, paleta, dados do veículo, adaptador OBD).
- OBD2 é a base comum a todos os carros; o CAN (Raise PQ) é extra por perfil.
- Apagar códigos de falha com segurança, evidência e conferência.
- Biblioteca de códigos bem maior, em português.
- Viagens e sensores com mais detalhe.
- Android Auto não cai sozinho; se cair, o log mostra por quê.
- Logs exportáveis para o suporte.

**Não-objetivos (esta spec)**: licença, pagamento, loja, anti-cópia; central que não seja Jancar/Raise; perfis prontos
de muitos modelos (só a estrutura, o Fox e o gancho para adicionar mais); repintura da lataria para carros sem máscara.

**Anti-objetivos**: apagar códigos sem o cliente entender o que perde; o app derrubar a projeção do celular; o
perfil do Fox (usuário atual) mudar de comportamento depois de atualizar; pesar na Mali-450/2 GB.

## 3. Restrições (do projeto)
Android 8.1/API 27, 1024×600, 2 GB, sem root, só OpenGL ES 2.0, Wi-Fi/ADB instáveis. Kotlin + Compose.
Textos em português. Todo comportamento novo precisa de regra pura testável, como no resto do código.

## 4. Abordagens consideradas (visual por carro)
- **A. Perfis prontos embutidos**: acabamento alto, mas custo por modelo e APK maior.
- **B. Foto do cliente + paleta extraída**: serve a qualquer carro, acabamento mais simples.
- **C. B primeiro, A depois, sobre um "perfil do carro" configurável** ← **escolhida pelo dono**.
  O Fox vira o perfil nº 1 (sua foto, máscara de cores e mapa CAN), sem mudar de comportamento.

## 5. Fases (ordem decidida com o dono; cada uma publicável sozinha)

### Fase 1 · Android Auto estável
**Sintoma relatado:** com o Waze no Android Auto (celular Motorola), ~2 min depois o Waze sai no celular e na
central. Não há log. Suspeitos no launcher: (1) `CrashRestarter` reabre a Home com `CLEAR_TASK` após crash e passa por
cima do Android Auto; (2) faixa `AutoOverlay` sobre o AA, com consulta de uso a cada 1 s; (3) `ScreenStateTracker`
chama a Home ao ligar a tela. Pode também ser do celular, do cabo ou do firmware.
- **Registro de eventos do AA** no `RingLog`, tag `aa`: app que foi à frente (com hora), crash e reinício, overlay
  mostrado/escondido, tela ligada/desligada, Home aberta e quem a abriu. Entra no relatório de erros.
- **Modo seguro do Android Auto** (Ajustes, ligado por padrão em instalações novas, para ficar seguro até provar o
  contrário): enquanto o AA/CarPlay está à frente, sem faixa e sem consulta de 1 s (consulta lenta, ~5 s).
- **Crash não puxa a Home por cima do AA**: `CrashRestarter` só reabre a Home se o AA não estiver à frente. Se estiver,
  adia e registra.
- **Critério de aceite:** teste no carro com o Motorola, Waze por 10 min, com o modo seguro ligado e desligado. O log
  diz quem foi à frente quando o Waze saiu. Se a causa não for do launcher, a spec registra a conclusão e o log
  basta. O dono repete o teste e entrega o log exportado.

### Fase 2 · Logs completos
- `RingLog` passa de 200 linhas só em memória para **log em arquivo com rotação** (ex.: 3 arquivos × 256 KB), com
  níveis (info/aviso/erro) e tags por área: `aa`, `obd`, `can`, `media`, `power`, `update`, `profile`.
- Nada de dados pessoais; a placa não é guardada.
- **Exportar para suporte**: um arquivo único (versão, perfil do carro, adaptador, últimos logs, últimos crashes,
  últimos scans) copiado para pendrive ou compartilhado. Tela em Ajustes › Relatório de erros (já existe `CrashReportScreen`).
- **Critério de aceite:** o log sobrevive a reiniciar o app; exportar gera um arquivo legível; o tamanho total é limitado.

### Fase 3 · OBD2: apagar códigos com confiança e biblioteca de erros
Hoje `Dtc.kt` é só leitura (modos 03, 07, 0A), e o código diz "nunca o modo 04". Esta fase muda essa regra com cuidado.
- **Fluxo de apagar** (`ClearDtc`, regra pura + tela na aba Falhas):
  1. Só habilita com adaptador conectado, ignição ligada e velocidade 0. Com motor em giro, avisa e deixa o cliente decidir.
  2. **Antes de apagar, salva um relatório** (códigos confirmados, pendentes e permanentes, luz de injeção, quadro congelado
     modo 02 quando houver, data e perfil do carro) no `ScanHistory`/arquivo. Fica consultável depois.
  3. Confirmação em português claro: o que será apagado, que a luz volta se o defeito persistir, que os monitores de
     emissões são zerados (pode atrapalhar inspeção por alguns ciclos de condução) e que **códigos permanentes (0A)
     não se apagam**: só somem quando o carro conclui o teste.
  4. Envia o modo 04, **espera e relê** 03/07/0A e a luz (0101); mostra "apagado" ou "voltou/continua" por código,
     sem declarar sucesso sem a releitura.
  5. Tudo vai ao log (tag `obd`), inclusive a resposta crua do adaptador.
- **Biblioteca** (`assets/obd/dtc_pt.json`, mesmo formato `t/s/c/v`): de ~130 para P0 e P2 genéricos completos, mais os
  P1 mais comuns de VW, GM, Fiat e Hyundai, e B/C/U que a SAE padroniza. Campos novos opcionais: `sistema`
  (motor, câmbio, ABS…) e `urgencia` ("pode rodar" / "evite rodar"). Código fora da tabela cai no fallback atual.
  Montagem da tabela é trabalho do implementador a partir de fontes públicas (SAE J2012); sem copiar texto de
  produtos comerciais. Cada entrada tem teste de formato.
- **Critério de aceite:** teste unitário do fluxo com adaptador simulado (apaga, relê, "voltou"); no carro, apagar um
  código e ver o relatório salvo.

### Fase 4 · Viagens e OBD2 com mais detalhe
Base atual: `Trip`/`TripRecorder`/`TripStore`/`TripSummary` (média, custo, aba Viagens com resumo e avisos).
- **Viagem**: velocidade média e máxima, tempo parado e em movimento, consumo por trecho, melhor e pior km/L,
  custo (já existe), gráfico de velocidade e consumo, comparação entre viagens, exportação em CSV.
- **Sensores**: PIDs extras do catálogo (`PidCatalog`) escolhidos por perfil; mínimo/máximo da sessão; mini-gráfico;
  alerta configurável por sensor (temperatura, tensão — já existe, rpm).
- **Critério de aceite:** cada novo cálculo é regra pura com teste; telas não deixam o Compose lento na central.

### Fase 5 · Perfil do carro, foto, paleta e assistente de primeira abertura
- **`CarProfile`** (JSON em `files/`, com versão): nome, marca/modelo/ano, foto (arquivo), paleta (cores primária,
  fundo, acento), dados do veículo (tanque, cilindrada, combustível/flex, que alimentam `FuelModel`), fonte de dados
  (`obd` | `can_raise_pq`), perfil de CAN opcional. O perfil **Fox** é migrado das configurações atuais na primeira
  abertura após a atualização, sem perder tema nem escolhas (anti-objetivo).
- **Foto do cliente**: escolher imagem do armazenamento/pendrive; redimensionar para a resolução da central,
  salvar no perfil. **Paleta automática**: cores dominantes por amostragem (leve, sem biblioteca pesada), ajustadas
  para contraste legível em claro e escuro; o cliente pode trocar o acento na hora. O véu e os 6 temas continuam
  funcionando por cima da foto.
- **Repintura** (`CarPaint`) só aparece se o perfil tem máscara (hoje, só o Fox).
- **Assistente de primeira abertura**: 1) nome/modelo, 2) foto, 3) paleta, 4) combustível/tanque, 5) adaptador OBD
  (usa `AdapterFinder`), 6) permissões necessárias. Pode pular e refazer depois nos Ajustes.
- **Gancho para perfis prontos**: pasta de perfis embutidos em `assets/profiles/` lida igual a um perfil do cliente;
  adicionar um modelo é só adicionar arquivos.
- **Critério de aceite:** instalar sobre a 1.17.3 mantém o Fox; instalar limpo abre o assistente; uma foto qualquer gera
  um tema legível; testes da extração de paleta e da migração.

## 6. Dependências entre fases e riscos
- A fase 1 não depende de nenhuma; fazer primeiro (é bug em uso).
- A fase 2 é pré-requisito do diagnóstico das fases 1 e 3 (o log em arquivo guarda o que o `RingLog` perde).
  O registro de eventos do AA entra já na fase 1 no `RingLog` atual e passa ao log em arquivo na fase 2.
- A fase 3 mexe em escrita no carro: o risco é apagar o que o cliente precisava. Mitigação: relatório antes,
  confirmação, releitura e a regra de bloqueio com motor ligado.
- Fotos de terceiros: o app só usa a foto que o cliente escolhe; nenhuma foto de carro de terceiros é embutida.
- Sem acesso à central na maior parte do desenvolvimento: tudo o que dá é testado em unidade e no emulador; a
  validação no carro fica listada no fim de cada fase.

## 7. Deixado para o implementador
Nomes de classes e telas internas, formato exato do arquivo de log e do CSV, valores dos limites (rotação de log,
amostragem da paleta), a lista final de PIDs extras e de códigos P1 por marca, o desenho das telas novas dentro dos 6
temas existentes.

## 8. Escolhas minhas (marcadas para o dono conferir)
- Modo seguro do AA **ligado por padrão** em instalação nova.
- Apagar códigos permitido com motor em giro apenas com aviso; só bloqueia sem adaptador/ignição.
- Sem licença nem pagamento nesta spec.
- Versão alvo: 1.18.0 (Fase 1 + 2), 1.19.0 (Fase 3), 1.20.0 (Fase 4), 2.0.0 (Fase 5).
