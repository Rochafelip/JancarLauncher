# Abas OBD › Falhas e Conexão: visual, registro de falhas e apagar (2.4.0)

Pedido do dono: analisar as abas Falhas e Conexão com dados falsos, melhorar o visual e, "se trazer logs para falhas e resetar a falha seria ideal". Capturas em `2026-12-15-obd-falhas-conexao-img/` (prévia: `ObdClientPreviewActivity --es tab Falhas --ez mock true [--es faults some|none]` e `--es tab Conexao [--es state ...] [--ez found true]`).

## O que encontrei
**Falhas**
1. Resultado é uma lista plana: não diz de cara "o que está errado"; gravidade só numa listra de 5 dp; nada indica que a linha abre a explicação.
2. **O app grava um relatório a cada apagamento (`ClearStore`: códigos, quadro congelado, desfecho) e nenhuma tela o mostra.** O registro existe e é invisível.
3. "Apagar códigos" fica no fim da lista, depois do texto de aviso; o desfecho aparece num cartão cinza sem cor.
4. Histórico = uma linha de texto por leitura, sem destaque de código que se repete nem de que um código voltou depois de apagado.
**Conexão**
1. Estado ("Conectado") é uma linha pequena; botões e lista com o mesmo peso; o "o que fazer" de cada problema não existe (o aviso de permissão fica laranja no fim do cartão).
2. "Últimos eventos" é o log cru (`obd: caiu: IOException: read failed (…)`): ilegível para quem não é técnico.
3. Aparelhos pareados mostram o endereço MAC como se fosse informação útil; "parear" é só um texto cinza.

## Decisões
- **Falhas**: cartão de topo com o veredito ("Nenhuma falha encontrada" / "2 confirmadas · 1 pendente"), contadores coloridos, luz de injeção, hora da leitura, **LER FALHAS** e **APAGAR CÓDIGOS** lado a lado (a confirmação abre ali mesmo, no topo). Códigos com tag de gravidade (ALTA/MÉDIA/BAIXA), "evite rodar" e "visto em N leituras"; seta que gira ao abrir.
- **Apagar** continua o modo 04 com as 5 guardas de sempre (`ClearGate`/`ClearDtc` não mudam). **Não existe apagar um código só**: o modo 04 apaga todos; a tela diz isso.
- **Registro de falhas** (novo): linha do tempo única de leituras e apagamentos (`obd/FaultLog`), mais novo primeiro, 12 itens; cada apagamento mostra desfecho colorido (Apagado / Voltou / Carro recusou…) e, ao tocar, os códigos e o **quadro congelado** salvo. Lê `ClearStore`, que já existia.
- **Conexão**: cartão de topo com o estado grande, adaptador, tensão, nº de sensores; para cada problema, **uma frase de o que fazer** (`ObdProblem.help()`); Reconectar em destaque; eventos traduzidos (`ObdLogLines.pretty`), com ponto colorido.
- Nada muda no protocolo, nas guardas nem no que se grava.

## Não-objetivos
Apagar um código isolado (o OBD não permite); exportar o registro para o pendrive (fica para depois); mexer nas abas Sensores/Viagens.
