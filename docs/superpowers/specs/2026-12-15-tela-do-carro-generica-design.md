# Tela do carro para qualquer carro: spec

Data: 2026-12-15 · Versão alvo: 2.1.0 · Origem: teste da 2.0.0 no emulador, item 6 de `docs/superpowers/teste-emulador-2.0.0.md`.

## Intenção e por quê

Pedido do dono, depois de ver a tela do carro com o perfil de outro carro: "não gostei; gostaria que a pessoa colocasse a foto do carro ali e ficaria igual ao meu".

Hoje a tela do carro (`Screen.Car`, aberta pelo botão de carro do Painel) é só do Fox: título "FOX", foto recortada do Fox, relógios com a escala do Fox (giro 0–8, faixa vermelha a partir de 6,5; velocímetro 0–200), balões de porta e brilho dos faróis posicionados à mão para aquela foto. Com o perfil de outro cliente ela mostra o carro de outra pessoa. É a parte mais bonita do app e a que mais vende; precisa funcionar para o carro de cada cliente.

## Objetivos

1. Com um perfil que não é o Fox, a tela do carro mostra **a foto do cliente**, com **os mesmos relógios, visor âmbar, setas, portas abertas e faróis** da tela do dono.
2. O cliente diz **onde ficam** farol, setas e portas **tocando na foto**, num passo do assistente. Os balões e o brilho caem no lugar certo para qualquer carro e qualquer ângulo.
3. A escala dos relógios vem do perfil (giro máximo, início da faixa vermelha, velocidade máxima).
4. **O Fox do dono fica idêntico à 2.0.0**: mesma foto, relógios, balões, cor do carro.

## Não objetivos

- Remover o fundo da foto automaticamente: pesa na central (2 GB, GPU Mali-450) e erra em fundo escuro e reflexos.
- Troca de cor do carro para outros perfis (precisa de máscara da lataria; continua só no Fox).
- Editar, listar, trocar ou apagar perfis depois de criados (item 5 das notas): é o próximo projeto e reaproveita o passo de marcação.
- Logotipo e visual de marca (VW, Fiat…): o painel genérico não imita marca.
- Perfil do OBD/CAN: nada muda na leitura de dados.

## Antiobjetivos (falha mesmo se "funcionar")

- Mostrar o Fox, "FOX" ou a escala do Fox para um perfil de outro carro.
- Balão ou brilho fora do carro porque a foto foi mostrada com margem (a conversão do toque usa a área real da imagem).
- Obrigar a marcar tudo: quem pular o passo ainda tem uma tela de carro utilizável.

## Restrições

Android 8.1/API 27, 1024×600, Mali-450 (só desenho 2D em Compose, como hoje). Teclado inexistente: toda a marcação é por toque e botões. Textos em português. Regras novas são objetos puros com teste unitário, como no resto do projeto.

## Abordagens consideradas

| | Como | Troca |
|---|---|---|
| A | Foto num cartão arredondado, sem marcação (balões numa fileira de texto) | Simples; não fica igual ao do dono |
| B | **Foto + o cliente marca os pontos (escolhida, com A como reserva)** | Funciona com qualquer foto; 6–8 toques a mais no assistente |
| C | Aceitar só PNG recortado | Fica idêntico, mas quase ninguém tem o PNG |
| D | Recorte automático no aparelho | Pesado e instável; descartado |

Escolhida: **B**. A foto sem fundo transparente aparece num cartão arredondado (A); se o arquivo já tem fundo transparente (C), aparece solta, como a do dono. O dono escolheu "foto do cliente igual ao meu" ao ver as opções.

## Decisões

- **Perfil** ganha dois campos opcionais, sem mudar a versão do arquivo (arquivos antigos abrem com os valores do Fox):
  - `cluster` = escala dos relógios: `rpmMaxK` (6–10, em milhares), `redFromK` (Float, ≥ 3 e < `rpmMaxK`), `speedMax` (160–280, de 20 em 20). Padrão = Fox (8; 6,5; 200).
  - `markers` = pontos marcados na foto, em fração 0..1 da imagem: farol, farol de milha (opcional), seta esquerda, seta direita, cada uma das 6 portas. Qualquer um pode faltar.
- **Qual tela abrir** (`CarScreenMode.of(perfil)`): perfil `fox` → a tela do Fox de hoje, sem tocar; qualquer outro (inclusive sem perfil) → a tela genérica. Sem perfil/sem foto: o relógio e o visor aparecem e no meio fica "Sem foto do carro. Escolha uma em Refazer o assistente".
- **Foto**: a mesma `photo` do perfil. Se o arquivo importado tem transparência de verdade, o importador guarda PNG em vez de JPEG e a tela mostra sem moldura; senão, num cartão arredondado.
- **Marcação** (passo novo "Marcar na foto", depois de "Foto"): a foto grande, um pedido por vez ("Toque no farol", "…na porta do motorista"…), cada um com "Não aparece" e "Desfazer". Pulável inteiro (o passo já tem "Pular"). O toque é convertido para a área real da imagem (a foto é mostrada ajustada à caixa, com bordas).
- **Porta sem marca**: o balão sobe para uma posição padrão ao longo do topo da foto, para nunca sumir com a porta aberta. Farol sem marca: brilho some (sem chute); o resto continua.
- **Escala**: três −/+ no passo "Tanque, motor e dados" (giro máximo, faixa vermelha a partir de, velocidade máxima). Ticks do velocímetro de 20 em 20 até 200 e de 40 em 40 acima.
- **Título** da tela = nome do perfil (em maiúsculas).
- **Brilho dos faróis** do genérico: tamanho padrão em fração da largura (farol 2,0%, milha 1,4%, seta 1,2%), mesma intensidade `CarPhoto.TUNING` do Fox.

## O que fica para quem constrói

Detalhes de desenho do passo de marcação (cores do alvo, texto dos pedidos), ordem exata dos pedidos, e a leitura dos rótulos do velocímetro acima de 200.

## Como saberemos

Fox: tela do carro igual à 2.0.0 (mesma ordem e posições, testado com a prévia `CarPreviewActivity`). Cliente de teste com foto de celular: marcar 4 pontos, abrir o Painel › carro, ver portas e faróis no lugar certo com a prévia de debug. **Não testado no carro** até o dono instalar.
