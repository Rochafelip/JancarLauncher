# Assistente de configuração: passos sem cortes e com retorno (2.8.0)

Continuação da revisão de telas com prévia de debug (`SetupPreviewActivity --es step <Passo> [--ez nophoto true] [--es size Extra]`). Capturas em `2026-12-16-assistente-visual-img/`. É a primeira tela que um cliente novo vê.

## O que encontrei
1. **Foto**: o botão "Escolher a foto" fica abaixo da foto já escolhida, fora da vista; trocar a foto exige rolar.
2. **Marcar na foto**: foto cortada pelo rodapé (a descrição + prompt + 2 botões empilhados gastam a altura).
3. **Nome**: campo sem texto de exemplo (parece um retângulo vazio).
4. **Paleta**: troca a cor sem mostrar o efeito.
5. **Tanque, motor e dados**: 5 ajustes empilhados em 1/3 da largura, valor desalinhado dos botões −/+, dois botões longos "toque para mudar".
6. **Adaptador**: só texto, sem ação.
7. **Permissões**: não diz o que já foi concedido.
8. **Progresso**: só "n de 7" no título.

## Decisões
- Barra de progresso de 7 segmentos sob o título.
- Foto: botão primeiro ("Escolher…" / "Trocar a foto") e a prévia depois.
- Marcar: o prompt e os dois botões na mesma linha; sem o parágrafo; foto inteira à vista.
- Nome: texto de exemplo "Meu carro".
- Paleta: linha de prévia (botão e barra na cor escolhida).
- Motor e dados: ajustes em 2 colunas quando cabem (≥ 680 dp úteis; Extra empilha), valor centralizado, e dois botões curtos lado a lado (combustível; fonte dos dados).
- Adaptador: botão "Abrir o Bluetooth do Android".
- Permissões: cada botão mostra "concedida" (destacado) ou "pendente", relida ao voltar das Configurações.
- `SetupFlow(start)` e `SetupScreen(startStep, startPhoto)`: ganchos para a prévia; o padrão é o de sempre.

## Não-objetivos
Ordem e conteúdo dos passos, o perfil gravado, o teclado (a central pode não ter).
