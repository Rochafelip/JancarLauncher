# Critérios de pronto — JancarLauncher

Estado em 2026-11-05. **Tudo foi verificado no emulador (Android 15, API 35, 1024×600 @160 dpi); nada na central real (API 27).** A coluna "Evidência" diz exatamente o que foi visto. Itens marcados ⚠ dependem da central.

| # | Critério | Estado | Evidência |
|---|---|---|---|
| 1 | Roda na central sem crash após reinício e após desativar um app-alvo | ⚠ parcial | Emulador: reboot real (`adb reboot`) abre o launcher como HOME 4 s após o boot, sem crash; alvo ausente/desativado só mostra toast (nenhum `FATAL EXCEPTION`). Central: não testado. |
| 2 | Os 4 blocos abrem o destino certo sem diálogo de escolha | ⚠ não verificado | Intents explícitos (nunca `ResolverActivity`), testados em unidade (`AppLauncherTest`). Rádio, Android Auto e CarPlay reais não abertos (não existem no emulador). Música e Vídeo agora apontam para activities confirmadas via `dumpsys` na central (`AppTargets`), mas ainda não foram abertas lá. |
| 3 | Auto/CarPlay decidido **antes** do `startActivity` | ✅ unidade | `ProjectionChooserTest` (9) e `LaunchControllerTest`: com iPhone pareado só o CarPlay é iniciado, o Android Auto nunca. Leitura real de Bluetooth/USB com celular: ⚠ não testada. |
| 4 | Tema persiste | ✅ emulador | Alternar → `force-stop` → reabrir mantém o tema (Fase 2). |
| 4b | Brilho funciona (ou fallback documentado) | ◐ | Janela: slider 40%→88%, persiste após reabrir; teclas D-pad ajustam e **persistem** (86%→100%, mantido após reabrir). Brilho do **sistema** (`WRITE_SETTINGS`) não verificado; fallback de janela documentado em `INSTALL.md` §5. O launcher não mexe no brilho antes de o usuário escolher. |
| 5 | Alvos de toque ≥ 44 dp; hex exatos | ✅ | Botão de tema/brilho 48×48 dp e chips 48 dp de altura (uiautomator); `PaletteTest` confere cada hex do spec. |
| 6 | Rollback testado e documentado | ✅ emulador / ⚠ central | Emulador: `set-home-activity` do nosso app + Home abre o launcher; rollback + Home volta ao NexusLauncher. Central: o guia (`docs/INSTALL.md`) manda testar antes. |
| 7 | Memória dentro da meta e estável | ◐ | Release (R8) no emulador: PSS 24–33 MB (meta ≤ 70 MB), Java heap ~6,8 MB, 1 Activity sempre. Sobe nos ~10 primeiros ciclos (aquecimento) e na 2ª metade fica em 8–14 KB/ciclo. Rodadas: 31 + 31 amostras (~20 min cada). **Não foi feito o teste de 2 h** e a central é ARMv7 com outra memória — meta não confirmada lá. |
| 8 | Boas-vindas ao ligar o carro (suspensão) | ✅ emulador | Tela apagada ~10,7 min → ao acordar aparece a Boas-vindas; apagada 25 s → não aparece. Boas-vindas também após reboot (`boot_count` 6→7). Caso do processo morto na suspensão coberto por unidade (`WakeWelcomeTrackerTest`), não reproduzido no aparelho. A central pode dormir sem os eventos de tela (MCU/ACC): ⚠. |
| 9 | Botão "Apagar tela" acorda no toque, direto na Boas-vindas | ✅ emulador / ⚠ central | Emulador 1024×600: tela preta com `sbrt=0.0` + `KEEP_SCREEN_ON` + barras escondidas; toque, D-pad e voltar → Boas-vindas com o brilho restaurado; volume chega ao `AudioService` sem acordar; outro app por cima → ao voltar, Boas-vindas e `KEEP_SCREEN_ON` limpo; modo noturno virando às 05:30 com a tela apagada continua preto e aplica o brilho ao acordar. Lógica em `ScreenOffPolicyTest` (13). Central: backlight em brilho 0 e suspensão com a flag não verificados. |
| 10 | Painel de velocidade/RPM (estilo esportivo) | ✅ emulador (dados simulados) / ⚠ central | Emulador 1024×600 com valores falsos injetados por patch temporário (não commitado): 850 rpm acende 4 segmentos azuis + "FREIO DE MÃO" vermelho; 2750 azul; 5000 entra no âmbar; 6050 barra vermelha piscando e RPM em vermelho. Sem serviço: "—" cinza e aviso "Serviço do carro desconectado". Toque longo → Diagnóstico (ICar + CAN); voltar fecha → voltar → Home. Home sem os cards de calibração (blocos inteiros). Lógica em `DashModelTest` (20, com odômetro) e `ScreenRestoreTest` (7). Central (2026-11-07, carro desligado): `ICar` conecta (`bind ok`) mas devolve tudo desconhecido (-1/0) — validar com o motor ligado; odômetro (CAN) e layout compactado verificados só no emulador com a altura da central (1024×558). |
| 11 | "Tocando agora" com a Música da Jancar | ✅ central | Central real, pendrive tocando: card mostra título ("Pocketful of Sunshine"), capa (ARGB cru → PNG, cores corretas) e botão pausar; pausar/tocar pelo card param/retomam o player da Jancar e o botão alterna. Via `IMedia` (`JancarMediaClient`). Lógica em `JancarNowPlayingTest` (12). Bluetooth/apps de terceiros (MediaSession) não verificados na central. |

## Qualidade

- `./gradlew testDebugUnitTest` → **181/181**, 0 falhas (96 da Fase 1-7 + 31 das Fases 8-12: modo noturno, Tocando agora, indicador de ADB — ver `ledger.md`; + 2 do `AppTargetsTest` com os pacotes confirmados na central; + 13 do `ScreenOffPolicyTest`, botão "Apagar tela"; + 20 do `DashModelTest` e 7 do `ScreenRestoreTest`, Painel; + 12 do `JancarNowPlayingTest`, Música da Jancar). Passa também no Windows (`SettingsStoreTest` usa `OkioStorage`).
- `./gradlew lintDebug` → **0 erros**, 6 avisos (versões novas de AGP/Kotlin/core-ktx, `targetSdk`, e orientação fixa — intencionais para a central).
- Release minificado (R8 + shrink): **1,5 MB** (debug 10,8 MB), assinado com a chave de debug (a central não valida assinatura).
- Revisão de código (`/code-review`, 9 achados): 2 corrigidos com teste (D-pad não salvava brilho; Boas-vindas perdida se o processo morrer na suspensão), 7 adiados — ver `ledger.md`.

## Antes de dar como entregue na central

1. ~~Rodar `adb shell pm list packages` e preencher Música, Vídeo e os 7 apps da Gaveta em `AppTargets.kt` / `DrawerCatalog.kt`.~~ Feito (commit `ac70fcf`).
2. Repetir a lista de `docs/INSTALL.md` §9 na central e anotar o resultado.
3. Conferir se desligar/ligar o carro dispara tela apagada/acesa (Boas-vindas ao acordar) e medir memória lá (`dumpsys meminfo com.rocha.jancarlauncher`).
4. Testar "Apagar tela" na central: o backlight apaga de fato com brilho 0? Depois de alguns minutos apagada, o toque ainda acende (a central não suspendeu)?

5. 1.18.0 no carro: Waze 10 min no Motorola com o modo seguro do Android Auto ligado e desligado; exportar o relatório (Relatório de erros › Exportar para suporte) e ler as linhas `aa`.

6. 1.19.0 no carro: ler falhas, apagar um código de teste (ignição ligada, motor desligado, carro parado), conferir o relatório salvo e a releitura; ver as linhas `obd` do log.

7. 1.20.0 no carro: abrir Viagens (melhor/pior, vs. anterior, exportar CSV e abrir no celular/PC) e Sensores (mín/máx, gráfico, definir alerta e ver a borda vermelha); conferir a fluidez da aba.

8. 2.0.0: instalar **sobre** a 1.20.0 e conferir que o Fox continua igual (foto, cores, tanque, cor do carro); numa instalação **limpa** (ou "Refazer o assistente") passar nome → foto (da Galeria e, se não houver, da pasta `fotos` por pendrive) → paleta → tanque → permissões e ver se o tema fica legível; testar um perfil "só OBD" (sem velocidade/portas pelo CAN) e reabrir o app.

9. 2.1.0: instalação limpa, escolher uma foto de celular, **marcar** farol, setas e portas no passo "Marcar na foto" (e pular o resto), ajustar a escala dos relógios, concluir e abrir Painel › carro: título com o nome do carro, foto no cartão, relógios na escala escolhida; com a central ligada ao CAN, abrir uma porta e acender o farol e ver o balão e o brilho no ponto marcado. Repetir com um PNG de fundo transparente (a foto aparece solta). Conferir que o perfil `fox` (instalação sobre a 2.0.0) ficou igual: foto recortada, painel do Fox, cor do carro. Perfil sem foto: aviso "Sem foto do carro".

10. 2.1.1: aba OBD › Sensores no carro: a 1ª tela mostra giro, velocidade, água, tensão, carga e pedal ao vivo; abrir cada grupo pelos selos; definir um alerta baixo (ex.: giro acima de 800 parado) e ver a contagem "n em alerta", o selo "Alertas (n)" e a seção "Em alerta"; editar um limite não deve deixar buraco na grade; contadores sem gráfico; um sensor parado desenha linha reta. Carro que não informa algum dos principais: a faixa tem menos cartões. Conferir a fluidez com os 30 sensores (a leitura continua um PID por vez).

11. 2.1.2: aba OBD › Viagens no carro: resumo de Hoje/Semana/Tudo com a cor da média e as barras das últimas viagens; a viagem atual atualiza "agora" enquanto anda; cartões antigos abrem os selos (parado, giro, água, bateria); verde/vermelho batem com a sensação do dono (acima/abaixo da média dele).

12. 2.2.0: aba OBD › Viagens: definir a meta do mês (tocar o cartão), ver o gasto/projeção bater com as viagens e os preços do Painel; a cor muda ao passar da meta; as dicas só aparecem com viagens suficientes e fazem sentido para o seu uso. Sem preço do litro o cartão pede os preços.

13. 2.3.0: exportar no carro: com o pendrive conectado, "Relatório do mês" e "Todas as viagens (CSV)" gravam em `JancarLauncher/` no pendrive (precisa de `pm grant ... WRITE_EXTERNAL_STORAGE`); abrir o arquivo no celular/PC; sem permissão ou sem pendrive a mensagem diz onde o arquivo ficou. Conferir se o pendrive aparece em `/storage/<id>` e se grava na raiz ou só na pasta do app.

14. 2.4.0: aba OBD › Falhas no carro: ler as falhas e conferir o veredito/contadores; apagar (confirmação no topo) e ver o apagamento aparecer no **Registro de falhas** com o desfecho e o quadro congelado; ler de novo e ver "visto em N leituras". Aba Conexão: derrubar a conexão (carro desligado) e conferir a frase de ajuda e os eventos legíveis.

15. 2.5.0: aba OBD › Falhas: com o pendrive conectado, "Exportar para o pendrive" grava `JancarLauncher/falhas-<data>.html`; abrir no celular/PC e conferir códigos, causas, apagamentos e leituras. Sem pendrive, a mensagem diz que ficou na memória do app.

16. 2.6.0: Painel sem cortes: marcha inteira no tamanho Grande, giro e ZERAR sem quebrar no Extra, linha de baixo com o carrinho das portas, bloco de consumo compacto com a faixa SHIFT/aviso. Conferir no carro, nos três tamanhos, andando e na troca de marcha.

17. 2.7.0: Ajustes em duas colunas (Normal/Grande) e interruptores de verdade em "Retomar a música" e "Modo seguro do Android Auto". Conferir no carro e a navegação por D-pad entre as colunas.

18. 2.8.0: assistente de configuração com barra de progresso, botão de foto no topo, prévia da cor, ajustes em duas colunas e estado das permissões. Conferir com um cliente novo (instalação limpa) e com a foto de um carro de verdade.

19. 2.9.0: Home: botões do topo todos do mesmo tamanho (mínimo 56 dp) nos 6 temas, brilho com ícone de controles deslizantes, player do tema Central sem cortar o título, folga entre player e chips no tema Carro. Conferir na central, nos três tamanhos e no claro, principalmente o tema Grade (coluna da direita mais larga) e o Carro no Extra (agora com a barra no lugar do cartão).

20. 2.10.0: Gaveta com rótulos sem corte ("Não instalado", nome em até 2 linhas) e apps ausentes mais legíveis (70% de opacidade na Grade, 65% no estilo Atual). Conferir na central com os apps reais instalados, nos três tamanhos e no claro.

21. 2.11.0: tela do Carro genérica conferida com prévia (foto recortada, foto comum, em retrato, sem foto; escalas de relógio); aviso "sem foto" centralizado. Conferir com a foto real de um cliente. Limite conhecido: foto em retrato fica estreita e os balões das portas cobrem boa parte dela.

22. 2.12.0: telas pequenas conferidas com prévia (brilho, limite de velocidade, preço do litro, relatório de erros, galeria de temas, Boas-vindas) nos 3 tamanhos e no claro; só o controle de brilho mudou (botão de arrastar 26 dp, traço 6 dp). Conferir o controle de brilho com o dedo na central.

23. 2.13.0: painel sobre o Android Auto com botões ⏮⏯⏭ de 48 dp nos três estilos (a Barra tinha 44 e o Compacto 40; o cartão do Compacto ficou mais largo, 180 dp). Conferir no carro com o AA aberto: tocar os botões sem mover o cartão e arrastar o cartão sem acionar botão.

24. 2.13.1: assistente com o teclado na tela: a activity redimensiona (`adjustResize`), o campo do nome rola para ficar à vista e o ✓ do teclado fecha o teclado; "Configurar depois" e "Próximo" ficam visíveis. Conferido só no emulador; conferir na central se ela tiver teclado.

25. 2.14.0: tela do Carro genérica com foto em pé: a foto inteira num cartão (altura da caixa) e, ao lado, uma lista de cápsulas âmbar com as portas abertas, sem balões por cima dela. Conferir com uma foto real de cliente em retrato.
