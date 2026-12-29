# Registro de sensores e resumo por viagem (desenho, 2026-12-29)

Estado: **aguardando aprovação do dono**.

## Intenção

Gravar as leituras do OBD ao longo do tempo, virar planilha e mostrar se algum sensor saiu da faixa.
É o primeiro passo do "app que vira um cérebro": antes de aprender com o histórico, é preciso ter histórico.

## Abordagens consideradas

1. **Só gravar** (planilha crua). Mais simples; achar o problema fica por conta do dono.
2. **Gravar e resumir** (escolhida pelo dono). Planilha crua mais um resumo que separa motor frio, marcha lenta e rodando.
3. **Análise sozinha com histórico.** Precisa de semanas de dados; fica para depois, em cima do que o 2 gravar.

## O que entra

### Gravação

- Automática com o OBD conectado, inclusive com o Android Auto na frente. Sem botão para ligar.
- Um arquivo por ligada do carro. Começa quando o **motor gira** (não quando o carro anda, como as viagens),
  para pegar o aquecimento. Parada de até 3 min não divide.
- Uma linha a cada 5 s: data e hora, estado (frio / lenta / rodando) e todos os sensores do `PidCatalog`
  que o carro suporta, mais a tensão do adaptador. Sem leitura = célula vazia, nunca valor repetido de minutos atrás
  (valor com mais de 30 s não entra).
- Rodízio: velocidade, giro e acelerador seguem como hoje; a cada ciclo do `ObdClient` lê mais **um** sensor
  dos demais. O Painel não pode ficar visivelmente mais lento.
- Escrita linha a linha em `filesDir/obd/log/`, para o corte de energia não perder a viagem.
  Guarda os 30 arquivos mais novos. Arquivo com menos de 2 min de motor ligado é apagado.
- CSV no formato das viagens (`;` e vírgula decimal).

### Resumo

- Por estado: **frio** (água < 70 °C), **lenta** (quente, parado), **rodando** (quente, andando).
  Sem a temperatura da água, não há separação e o resumo avisa isso.
- Para cada sensor e estado: mínimo, média, máximo e tempo fora da faixa.
- Marca "fora da faixa" só com pelo menos 30 s somados, para um pico isolado não virar alarme.
- Sensor sem faixa de referência aparece só com os números.

Faixas iniciais, **genéricas, não são especificação da VW**:

| Sensor | Vale em | Faixa |
|---|---|---|
| Temperatura da água | lenta, rodando | 75 a 105 °C |
| Tensão (adaptador) | motor girando | 13,2 a 14,8 V |
| Ajuste de combustível, curto e longo | lenta, rodando | −10 a +10 % |
| Giro | lenta | 650 a 1100 rpm |
| Pressão do coletor | lenta | 20 a 50 kPa |

Limite que o dono já tiver posto num sensor (aba Sensores) vale no lugar da faixa da tabela.

### Onde aparece

- Aba **Viagens** da tela OBD, seção "Diagnóstico": lista das gravações (data, duração, "tudo na faixa" ou
  "2 sensores fora").
- Tocar numa gravação mostra os sensores fora da faixa.
- Botão **Exportar** grava a planilha (CSV) e o resumo (HTML) no pendrive ou na memória do app (`saveForUser`).

## Fora deste passo

Aviso enquanto dirige, comparação com viagens anteriores, envio automático pela internet, gráficos.

## Limitações aceitas

- "Fora da faixa" aponta o que investigar; não é diagnóstico.
- Sensor que varia rápido (sonda lambda) não é bem retratado com uma linha a cada 5 s: entra na planilha, sem marca.
- Quanto o rodízio demora para dar a volta depende do adaptador e **não foi medido**.

## Conferir

- Testes de unidade: estados, faixas, regra dos 30 s, formato do CSV, abertura e fechamento de arquivo.
- Emulador com dados falsos: a seção Diagnóstico.
- No carro: o Painel continua fluido; quanto dura uma volta do rodízio; a gravação sobrevive a desligar o carro;
  a exportação no pendrive (nunca testada de verdade).

## Fica a critério de quem implementar

Nomes de classes, formato interno da lista de gravações e o layout da seção, seguindo o que a tela OBD já usa.
