# Teste no emulador (instalação limpa, 2.0.0)

Erros e observações do dono, em ordem. Marcar `[x]` quando corrigido.

- [x] 1. Assistente de primeira abertura mostrava a foto do carro do dono ao fundo. Sem perfil (ou sem foto) agora vale um fundo genérico; só o perfil Fox migrado usa a foto embutida.

## Passada completa com um carro de teste (nome "Carro de teste", foto de celular do Fox, só para testar o fluxo)

Funcionou: nome → foto pelo seletor do Android (entrou de pé) → paleta tirada da foto → tanque/motor/dados → adaptador → permissões → Concluir. A foto virou o fundo das Boas-vindas e da Home.

Observações (a decidir, não confirmadas como erro):
- [ ] 2. Passo 4 (Tanque, motor e dados) abre com os valores do Fox: 50 L, 1,0 L, flex e **CAN Raise**. Para outro carro, o CAN Raise só serve se a central tiver o protocolo PQ da VW; o padrão mais seguro para um cliente novo talvez seja "só OBD".
- [ ] 3. Passo 4: o valor ("50 L", "1.0 L") fica desalinhado na vertical com os botões − e +, e usa ponto decimal em vez de vírgula.
- [ ] 4. Passo 3 (paleta): a foto de teste era do painel por dentro, então saiu um cinza-azulado; não há prévia de como a cor fica na Home antes de concluir.
- [ ] 5. Não há como editar o perfil existente (trocar só a foto, nome, tanque): Ajustes › Carro › Seu carro só tem "Refazer o assistente", que cria um perfil novo e ativo. Faltam editar, listar, trocar e apagar perfis.

## Passada pelas telas (perfil "Carro de teste", sem adaptador, emulador)

Sem problema: Home, Boas-vindas, Ajustes (modo seguro do AA ligado numa instalação limpa), Painel sem dados, OBD (abas Conexão, Sensores, Viagens e Falhas vazias com textos claros).

- [x] 6. (corrigido na 2.1.0: tela do carro genérica) **Tela do carro (`Screen.Car`) mostra o Fox** com perfil de outro carro: título "FOX", foto recortada do Fox e painel de instrumentos do Fox (tanque 50 L, escala 0–8). Já era limitação conhecida; para um cliente é um erro visível, porque o botão do carro no Painel abre o carro de outra pessoa. Opções: esconder o botão quando o perfil não é o Fox, ou fazer uma tela genérica.
- [ ] 7. Gaveta: o cabeçalho diz "0 apps instalados" mas a grade mostra 14 itens (VLC, NewPipe… e "NFSU2", "Jogos" de fato instalados no emulador). O número não bate com o que se vê.
- [ ] 8. Gaveta e Ajustes trazem itens específicos da central da Jancar (Música BT, EQ, Veículo, Teclas do volante) para qualquer cliente; num carro/central diferente eles não abrem nada útil. Só observação.
