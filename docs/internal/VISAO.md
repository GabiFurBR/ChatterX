# Visão do ChatterX

Este é o ponto de partida para continuar o projeto em qualquer sessão. A direção foi aprovada em 23/12/2026. As ideias podem mudar quando a gente descobrir algo novo: nesse caso, atualize este arquivo e anote o motivo em [Decisões](#decisões).

| Versão | Nome | Situação |
|---|---|---|
| 1.0.0 | O HuskChat de volta | Publicada no GitHub em 17/12/2026 |
| 1.0.1 | Casa em ordem | Pronta e testada em 23/12/2026, falta publicar: [desenho](1.0.1-desenho.md), [plano](1.0.1-plano.md) e [decisões](1.0.1-decisoes.md) |
| 1.1.0 | Cara própria | Ainda sem desenho |
| 1.2.0 | Conversa | Ainda sem desenho |
| 1.3.0 | Rede | Ainda sem desenho |
| 1.4.0 | Equipe | Ainda sem desenho |
| 2.0.0 | Aberto | Ainda sem desenho |

## A promessa

Instalar, entrar no servidor e já ter um chat agradável, na língua de cada pessoa, sem abrir nenhum arquivo.

O ChatterX é o plugin que deixa o chat bom no primeiro minuto e não dá trabalho depois. Isso vale para um servidor de amigos e para uma rede grande.

**O caminho escolhido:** vir pronto e bem cuidado. Poucas funções, escolhidas e bem acabadas, nenhuma mensagem perdida, funcionando no dia em que sai uma versão nova do jogo.

**Os caminhos recusados:**
- *Fazer de tudo* (placar, lista de jogadores, jogos no chat): já existe quem faça de graça, e as avaliações reclamam de plugin inchado.
- *Ficar pequeno* (só acompanhar as versões do jogo): ninguém teria motivo para trocar de plugin.

## Identidade

"Chatter" é tagarelar, e o Minecraft tem um bicho tagarela: o papagaio, que imita os mobs por perto. O HuskChat pegou o nome do Husk; o ChatterX fica com o papagaio. O X é o do Raio-X, a ferramenta que explica o caminho de cada mensagem.

O papagaio existe em cinco cores no jogo. Cada uma vira um tema pronto, com um jeito próprio de mostrar o nome, o canal e a mensagem:

| Tema | Para quem | O que aparece | Global | Local | Equipe | Privado | Nome |
|---|---|---|---|---|---|---|---|
| Arara-vermelha | Festa | barra na cor do canal, cabeça, nome `»` mensagem | `#ffd24a` | `#7fd4ff` | `#ff8574` | `#ff9ed2` | `#ffe9a8` |
| Arara-azul | Rede | canal por extenso, cabeça, nome `:` mensagem | `#9db8ff` | `#8fe3d4` | `#ffd24a` | `#d7b7ff` | `#ffffff` |
| Maritaca | Survival entre amigos | cabeça, nome `›` mensagem; o canal só aparece fora do global | `#a6ea8c` | `#ffd98a` | `#ff9b7f` | `#ffb7c9` | `#a6ea8c` |
| Canindé | Minigame | canal e nome em letras fortes, para ler de relance | `#ffcf33` | `#58c4ff` | `#ff8f5a` | `#ff9ed2` | `#58c4ff` |
| Papagaio-cinzento | Discreto | só nome e mensagem; a cor aparece quando importa | `#c6cfd5` | `#c6cfd5` | `#ff7f86` | `#ff7f86` | `#aab4bb` |

O mascote e os desenhos são feitos do zero. Nada da Mojang entra na marca.

### Como ele fala

Diz o que aconteceu e o que dá para fazer, em uma linha.

| Quando | Na 1.0.0 | Na proposta |
|---|---|---|
| Muita maiúscula | Please watch your caps in chat. | A mensagem sai em minúsculas, sem bronca. |
| Link que não pode | You cannot advertise or post links in chat. | Esse link não pode aqui. [Editar mensagem] |
| Rápido demais | Please wait! You are sending messages too quickly. | Espera 2 s. Seu texto está guardado. [Enviar] |
| A pessoa saiu | You can't message yourself! | Duda saiu há 10 min. Vai ler quando voltar. |

## As regras que decidem o que entra

1. **Bonito antes de configurar.** Arquivo de configuração é para quem quer ir além.
2. **Nada se perde.** Ou a mensagem sai, ou volta com o motivo.
3. **Poucas opções.** Cada opção nova precisa provar que merece existir.
4. **Boa convivência.** Punição, placar e Discord ficam com os plugins que já cuidam disso.
5. **Em dia com o jogo.** Um robô testa toda noite, antes que alguém reclame.
6. **Tudo grátis.**

**Fora do projeto:** placar, lista de jogadores, mensagem da lista de servidores, sistema de banimento, jogos no chat, voz e moderação por IA ligada de fábrica.

## Versões

A numeração é maior.média.correção. Uma versão x.y.Z só tem correções.

### 1.0.1, casa em ordem
Só correções, cada uma com um teste que falha antes e passa depois.
- Acentos e todos os alfabetos liberados; maiúsculas e repetição sem exagero.
- Convite no meio da frase, emojis, espião e reload funcionando.
- Falhas de segurança fechadas e `/msg` sem travar.

### 1.1.0, cara própria
- Os cinco temas, com prévia dentro do jogo, nomes e links clicáveis, e cabeças na 1.21.9+.
- Mensagem barrada que volta para editar.
- Avisos do `/broadcast` com botões. Hoje aceitam cores, estilos e endereços clicáveis, mas não um texto que vira link.
- `/chatterx xray` (o Raio-X): mostra por onde a mensagem passou e o que cada regra decidiu.
- `/chatterx doctor`: confere o servidor e diz o que está certo, o que atrapalha e como resolver.
- Português, inglês e chinês de verdade, cada pessoa lendo na sua língua.
- Um caminho só para toda mensagem (veja [Por dentro](#por-dentro)).
- MiniMessage no lugar do MineDown, com conversão automática da configuração do HuskChat, do EssentialsX Chat e do LPC, guardando uma cópia da antiga.
- Robô da noite: baixa o Paper e o Velocity mais novos, entra com jogadores de teste, conversa e publica uma tabela com versão, data e resultado.
- API pequena e estável, para plugins de clã e de grupo criarem os próprios canais. bStats de volta.
- Mascote, README, wiki e galeria novos.

### 1.2.0, conversa
- `/chat`: painel em que cada pessoa arruma o próprio chat. Janela do jogo na 1.21.6+, texto clicável nas antigas e formulário para quem entra do Bedrock pelo Geyser.
- Ignorar alguém, silenciar um canal, desligar o privado.
- Menções com som, só para quem foi chamado.
- Recados para quem está fora e o resumo do que a pessoa perdeu.
- Mostrar item: `[mão]` vira o item, com os encantamentos ao passar o mouse.

### 1.3.0, rede
O mesmo arquivo no servidor e no proxy: o ChatterX percebe sozinho onde está. Na rede, ele cuida do chat no proxy e, dentro de cada servidor, vira ajudante para o que o proxy não alcança.
- Plugins que pedem texto no chat voltam a funcionar em rede, como loja e casa.
- Contas originais usam `/me` e os canais que vão ao servidor sem perder a assinatura (veja [Mensagens assinadas em rede](#mensagens-assinadas-em-rede)). Dá para antecipar uma parte.
- Quem está invisível fica invisível também no chat e nas sugestões de nome.
- PlaceholderAPI sem instalar uma ponte separada.
- Falar por distância.
- DiscordSRV e redes com mais de um proxy (MySQL e Redis como opção).

### 1.4.0, equipe
- Denúncia com a conversa junto: quem denuncia clica no nome, e a equipe recebe as últimas mensagens sem pedir print.
- Ações no clique. O silêncio é aplicado pelo plugin de punição que o servidor já usa (LiteBans e outros).
- Modo lento, limpar o chat e histórico com prazo para apagar.

### 2.0.0, aberto
- Estúdio no navegador: desenhar o tema vendo o resultado e levar para o servidor com um código curto.
- Galeria de temas da comunidade e complementos feitos por outras pessoas.
- Despedida do Java 17 e das versões antes da 1.21.

### Sem lugar ainda
- Desfazer o que acabou de mandar. Depende de protótipo.

## Por dentro

**Na 1.0.0:** o chat normal passa pelos outros plugins, pelos filtros e pelo envio. `/g`, `/l` e `/msg` pulam os outros plugins.

**Na proposta:** tudo que entra → regras → aparência → entrega em ordem → resultado, com o motivo.

- É o motivo no fim do caminho que alimenta o Raio-X, a mensagem que volta para editar e os testes.
- A aparência é montada uma vez por tema e idioma, e não uma vez por pessoa. A 1.0.1 já monta cada mensagem uma vez só: com mil pessoas online, o custo caiu de 17 ms para menos de 1 ms (medido em 23/12/2026, as duas versões nas mesmas condições).
- Disco só quando algo muda, sem segurar o jogo.

## O que a gente questiona

| Herdado do HuskChat | O que muda |
|---|---|
| Só letras do inglês, ligado de fábrica | Desligado já na 1.0.1 |
| Cancelar o chat e reenviar tudo | No Paper, usar o evento novo do chat, que deixa os outros plugins verem a conversa |
| MineDown para colorir | MiniMessage, que virou o padrão do Paper e do Velocity, com conversão automática |
| Filtro de palavrão feito em Python | Sai. Entra uma lista simples, em várias línguas |
| Tudo por arquivo e reinício | O tema se escolhe dentro do jogo; o arquivo continua para quem gosta |
| "Proxy ou servidor, não os dois" | O mesmo arquivo percebe onde está (1.3.0) |

Suporte desde a 1.17.1: da 1.17 à 1.19 são cerca de 1,4% dos servidores. Fica enquanto não custar nada, as novidades são feitas para a 1.21+ e as antigas se aposentam na 2.0.

## Limites do jogo já conferidos

- Cabeças e sprites no chat: 1.21.9 ou mais nova.
- Janelas (dialogs): 1.21.6 ou mais nova no jogo; API no Paper a partir da 1.21.7.
- O Velocity não oferece janelas para plugins e descarta o `show_dialog` embutido no texto. `/chat` em rede precisa de protótipo antes de virar promessa.
- Paper e Velocity trazem a própria biblioteca de texto (Adventure), e a deles vale mais que a do nosso JAR. Uma biblioteca nossa feita para a mais nova não funciona na antiga, e o servidor não avisa: as mensagens somem. Spigot, BungeeCord e Waterfall usam a que vai no JAR. Versões lidas nos arquivos publicados pelo Paper:

| Paper | Adventure | Velocity | Adventure |
|---|---|---|---|
| 1.17.1 | 4.9.3 | 3.1.1 | 4.9.3 |
| 1.18.2 | 4.11.0 | 3.1.2 | 4.12.0 |
| 1.19.4 | 4.13.1 | 3.2.0 | 4.14.0 |
| 1.20.1 | 4.14.0 | 3.3.0 | 4.17.0 |
| 1.20.4 | 4.16.0 | 3.4.0 e 3.5.0 | 4.26.1 |
| 1.20.6 e 1.21.1 | 4.17.0 | 4.0.0 e 4.1.0 | 5.2.0 |
| 1.21.4 | 4.20.0 | | |
| 1.21.5 | 4.21.0 | | |
| 1.21.6 e 1.21.7 | 4.23.0 | | |
| 1.21.8 | 4.24.0 | | |
| 1.21.9 e 1.21.10 | 4.25.0 | | |
| 1.21.11 | 4.26.1 | | |
| 26.x | 5.x | | |

- Testado em servidor de verdade na 1.0.1: Paper 1.21.11 e 26.2; Purpur 1.21.3, 1.21.8, 1.21.11 e 26.3; Spigot, CraftBukkit e Folia 1.21.11; Velocity 4.1.0; BungeeCord e Waterfall 26.1, também com o proxy no Java 17; com LuckPerms, PlaceholderAPI e EssentialsX.
- Ainda sem teste em servidor de verdade: Minecraft 1.17.1 a 1.21.1 (só os testes automáticos, com a biblioteca de texto da 1.17.1), Velocity 3.3.0 e mais novos que o 4.1.0, Discord, Spicord, BungeePerms, PAPIProxyBridge, SignedVelocity, AdvancedBan, LibertyBans, LiteBans, Bedrock pelo Geyser e contas originais de verdade (as de teste assinam com chave própria).

### Mensagens assinadas em rede

Conferido em 23/12/2026 com os roteiros `s10`, `s15` e `s16` da bancada: Velocity 4.1.0, BungeeCord e Waterfall 26.1, com Paper 1.21.11 atrás.

A conta original (1.19.1 ou mais nova) manda uma chave ao entrar. Dali em diante, cada mensagem e cada comando do jogo com texto livre, como `/me`, leva uma assinatura com número de ordem e a contagem das mensagens assinadas que a pessoa viu. O que fica no proxy não chega ao servidor, e ele perde a ordem e a contagem.

| Depois de falar num canal da rede | 1.0.0 | 1.0.1 |
|---|---|---|
| Canal `PASSTHROUGH` ou `/me` | recusado até reconectar | igual |
| O mesmo, tendo visto mensagens assinadas, no Velocity | desconectado | recusado até reconectar |
| O mesmo, no BungeeCord e no Waterfall | desconectado | igual |
| Canais da rede, `/g oi` e `/msg` | funciona | funciona |
| Servidor único | funciona | funciona |

- O Velocity ainda derruba quem tem uma mensagem assinada segurada ou trocada por um plugin. O ChatterX lê a mensagem antes dele e evita isso, por isso depende de classes internas: conferir a cada versão nova do Velocity.
- O BungeeCord e o Waterfall repassam os bytes originais: mudar o pacote já lido não muda o que chega ao servidor.
- Consertar só a contagem não resolve, porque a ordem continua quebrada. Há dois caminhos:
  1. **O proxy não repassa a chave.** O servidor trata tudo como não assinado e nada disso acontece. Só serve com `enforce-secure-profile=false` no servidor, que avisa o jogo disso na entrada. Em troca, ninguém consegue mais denunciar à Mojang o que foi escrito nesses canais, então precisa ser escolha do dono.
  2. **O ajudante dentro do servidor** (1.3.0) recebe a mensagem assinada e a esconde, como faz o [SignedVelocity](https://github.com/4drian3d/SignedVelocity). Mantém as assinaturas.
- Enquanto isso, o `/chatterx doctor` (1.1.0) deve avisar quem mistura os dois tipos de canal numa rede com contas originais.
- Quando for corrigido, as linhas `LIMITE` do `s15` e do `s16` falham. Aí é hora de tirar o aviso das páginas Setup, Channels e Backend Chat Entry.

## De onde veio cada ideia

Números de 22/12/2026.

- **Quem ainda roda o HuskChat:** 54 redes ([Velocity](https://bstats.org/plugin/velocity/HuskChat/14187) 50, [Bungee](https://bstats.org/plugin/bungeecord/HuskChat/11882) 4). São as primeiras que podem migrar.
- **Servidores em geral:** cerca de 90% na 1.21 ou mais nova e 75% em Paper ([bStats](https://bstats.org/global/bukkit)).
- **Downloads no Modrinth:** [EssentialsX Chat](https://modrinth.com/plugin/essentialsx-chat-module) 248.825, [InteractiveChat](https://modrinth.com/plugin/interactivechat) 107.462, [LPC MiniMessage](https://modrinth.com/plugin/lpc-chat) 97.196, [ChatManager](https://modrinth.com/plugin/chatmanager) 46.528, [FlectonePulse](https://modrinth.com/plugin/flectonepulse) 37.495, [Carbon](https://modrinth.com/plugin/carbon) 37.270, [LPC](https://modrinth.com/plugin/lpc-free) 35.783, [TChat](https://modrinth.com/plugin/tchat) 32.397, [Strings](https://modrinth.com/plugin/strings) 14.733, [HuskChat](https://modrinth.com/plugin/huskchat) 11.999. Quem cuida só da aparência lidera.
- **Do que as pessoas reclamam:** 118 avaliações de 1 a 3 estrelas em 10 plugins de chat no Spigot, contadas por palavras-chave (aproximado): 38% parou de funcionar em versão nova ou foi abandonado, 10% falta de suporte, 8% inchado ou difícil, 7% lentidão, 5% cobra pelo básico.
- **O que não encontrei em nenhum outro** (li cerca de 20 páginas, pode existir): tema pronto com prévia no jogo, mensagem barrada que volta para editar, resumo do que a pessoa perdeu, desfazer.
- **Pedidos abertos no HuskChat:**

| Pedido | Issues | Versão aqui |
|---|---|---|
| Plugins que pedem texto no chat | [#83](https://github.com/WiIIiam278/HuskChat/issues/83), [#102](https://github.com/WiIIiam278/HuskChat/issues/102), [#130](https://github.com/WiIIiam278/HuskChat/issues/130), [#229](https://github.com/WiIIiam278/HuskChat/issues/229), [#248](https://github.com/WiIIiam278/HuskChat/issues/248) | 1.3.0 |
| MiniMessage | [#230](https://github.com/WiIIiam278/HuskChat/issues/230), [#238](https://github.com/WiIIiam278/HuskChat/issues/238) | 1.1.0 |
| Formato por grupo | [#116](https://github.com/WiIIiam278/HuskChat/issues/116), [#128](https://github.com/WiIIiam278/HuskChat/issues/128) | 1.1.0 |
| Avisos de configuração errada | [#142](https://github.com/WiIIiam278/HuskChat/issues/142) | 1.1.0 (`doctor`) |
| `!` para falar no global | [#20](https://github.com/WiIIiam278/HuskChat/issues/20) | 1.2.0 |
| `/ignore` | [#108](https://github.com/WiIIiam278/HuskChat/issues/108), [#154](https://github.com/WiIIiam278/HuskChat/issues/154) | 1.2.0 |
| Menções | [#76](https://github.com/WiIIiam278/HuskChat/issues/76) | 1.2.0 |
| Desligar o privado | [#150](https://github.com/WiIIiam278/HuskChat/issues/150) | 1.2.0 |
| Silenciar canais | [#163](https://github.com/WiIIiam278/HuskChat/issues/163) | 1.2.0 |
| Mostrar item | [#136](https://github.com/WiIIiam278/HuskChat/issues/136) | 1.2.0 |
| Vanish | [#187](https://github.com/WiIIiam278/HuskChat/issues/187) | 1.3.0 |
| Falar por distância | [#35](https://github.com/WiIIiam278/HuskChat/issues/35) | 1.3.0 |
| Discord | [#189](https://github.com/WiIIiam278/HuskChat/issues/189), [#217](https://github.com/WiIIiam278/HuskChat/issues/217), [#221](https://github.com/WiIIiam278/HuskChat/issues/221) | 1.3.0 |
| Limpar o chat | [#64](https://github.com/WiIIiam278/HuskChat/issues/64) | 1.4.0 |
| LiteBans ignorado | [#161](https://github.com/WiIIiam278/HuskChat/issues/161) | 1.0.1 em parte, 1.4.0 completo |
| Apagar mensagem | [#77](https://github.com/WiIIiam278/HuskChat/issues/77) | depende de protótipo |

## Como saber se deu certo

1. Passar das 54 redes que o HuskChat ainda tem, contadas no bStats.
2. Nenhuma avaliação reclamando de versão nova.

## Decisões

- **17/12/2026.** O ChatterX nasce como fork do HuskChat (William278, Apache-2.0). O crédito ao projeto original é obrigatório e fica no `NOTICE`, no README e nos arquivos.
- **23/12/2026.** Visão aprovada: papagaio, temas, Raio-X e mensagem barrada que volta. Começar pela 1.0.1.
- **23/12/2026.** O nome continua ChatterX por enquanto. Vale saber que existe outro ChatterX, parado desde agosto de 2024, no Hangar e no Spigot, e um CoreChatX no Modrinth.
- **23/12/2026.** Há liberdade para reconsiderar qualquer ideia daqui durante o desenvolvimento.
- **23/12/2026.** O JAR leva duas versões do MineDown: a 1.7.6 e a 1.7.3, que era a do HuskChat e só entra em servidores com Adventure antigo. Sem isso, a 1.0.0 não mostra mensagem nenhuma no Paper até a 1.21.5. Os testes de `common` rodam com o Adventure de fábrica, com o do Paper 1.17.1 e com o do Paper 26.3. Antes de trocar para MiniMessage na 1.1.0, conferir qual versão dele cada servidor traz, porque o problema é o mesmo.
- **23/12/2026.** Contas originais em rede: a 1.0.1 só documenta o limite. A correção muda o que o jogo assina, então fica para um desenho próprio (veja [Mensagens assinadas em rede](#mensagens-assinadas-em-rede)).
