# Auditoria de acessibilidade, UX/UI e fluxo das telas

**Produto:** JancarLauncher 3.0.0 · **Data:** 2026-12-25 · **Papel:** auditor (revisão independente, sem alterar o código)
**Alvo:** central Jancar 8227L, tela de 7" (1024×600 @160 dpi, ~534 dp úteis), Android 8.1, usada **dirigindo**, com toque e, talvez, botões físicos.

---

## 1. Resumo executivo

O app tem uma base boa para uso no carro: letras grandes, alvos de toque de 48–60 dp, anel de foco, 3 tamanhos de interface, confirmação em duas etapas para ações destrutivas e regras de segurança (ex.: só apaga códigos do carro parado). Os problemas que sobram se concentram em quatro pontos:

1. **Contraste do texto secundário é insuficiente** (o cinza "faint" fica entre 2,4:1 e 2,7:1; o mínimo é 4,5:1) e é usado em 35 lugares.
2. **Letras pequenas em telas densas** (31 usos abaixo de 14 sp, quase todos em OBD, Viagens e no Monitor novo), numa tela lida a 50–70 cm e de relance.
3. **Nada limita as telas pesadas com o carro em movimento.** Monitor, OBD, Sensores e Ajustes abrem andando, e exigem leitura longa e muitos toques.
4. **Fluxo: a navegação "perde o lugar".** Voltar de uma tela filha cai na aba errada dos Ajustes (confirmado no emulador), e a Home tem 6 botões só com ícone.

**Resultado:** 28 achados (4 altos, 13 médios, 11 baixos). Um roteiro em 3 fases está na seção 9. A Fase 1 são ajustes pequenos (cores, tamanhos, 1 correção de fluxo) e resolve 3 dos 4 achados altos; o quarto, o modo "Dirigindo" (A8), é a Fase 3 e é o de maior valor.

### Como ler a gravidade
- **Alta:** atrapalha o uso normal ou a segurança, ou falha um critério objetivo (contraste, alvo mínimo) em algo central.
- **Média:** degrada a experiência ou o aprendizado, tem contorno.
- **Baixa:** polimento, consistência ou risco pequeno.

---

## 2. Escopo e método

| O que foi feito | Como |
| --- | --- |
| Leitura do código de telas, tema e navegação | `ui/**`, `AppRoot`, `Theme`, `Palette`, `Type` |
| Contraste da paleta | WCAG 2.1, cálculo de razão de luminância dos tokens do app |
| Contagens objetivas | busca no código: tamanhos de fonte, descrições de acessibilidade, foco, animações, avisos temporizados |
| Conferência visual e de fluxo | emulador `JancarCentral32` (1024×600), capturas de tela, toques por adb |

**Limites (importante):**
- **Nada foi testado na central real**, nem com motorista, nem com TalkBack. Os achados de leitura de tela e de D-pad vêm do código, não de uso.
- Não se sabe se a central tem D-pad ou botão giratório (registrado no `CLAUDE.md`).
- Não foi feito teste com usuários. Os números de distração (seção 5) são referências de norma, não medições.

Normas usadas como régua: **WCAG 2.1 AA** (contraste, alvos, tempo, flashes), **ISO 15008** (legibilidade de imagem em veículo) e a regra de **2 s por olhada / 12 s no total** das diretrizes de distração do motorista (NHTSA).

---

## 3. Mapa atual do fluxo

```
Boas-vindas ──toque──▶ HOME ─┬─ Auto / Música / Rádio / Chamadas  (abrem apps externos)
                              ├─ Wi-Fi · Bluetooth · GPS            (abrem Configurações do Android)
                              ├─ Ajustes (chip) ─▶ AJUSTES [Aparência | Carro | Sistema | Monitor]
                              │                      ├─ Tema da Home ─▶ volta à Home com a galeria aberta
                              │                      ├─ Papel de parede ─▶ tela própria
                              │                      ├─ OBD ─▶ tela OBD [Conexão|Sensores|Viagens|Falhas]
                              │                      ├─ Seu carro ─▶ Assistente (7 passos)
                              │                      ├─ Ajustes do Android / Atualizar / Relatório de erros
                              │                      └─ Monitor da central (gráficos)
                              ├─ Topo: [OBD🔧] [☀ tema] [⚙ brilho] [⠿ apps] [⏱ Painel] [⏻ apagar]
                              ├─ Apps (⠿) ─▶ GAVETA ─▶ apps  +  "Launcher original"
                              └─ Painel (⏱) ─▶ DASH ─▶ Carro (foto, portas, luzes)
```

**Pontos de observação do mapa:**
- O **OBD** tem duas entradas (🔧 na Home e Ajustes › Carro) e **a Home tem dois "ajustes"** de natureza diferente (o chip "Ajustes" e o botão de brilho, que parece um controle deslizante).
- Os **Ajustes** viraram o ponto de passagem de quase tudo, incluindo coisas de uso frequente (tema, papel de parede) e de uso raro (atualizar, relatório de erros).
- A **galeria de temas** está na Home (não nos Ajustes), mas se abre pelos Ajustes. A origem do caminho muda a tela de destino.

---

## 4. Acessibilidade visual

### 4.1 Contraste de cor (medido)

| Par (texto / fundo) | Razão | Mínimo | Resultado |
| --- | --- | --- | --- |
| Texto principal, escuro (`fg` / `bg`) | 17,2:1 | 4,5 | passa |
| Texto principal, claro | 15,9:1 | 4,5 | passa |
| Texto `muted`, escuro, sobre fundo / cartão | 5,9 / 5,4 | 4,5 | passa |
| Texto `muted`, claro, sobre fundo | 4,65 | 4,5 | passa no limite |
| **Texto `faint`, escuro**, sobre fundo / cartão | **2,67 / 2,45** | 4,5 | **falha** |
| **Texto `faint`, claro**, sobre fundo / cartão | **2,43 / 2,63** | 4,5 | **falha** |
| Acento `#6FA3D8` no escuro | 7,4 | 3 (componente) | passa |
| **Acento no tema claro** | **2,37** | 3 | **falha** |
| Verde do Monitor no escuro | 6,6 | 3 | passa |
| **Âmbar `#E0A030` no tema claro** (Monitor) | **2,2** | 3 | **falha** |
| Vermelho `#E05050` no tema claro (Monitor) | 3,7 | 3 | passa |

**A1 (Alta) – Texto "faint" ilegível.** Falha nos dois temas (2,4–2,7:1). É usado em 35 lugares: versão sob o título dos Ajustes, rodapés do Monitor, legendas de eixo, "Atual: …" da tela de papel de parede, textos de apoio. É o tipo de texto que o motorista precisa ler de relance. **Recomendação:** tratar `faint` como cor de *decoração* (linhas, ícones inativos) e não de texto; para texto usar `muted` (≥ 4,5:1). Se quiser uma terceira hierarquia, escurecer `faint` no claro (≈ `#6B6F75`) e clarear no escuro (≈ `#8A8F96`).

**A2 (Média) – Acento e âmbar fracos no tema claro.** O azul-aço (2,37:1) é usado em aba selecionada, borda de seleção e botões principais; o âmbar do Monitor (2,2:1) é o aviso. O Painel já tem uma paleta própria mais escura para o claro (`DashPalette`); falta o mesmo para o resto. **Recomendação:** um `accentOnLight` e níveis do Monitor (`levelColor`) com versões escuras no tema claro.

**A3 (Média) – Estado só por cor.** No Monitor, verde/âmbar/vermelho indicam o nível. O valor numérico e a frase do diagnóstico estão presentes (bom), mas a bolinha e o arco não têm formato diferente. Para quem tem daltonismo (cerca de 8% dos homens) vale um segundo sinal: ícone/símbolo (✓ · ! · ✕) ou texto "NORMAL / ATENÇÃO / CRÍTICO" ao lado da bolinha.

### 4.2 Texto e leitura

**A4 (Alta) – 31 usos de fonte abaixo de 14 sp**, em geral nas telas densas: Viagens (9), Sensores (6), Monitor (5), Falhas (4), Conexão (2), além de 1 em Boas-vindas e 1 em Papel de parede. A 50–70 cm de distância e com olhar de relance, o `CLAUDE.md` já adota letra grande (ISO 15008) nas telas principais, mas as telas de diagnóstico saíram desse padrão. **Parte disso é minha:** o Monitor novo usa 13–15 sp em legendas de gráfico, "mín · média · máx", eixo de tempo e "O Android só informa…". **Recomendação:** piso de **16 sp** para texto de leitura e **14 sp** só para rótulos secundários curtos; o Monitor e as outras telas de diagnóstico devem seguir.

**A5 (Baixa) – Tamanho Extra grande corta conteúdo.** Já documentado: no Extra só 3 dos 6 sensores principais cabem; no Painel a linha "km/h" e a marcha ficam cortadas. A escala automática é boa, mas o Extra nunca foi revisado tela por tela.

**A6 (Baixa) – Uma só língua e sem ajuda de glossário.** Termos como "PID", "ATRV", "Swap" e "carga" aparecem sem explicação nas telas de OBD/Monitor. Para o dono é claro; para um cliente do produto (a meta multi-carro) não. **Recomendação:** uma linha de ajuda por seção ("o que é isto") recolhível.

### 4.3 Movimento e luz
- **A7 (Baixa) – Piscadas:** SHIFT, aviso vermelho e setas piscam (1 vez por segundo ou menos). Está abaixo do limite de 3 piscadas por segundo (WCAG 2.3.1), então **não é um risco de crise**, mas o piscar de 6 animações contínuas no Painel pode cansar à noite. Considerar reduzir brilho do pisca no modo noturno.
- Não há como desligar animações (WCAG 2.3.3, AAA). Baixa prioridade neste produto.

---

## 5. Segurança ao dirigir (o critério mais específico deste produto)

**A8 (Alta) – Nenhuma tela é restringida com o carro andando.** Só "Apagar códigos" tem trava de velocidade (≤ 3 km/h). Mas Sensores (grade de 30+ valores com gráficos), Viagens, Monitor, Tema, Papel de parede, o assistente de 7 passos e a troca de adaptador OBD abrem em qualquer velocidade. Cada uma pede mais de 2 s de olhar e várias toques seguidos.

**Recomendação (modo "Dirigindo"):** com velocidade acima de ~5 km/h (já existe fonte: CAN/OBD), as telas de configuração e diagnóstico mostram um aviso curto ("Disponível com o carro parado") e um botão para voltar à Home, ou abrem em versão reduzida (só o resumo). Manter livres: Home, apps de mídia, Painel, Fox e o botão de apagar a tela. Isso também resolve parte do **A4**, porque a versão densa só aparece parado.

**A9 (Média) – Confirmações com tempo curto (3 s).** "ZERAR" da viagem e "Apagar tudo" do relatório armam por 3 s e desarmam sozinhos. É um bom padrão contra toque acidental, mas o tempo é curto para quem tem tremor ou está num carro em movimento (WCAG 2.2.1). **Recomendação:** 5 s e mostrar a contagem regressiva no próprio botão ("ZERAR? 4…").

**A10 (Média) – Seletor de cor do carro some em 6 s** sem aviso. Mesmo princípio de A9.

**A11 (Média) – Sem retorno tátil ou sonoro.** Não há nenhum feedback de toque (0 usos de háptico/som). Num painel sem botões físicos, o motorista não sabe se o toque pegou sem olhar. A central pode não vibrar, mas o **clique sonoro do sistema** (`playSoundEffect`) é barato e funciona em qualquer aparelho. **Recomendação:** clique sonoro opcional nos botões grandes (Ajustes › Aparência).

---

## 6. Alvos de toque e operação por botões

**O que está bom:** 60 dp nos botões do topo e nos chips, 52–56 dp nos botões e abas dos Ajustes/OBD, 48 dp mínimo no tema, e anel de foco em todo botão (32 usos de `focusRing`, 16 `Pressable`).

**A12 (Média) – Exceções abaixo de 48 dp.** Os campos de limite/alerta da tela de Sensores usam altura mínima de **44 dp** e largura mínima de 56 dp. Está dentro da margem que o projeto adotou (44–48), mas é o menor alvo do app e fica ao lado de outros alvos.

**A13 (Média) – Espaçamento entre alvos.** As abas dos Ajustes/OBD têm só **6 dp** entre si, e os botões do topo da Home têm 5 dp dentro do grupo. Com o carro em movimento, erro de toque é provável. A recomendação comum para uso veicular é **≥ 8 dp** entre alvos adjacentes.

**A14 (Média) – Operação sem toque não foi validada.** O anel de foco existe e foi percorrido no emulador, mas não se sabe se a central envia D-pad. **Teste obrigatório na central:** botão giratório/volante navegando Home → Ajustes → abas.

**A15 (Baixa) – Leitor de tela.** Há 28 descrições de acessibilidade e 36 usos de `semantics`, mas nenhum cabeçalho (`heading()`), nem estado ("selecionada") nas abas e opções, nem região "viva" para avisos. É baixa prioridade para uma central sem TalkBack, mas custa pouco: marcar as abas como selecionadas e os títulos de tela como cabeçalho.

---

## 7. Fluxo das telas e arquitetura de informação

**F1 (Alta) – Voltar perde a aba dos Ajustes (confirmado no emulador).** Ajustes › Carro › Abrir OBD › voltar devolve **Ajustes › Aparência**, não Carro. O mesmo vale para o assistente "Seu carro" e para o Papel de parede, que abre a partir de Aparência mas se o usuário foi à aba Carro e voltou, perdeu o lugar. Causa provável: a aba é guardada dentro da própria tela e a tela é descartada ao navegar. **Correção:** levar a aba selecionada para o `AppRoot` (como já é feito com `obdReturn`) ou guardar em `SettingsStore`/`rememberSaveable` fora da troca de tela.

**F2 (Média) – Home com 6 botões só de ícone.** 🔧 OBD, ☀ tema, ⚙ brilho, ⠿ apps, ⏱ Painel, ⏻ apagar tela. Sem rótulo, a ferramenta 🔧 sugere "ajustes" (e existe um chip "Ajustes" logo abaixo), e o ícone de brilho foi trocado por controles deslizantes para não se confundir com o sol do tema. Para um motorista novo (ou um cliente do produto) o aprendizado é lento. **Recomendação:** rótulo curto sob o ícone em pelo menos OBD, Painel e brilho; ou dica de toque longo; ou renomear a entrada OBD para algo mais claro ("Diagnóstico").

**F3 (Média) – Duas portas de entrada para o OBD e três "ajustes" parecidos.** OBD na Home e em Ajustes › Carro; "Ajustes" (chip), "Ajustes do Android" (Ajustes › Sistema) e "Ajustes" do brilho/ícone. O dono já decidiu manter os dois caminhos do OBD (CLAUDE.md, 2026-12-06); só é preciso padronizar o nome e garantir que voltar leve ao ponto de partida (hoje leva, via `obdReturn`).

**F4 (Média) – A aba Aparência já passa da tela.** Com Tema, Tamanho e Papel de parede, o terceiro cartão fica abaixo da dobra no Grande, e na central a barra da Jancar come ~66 px do topo. O recurso novo (papel de parede) é justamente o que fica escondido. **Recomendação:** cartões mais compactos (botão ao lado do texto) ou 3 colunas nessa aba, para os três caberem sem rolar.

**F5 (Média) – Aba Carro é longa e mistura frequência de uso.** OBD, Retomar a música, Modo seguro do AA, Seu carro e Teclas do volante. "Retomar a música" e "Modo seguro" são interruptores simples (cabem numa linha) mas ocupam um cartão alto cada. **Recomendação:** agrupar os interruptores num único cartão "Comportamento" com linhas compactas.

**F6 (Baixa) – A galeria de temas fica na Home, não nos Ajustes.** Do Ajustes › Aparência o usuário é levado à Home com a galeria aberta e, ao fechar, **fica na Home**, não volta aos Ajustes. Quebra a expectativa de "voltar de onde vim". **Recomendação:** lembrar a origem (como `obdReturn`).

**F7 (Baixa) – Gaveta: 14 apps em 7 colunas, sem busca nem reordenação.** Cabe hoje, mas a 3ª fileira não cabe na altura (por isso o "Launcher original" virou botão de cabeçalho), então o catálogo **não pode crescer** sem repensar a tela. **Recomendação:** rolagem vertical ou páginas antes de entrar o 15º app.

**F8 (Baixa) – Tela apagada.** O botão ⏻ está colado aos outros no topo; um toque sem querer apaga a tela e o usuário precisa tocar de novo. É reversível (toque acorda), mas sem aviso. Aceitável; só observar.

### Pontos fortes do fluxo (manter)
- Voltar do sistema funciona em todas as telas e a Home não "sai" do app.
- Ações destrutivas (apagar códigos, zerar viagem, apagar relatório) têm confirmação em dois passos.
- Estados vazios e de erro dizem o que fazer ("Sem Galeria nesta central…", problemas do OBD com "o que fazer").
- A tela OBD e os Ajustes usam o mesmo desenho de abas: aprendeu um, aprendeu o outro.

---

## 8. Consistência de UI e feedback

**U1 (Média) – Três tamanhos de cartão e de botão coexistem** (cartões de Ajustes, cartões do Monitor, cartões de Viagens). Há tokens (`Dimens`), mas as telas novas (Monitor, Papel de parede) definiram alturas, raios e tamanhos de letra próprios. **Recomendação:** passar o Monitor e o Papel de parede pelos mesmos tokens (`RadiusCard`, `RadiusButton`, `JancarType`).

**U2 (Baixa) – Papel de parede escolhido não é verificado quanto à legibilidade.** Foto do usuário e o degradê "Prata" podem deixar o relógio e os rótulos fracos; o véu do tema ajuda, mas não há medição. **Recomendação:** calcular a luminância média da foto escolhida e aumentar o véu automaticamente (ou avisar "foto muito clara").

**U3 (Baixa) – Prévia do papel de parede usa um relógio fixo.** Mostra se o relógio é legível, mas não os botões nem os cartões, que são onde a leitura falha primeiro.

**U4 (Baixa) – Sem confirmação visual ao aplicar o papel de parede.** O ✓ e a borda mudam (bom), mas o usuário não vê "aplicado". Um aviso curto de uma linha ("Aplicado em todas as telas") fecharia o ciclo.

**U5 (Baixa) – Gráficos do Monitor sem valor ao tocar.** Mostram mín/média/máx, mas não o valor de um instante. Num painel de diagnóstico, tocar para ver "há 40 s: 62%" ajudaria a achar a causa de uma travada.

---

## 9. Roteiro sugerido

### Fase 1 – Correções rápidas (corrige A1, A2, A4, F1; poucas horas)
1. Trocar o texto `faint` por `muted` (ou ajustar `faint`) e conferir os 35 usos. **(A1)**
2. Versão escura do acento e dos níveis do Monitor no tema claro. **(A2, A3)**
3. Piso de 16 sp nas telas de diagnóstico, começando pelo Monitor novo. **(A4)**
4. Lembrar a aba dos Ajustes ao voltar de OBD, assistente e papel de parede. **(F1)**
5. Espaço de 8 dp entre abas e 5 s nas confirmações com contagem visível. **(A9, A13)**

### Fase 2 – Ganhos de fluxo (decisão do dono necessária)
6. Rótulos curtos na fileira de botões da Home (ou toque longo com dica). **(F2)**
7. Aba Aparência cabendo sem rolar, e interruptores agrupados na aba Carro. **(F4, F5)**
8. Lembrar a origem da galeria de temas (voltar aos Ajustes). **(F6)**
9. Clique sonoro opcional nos botões. **(A11)**

### Fase 3 – Segurança e produto
10. **Modo "Dirigindo"**: restringir ou simplificar as telas de configuração e diagnóstico com o carro andando. **(A8, o de maior valor)**
11. Verificação de legibilidade do papel de parede e toque no gráfico para ver o valor. **(U2, U5)**
12. Marcar cabeçalhos e abas selecionadas para leitor de tela e glossário do OBD. **(A15, A6)**

### Como validar (na central, com o carro parado e depois andando)
| Teste | Critério de aceite |
| --- | --- |
| Ler 5 textos pequenos a 60 cm, de relance | acerta ≥ 4 de 5 em ≤ 2 s |
| Tocar 10 vezes cada aba e botão do topo, parado | 0 erros; com o carro andando, ≤ 1 erro |
| Voltar de OBD / Assistente / Papel de parede | cai na aba de origem |
| Botão giratório/D-pad: Home → Ajustes → Monitor | alcança tudo e mostra o foco |
| Tema claro, sol direto | texto secundário legível |
| Tamanho Extra, todas as telas | nada cortado |

---

## 10. Tabela-resumo dos achados

| ID | Gravidade | Tema | Achado | Esforço |
| --- | --- | --- | --- | --- |
| A1 | Alta | Contraste | Texto `faint` com 2,4–2,7:1, em 35 lugares | Pequeno |
| A4 | Alta | Leitura | 31 usos de fonte < 14 sp em telas de diagnóstico | Pequeno |
| A8 | Alta | Segurança | Nenhuma tela de configuração/diagnóstico é restrita andando | Médio |
| F1 | Alta* | Fluxo | Voltar perde a aba dos Ajustes (confirmado) | Pequeno |
| A2 | Média | Contraste | Acento (2,37) e âmbar (2,2) falham no tema claro | Pequeno |
| A3 | Média | Cor | Nível do Monitor só por cor | Pequeno |
| A9 | Média | Tempo | Confirmação de 3 s, sem contagem | Pequeno |
| A10 | Média | Tempo | Seletor de cor some em 6 s | Pequeno |
| A11 | Média | Feedback | Sem som nem vibração ao tocar | Pequeno |
| A12 | Média | Toque | Alvos de 44 dp nos Sensores | Pequeno |
| A13 | Média | Toque | 5–6 dp entre botões/abas adjacentes | Pequeno |
| A14 | Média | Botões físicos | D-pad não validado na central | Teste |
| F2 | Fileira do topo da Home: o 1º toque mostra o nome do botão por 2 s (OBD, Tema claro/escuro, Brilho, Apps, Painel, Apagar tela); o 2º toque no mesmo botão executa. Escolha do dono. Atenção: cada ação agora custa 2 toques; segurar o tema continua abrindo a galeria direto | feito (emulador) |
| F3 | Média | Fluxo | Dois caminhos para o OBD e três "ajustes" | Pequeno |
| F4 | Média | Fluxo | Aba Aparência passa da tela (papel de parede escondido) | Pequeno |
| F5 | Média | Fluxo | Aba Carro longa, interruptores em cartões altos | Pequeno |
| U1 | Média | Consistência | Telas novas fora dos tokens de tamanho | Pequeno |
| A5 | Baixa | Texto | Tamanho Extra corta conteúdo | Médio |
| A6 | Baixa | Texto | Termos técnicos sem explicação | Pequeno |
| A7 | Baixa | Movimento | Muitas animações contínuas no Painel | Pequeno |
| A15 | Baixa | Leitor de tela | Sem cabeçalhos nem estado nas abas | Pequeno |
| F6 | Baixa | Fluxo | Galeria de temas não volta aos Ajustes | Pequeno |
| F7 | Baixa | Fluxo | Gaveta cheia, não pode crescer | Médio |
| F8 | Baixa | Fluxo | Apagar tela sem aviso, colada aos outros botões | Pequeno |
| U2–U5 | Baixa | UI | Legibilidade do papel de parede, prévia, aviso, valor no gráfico | Pequeno |

\* F1 é pequeno e confirmado, então entra na Fase 1 mesmo sendo de fluxo.

---

## 11. Declaração de limites
Esta auditoria é uma revisão de especialista sobre código e emulador. **Não substitui** teste com motoristas na central. Os achados A14 e A15 e todos os critérios da tabela de validação dependem de teste real. Os números de contraste são cálculos exatos sobre os tokens do tema; os de fonte e foco vêm de busca no código e podem conter usos que não são texto de leitura (por exemplo, rótulos decorativos).

---

## 12. Status da Fase 1 (aplicada em 3.0.1, 2026-12-29)

Conferido no emulador (escuro e claro); **não** na central.

| Item | O que foi feito | Estado |
| --- | --- | --- |
| A1 | `faint` passou a `#7C8188` (escuro, 4,6:1 no cartão) e `#6B6F75` (claro, ~4,5:1); teste de paleta atualizado | feito |
| A2 | Acento do tema claro escurecido para `#2F6BA8` (4,9:1); níveis do Monitor com versões escuras no claro (verde 5,2 · âmbar 4,9 · vermelho 5,3) | feito |
| A3 | Estado do Monitor só por cor | **pendente** (Fase 2) |
| A4 | Monitor, Papel de parede e versão dos Ajustes subiram para ≥ 14 sp (legendas) e 16 sp (detalhes). **As telas OBD (Viagens, Sensores, Falhas, Conexão) ainda têm fontes < 14 sp** | parcial |
| A9 | Confirmações ("ZERAR?", "APAGAR?") agora armam por 5 s e mostram a contagem no botão; no Painel o rótulo transborda em vez de cortar o número no Extra | feito |
| A13 | 8 dp entre as abas dos Ajustes e do OBD. Os botões do topo da Home **não** mudaram (a soma das larguras é apertada) | parcial |
| F1 | A aba dos Ajustes passou para o `AppRoot`: voltar do OBD, do assistente ou do papel de parede cai na mesma aba (testado: Carro › OBD › voltar = Carro) | feito |

Fica para a próxima rodada: A3, o restante de A4 (telas OBD), A10 (seletor de cor, 6 s) e o espaço dos botões do topo da Home.

---

## 13. Status da Fase 2 (2026-12-29, em andamento)

| Item | O que foi feito | Estado |
| --- | --- | --- |
| F6 | A galeria de temas aberta por Ajustes › Aparência devolve aos Ajustes ao escolher um pacote ou voltar (testado: voltar cai em Aparência) | feito |
| A11 | Ajustes › Aparência › **Clique sonoro** (desligado por padrão): toca o clique do Android em todo botão que usa `Pressable`. Segue o "sons de toque" do Android; **não ouvido no emulador nem na central** | feito, não ouvido |
| F2 | Rótulos na fileira do topo da Home | **aguarda decisão do dono** (não cabe rótulo ao lado de 6 botões; opções: rótulo só no botão tocado/segurado, ou 4 botões maiores) |
| F4, F5 | Aparência cabe inteira sem rolar (textos curtos, 4 cartões); na aba Carro os atalhos (OBD, Seu carro) vêm primeiro e os dois interruptores ficam lado a lado | feito |

---

## 14. Status da Fase 3 (2026-12-29, parcial)

| Item | O que foi feito | Estado |
| --- | --- | --- |
| A8 | **Modo "Dirigindo"** (`system/DrivingMode`, `ui/nav/DrivingLockScreen`): a 8 km/h ou mais (sai abaixo de 3) Ajustes, OBD e Papel de parede mostram "Disponível com o carro parado", com **Voltar à Home** e **Sou passageiro** (libera até o carro parar). Velocidade **só do OBD**: sem adaptador conectado não trava. Testado no emulador com velocidade falsa (`ThemeSetActivity --ef speed 40`); **não testado no carro** | feito |
| A15 | Abas dos Ajustes, do OBD e das Viagens marcadas como selecionáveis; títulos "Ajustes" e "OBD" como cabeçalho | feito (sem TalkBack) |
| U2, U5, A6 | Legibilidade do papel de parede, valor ao tocar nos gráficos, glossário do OBD | **pendente** |

---

## 15. Fase 3 concluída (3.1.0, 2026-12-29)

| Item | O que foi feito | Estado |
| --- | --- | --- |
| U5 | Tocar ou arrastar nos gráficos de RAM, temperatura e CPU do Monitor marca a leitura e mostra "há 6 s: 18 %" no título (`ui/settings/ChartPick`). Arrasto vertical continua rolando a tela | feito (emulador) |
| A6 | Bloco recolhível "O que são estes termos?" na aba Sensores do OBD e no Monitor (`ui/components/HelpNote`, `Glossary`) | feito |
| U2 | Tela Papel de parede avisa "Fundo muito claro: o relógio e os textos podem ficar difíceis de ler" quando o contraste do texto do tema sobre o fundo escolhido (com o véu de 45%) fica abaixo de 4,5:1 (`profile/WallpaperLegibility`). Só avisa; não escurece sozinho. **Aviso não visto na tela**: nenhum fundo embutido é claro o bastante; coberto por teste de unidade | feito |

---

## 16. Fase 4 – sobras (2026-12-29)

| Item | O que foi feito | Estado |
| --- | --- | --- |
| A4 | Todos os textos de 11–13 sp das telas OBD (Viagens, Sensores, Falhas, Conexão) subiram para 14 sp; conferido em Viagens, Sensores e Falhas no tamanho Extra, sem cortes | feito |
| A3 | Monitor: os anéis mostram "atenção"/"crítico" sob o nome quando fora do normal, e o veredito começa com "Atenção:"/"Crítico:" | feito |
| A10 | Seletor de cor do carro some em 12 s (antes 6 s) | feito |
| A13 | Espaço entre os botões do topo da Home **mantido**: a fileira de 6 botões mede 385 dp na coluna do tema Grade (420 dp); aumentar o espaço empurraria o último botão para fora. A dica ao tocar (Fase 2) reduz o erro de toque | decidido não mudar |
