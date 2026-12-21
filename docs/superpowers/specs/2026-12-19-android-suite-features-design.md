# Features da suíte Android

Data: 2026-12-19

## Objetivo

Completar os quatro apps standalone da suíte: calculadora básica e científica, relógio com alarme, cronômetro e timer, notas persistentes e calendário com grade mensal e feriados nacionais da Brasil API.

## Decisões fechadas

- Persistência e domínio ficam dentro de cada app. Não há módulo `:core:data`.
- Calendário mostra só a grade do mês, a navegação entre meses e os feriados. Sem eventos.
- Feriados vêm de `GET https://brasilapi.com.br/api/feriados/v1/{ano}` e ficam em cache local por ano.
- Calculadora científica inclui porcentagem, sinal, parênteses, potência, raiz, sen, cos, tan, log, ln, π e fatorial, além das quatro operações.
- Alarme toca com notificação e som mesmo com o app fechado.
- Notas só precisam criar, editar, listar e apagar várias notas.
- UI em português do Brasil. Tema continua `SuiteTheme`.

## Arquitetura

Os módulos continuam `:core:design`, `:apps:calendar`, `:apps:clock`, `:apps:calculator` e `:apps:notes`. Cada app segue dono do próprio estado.

| App | Estado | Rede |
| --- | --- | --- |
| Calculadora | Motor de expressão em memória | Não |
| Relógio | Room para alarmes. Cronômetro e timer no processo, com estado salvo se o processo morrer durante uma execução | Não |
| Notas | Room | Não |
| Calendário | Grade calculada no aparelho. Cache de feriados em arquivo local por ano | Sim, só para buscar feriados do ano visível |

`:core:design` continua só com o tema.

## Calculadora

Tela única com display e teclado. Um controle alterna básico e científico.

Modo básico: dígitos, `+`, `-`, `×`, `÷`, vírgula decimal, limpar, apagar e igual.

Modo científico acrescenta porcentagem, troca de sinal, parênteses, potência, raiz quadrada, sen, cos, tan, log, ln, π e fatorial.

O motor avalia a expressão inteira ao tocar em igual. Trigonometria usa graus. Divisão por zero, fatorial de negativo ou de não inteiro, e expressão inválida mostram `Erro` no display. Limpar volta ao estado inicial.

A lógica do motor fica em Kotlin puro, sem Android, para teste unitário.

## Relógio

Barra inferior com três destinos: Alarme, Cronômetro e Timer.

### Alarme

Lista os alarmes salvos. Cada item mostra horário, interruptor e permite apagar. Um FAB abre a criação com seletor de horário.

Alarmes ficam no Room. Ao criar, ligar, desligar ou apagar, o app agenda ou cancela o `AlarmManager` com `setExactAndAllowWhileIdle`. No disparo, um receiver mostra notificação com som e reagenda o alarme para o dia seguinte se ele continuar ligado.

Permissões: `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM` e `USE_EXACT_ALARM` quando o sistema exigir. `RECEIVE_BOOT_COMPLETED` para reagendar depois de reiniciar. Se a permissão de alarme exato ou de notificação for negada, a lista continua editável e um aviso explica que o alarme não vai tocar.

### Cronômetro

Mostra o tempo decorrido. Ações: iniciar, pausar, continuar, zerar e marcar volta. Voltas aparecem em lista, da mais recente para a mais antiga. O tempo usa `elapsedRealtime`, não o relógio de parede.

### Timer

O usuário define horas, minutos e segundos. Ações: iniciar, pausar, continuar e cancelar. Ao chegar a zero, o app mostra notificação com som. O tempo restante usa `elapsedRealtime`.

## Notas

Lista com título e um trecho do corpo, da nota alterada mais recentemente para a mais antiga. FAB cria nota. Toque abre o editor com título e corpo. A nota é salva ao sair do editor. Nota vazia, sem título e sem corpo, não é gravada. Exclusão fica no editor, com confirmação.

Persistência em Room. Sem pastas, busca, anexos ou sincronização.

## Calendário

Grade do mês com domingo como primeiro dia da semana, no padrão brasileiro de calendário civil. Cabeçalho com mês e ano, setas para o mês anterior e o próximo. O dia de hoje fica destacado. Dias de outro mês aparecem esmaecidos.

Ao abrir um mês, o app pede os feriados daquele ano se ainda não houver cache. A resposta é uma lista de objetos com `date`, `name`, `type` e `fullName`. O app usa `date` no formato `yyyy-MM-dd` e `name`.

Dia com feriado recebe marca visual. Toque no dia mostra o nome do feriado. Dia sem feriado não abre editor.

Sem rede e com cache do ano, a grade usa o cache. Sem rede e sem cache, a grade abre e um aviso diz que os feriados não carregaram. Falha HTTP também mostra esse aviso e mantém a grade.

O cache é um arquivo por ano no armazenamento interno do app. Não há feriados estaduais ou municipais.

## Testes

- Calculadora: operações básicas, precedência, parênteses, funções científicas, graus e os casos de erro.
- Calendário: quantidade de células da grade, posição do dia 1, troca de mês e leitura do JSON de feriado.
- Relógio e notas: testes unitários da ordenação e das regras de gravação. Alarme em segundo plano é verificado no emulador quando ele estiver disponível.

## Critério de pronto

- Os quatro APKs compilam.
- Calculadora resolve contas básicas e científicas e mostra `Erro` nos casos inválidos.
- Relógio cria alarme persistente, cronometra com voltas e dispara o timer.
- Notas cria, edita, lista e apaga notas depois de reabrir o app.
- Calendário navega entre meses e mostra feriados com rede ou com cache.
- A UI visível permanece em português do Brasil.

## Fora de escopo

Eventos de calendário, feriados estaduais, widgets, sincronização, pastas de notas, histórico da calculadora, soneca configurável e publicação na Play.
