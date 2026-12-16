# Teste no emulador (instalação limpa, 2.0.0)

Erros e observações do dono, em ordem. Marcar `[x]` quando corrigido.

- [x] 1. Assistente de primeira abertura mostrava a foto do carro do dono ao fundo. Sem perfil (ou sem foto) agora vale um fundo genérico; só o perfil Fox migrado usa a foto embutida.

## Passada completa com um carro de teste (nome "Carro de teste", foto de celular do Fox, só para testar o fluxo)

Funcionou: nome → foto pelo seletor do Android (entrou de pé) → paleta tirada da foto → tanque/motor/dados → adaptador → permissões → Concluir. A foto virou o fundo das Boas-vindas e da Home.

Observações (a decidir, não confirmadas como erro):
- [ ] 2. Passo 4 (Tanque, motor e dados) abre com os valores do Fox: 50 L, 1,0 L, flex e **CAN Raise**. Para outro carro, o CAN Raise só serve se a central tiver o protocolo PQ da VW; o padrão mais seguro para um cliente novo talvez seja "só OBD".
- [ ] 3. Passo 4: o valor ("50 L", "1.0 L") fica desalinhado na vertical com os botões − e +, e usa ponto decimal em vez de vírgula.
- [ ] 4. Passo 3 (paleta): a foto de teste era do painel por dentro, então saiu um cinza-azulado; não há prévia de como a cor fica na Home antes de concluir.
