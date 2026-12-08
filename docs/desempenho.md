# Desafio 3: Teste de Desempenho

Avaliação do `GET /appointments/availability` (RF05) com k6, em dois níveis de carga: 10 e 30 usuários
virtuais simultâneos, cada experimento durante 1 minuto.

## 1. Endpoint escolhido e por quê

`GET /appointments/availability?serviceId={id}&date={data}` devolve os horários livres de um serviço em
um dia. Escolhemos esse endpoint, e não o `GET /services`, porque ele faz trabalho de verdade em cada
requisição:

1. busca o serviço no banco (`services.findById`);
2. busca os agendamentos ativos que cruzam o expediente do dia (consulta por `status`, `start_time` e
   `end_time`, apoiada pelo índice `idx_appointments_status_start`);
3. gera os inícios possíveis de 30 em 30 minutos e descarta os que conflitam com algum agendamento,
   considerando a duração do serviço (RN04).

Cada requisição faz duas consultas ao banco e um cálculo em memória, por isso o endpoint mostra melhor o
efeito da carga no banco, no pool de conexões e na CPU.

## 2. Script e massa de dados

O script é o [`performance/scripts/availability.js`](../performance/scripts/availability.js).

| Parte | O que faz |
|---|---|
| `options` | Lê `VUS` (padrão 10), `DURATION` (padrão `1m`) e `BASE_URL` (padrão `http://localhost:8080`) |
| `setup()` | Confere que o banco está vazio e cria a massa de dados pela própria API: 80 agendamentos, 4 por dia em 20 dias úteis de março de 2027 |
| `default` | Consulta a disponibilidade do dia `2027-03-10`, alternando entre os serviços 1, 2, 3 e 4, e confere status 200 e a lista de horários |
| `thresholds` | Não são metas. Só fazem o k6 mostrar no resumo as métricas do endpoint testado, separadas das 81 requisições do `setup()` |

Os 4 agendamentos de cada dia ocupam 4 horas (09:00, 11:00, 13:00 e 16:00, com durações de 30 a 90
minutos). Por isso a resposta do dia consultado é uma agenda parcialmente ocupada, e não vazia nem
cheia.

Os usuários virtuais **não têm pausa** entre as requisições (sem `sleep`). Cada um dispara a próxima
assim que recebe a resposta anterior. O teste mede, então, a capacidade máxima de atendimento com 10 e
com 30 clientes simultâneos, e não um tráfego realista de pessoas navegando.

## 3. Ambiente e condições

| Item | Valor |
|---|---|
| Máquina | Notebook Intel Core i5-1235U (10 núcleos, 12 threads), 16 GB de RAM, Windows 11 |
| Aplicação | Docker Compose do repositório: Spring Boot 3.5 (Java 21) e PostgreSQL 16, configurações padrão (Tomcat com 200 threads, Hikari com 10 conexões) |
| Gerador de carga | k6 v2.2.0, rodando na mesma máquina, fora do Docker |
| Data | 08/12/2026 |

As duas execuções foram feitas nas mesmas condições:

1. `docker compose down -v` e `docker compose up -d`: banco zerado e aplicação recém-iniciada (JVM fria
   nos dois casos);
2. espera até o `GET /services` responder;
3. `k6 run`, com o `setup()` criando a mesma massa de dados;
4. mesmo endpoint, mesmo dia consultado e mesma alternância de serviços.

Comandos usados, na raiz do repositório:

```bash
# Experimento A
docker compose down -v && docker compose up -d
cd performance
k6 run -e VUS=10 -e DURATION=1m --summary-export=results/experimento-a.json scripts/availability.js
cd ..

# Experimento B
docker compose down -v && docker compose up -d
cd performance
k6 run -e VUS=30 -e DURATION=1m --summary-export=results/experimento-b.json scripts/availability.js
```

## 4. Resultados

Valores só das requisições ao `GET /appointments/availability` (sem o `setup()`).

| Métrica | A (10 VUs) | B (30 VUs) | Variação de A para B |
|---|---:|---:|---:|
| Requisições atendidas | 61.325 | 82.230 | +34% |
| **Tempo médio de resposta** | **9,42 ms** | **21,52 ms** | **+128% (2,3×)** |
| Mediana | 6,91 ms | 17,00 ms | +146% |
| p90 | 17,71 ms | 40,31 ms | +128% |
| **p95** | **23,46 ms** | **51,53 ms** | **+120% (2,2×)** |
| p99 | 41,50 ms | 78,89 ms | +90% |
| Máximo | 128,30 ms | 198,09 ms | +54% |
| **Requisições por segundo (k6)** | **983,6 req/s** | **1.280,5 req/s** | **+30%** |
| Requisições por segundo (contagem ÷ 60 s) | 1.022 req/s | 1.370 req/s | +34% |
| **Taxa de erros** | **0,00%** (0 de 61.325) | **0,00%** (0 de 82.230) | sem mudança |
| Checks aprovados | 100% | 100% | sem mudança |

O RPS do k6 divide a contagem pelo tempo total da execução, incluindo os 2 a 4 segundos do `setup()`.
Por isso ele fica um pouco abaixo da contagem dividida por 60 segundos. As duas formas apontam a mesma
variação.

```
Tempo médio (ms)   A ████▋                       9,42
                   B ██████████▊                21,52
p95 (ms)           A ███████████▋               23,46
                   B █████████████████████████▊ 51,53
RPS                A ███████████████████▋        984
                   B █████████████████████████▋ 1281
```

Evidências:

| Arquivo | Conteúdo |
|---|---|
| [`docs/evidencias/desempenho/k6-experimento-a.log`](evidencias/desempenho/k6-experimento-a.log) | Saída completa do k6 no experimento A, com o progresso segundo a segundo e o resumo |
| [`docs/evidencias/desempenho/k6-experimento-b.log`](evidencias/desempenho/k6-experimento-b.log) | O mesmo para o experimento B |
| [`performance/results/experimento-a.json`](../performance/results/experimento-a.json) | Resumo exportado pelo k6 (`--summary-export`), experimento A |
| [`performance/results/experimento-b.json`](../performance/results/experimento-b.json) | O mesmo para o experimento B |

## 5. Análise

### O tempo de resposta aumentou

Com o triplo de usuários, o tempo médio passou de 9,4 ms para 21,5 ms e o p95 de 23,5 ms para 51,5 ms:
os dois ficaram cerca de 2,2 vezes maiores. Mesmo assim, 95% das respostas de B saíram em menos de 52 ms,
e a mais lenta levou 198 ms.

### A vazão não acompanhou o número de usuários

Os usuários triplicaram (+200%), mas as requisições por segundo subiram só cerca de 30%. É o sinal
clássico de **saturação**: a partir de certo ponto, mais clientes simultâneos não geram mais
atendimentos, só mais fila. A Lei de Little confirma isso. Sem pausa entre requisições, o tempo médio
deve ficar perto de usuários ÷ vazão:

| | Usuários ÷ vazão | Tempo médio medido |
|---|---:|---:|
| A | 10 ÷ 983,6 = 10,2 ms | 9,4 ms |
| B | 30 ÷ 1.280,5 = 23,4 ms | 21,5 ms |

Os valores batem (a diferença é o tempo do próprio k6 entre uma requisição e a próxima). O aumento do
tempo de resposta em B é, quase todo, **tempo de espera** por um recurso ocupado, e não um processamento
mais lento de cada consulta.

### Não houve erros

A taxa de erros ficou em 0% nos dois experimentos, e todos os checks passaram (status 200 e lista de
horários presente). Na faixa testada, a aplicação degrada só no tempo de resposta, sem recusar
requisições, sem estourar o timeout de 5 s do pool de conexões e sem respostas 5xx.

### Limitações observadas

1. **Gargalo de concorrência.** Os prováveis limitadores, em ordem de suspeita:
   - **Pool de conexões do Hikari com 10 conexões (padrão).** Cada requisição usa uma conexão durante a
     transação `readOnly`. Com 30 usuários, até 20 requisições podem ficar esperando uma conexão livre;
     com 10 usuários, quase nunca. Isso explica bem a vazão estabilizada e o tempo que cresce com a fila.
   - **CPU compartilhada.** O k6, a aplicação e o PostgreSQL rodaram no mesmo notebook, disputando os
     mesmos núcleos. Parte da saturação pode vir do próprio gerador de carga.

   Os experimentos não separam essas duas causas. Para confirmar, seria preciso medir a espera por
   conexão (métrica `hikaricp.connections.pending`, via Actuator) e o uso de CPU de cada contêiner
   (`docker stats`) durante a carga, ou repetir B com um pool maior.

2. **Aquecimento da JVM.** O progresso do k6 mostra a vazão subindo ao longo da execução: no A, cerca de
   500 a 700 req/s nos primeiros 30 s e acima de 1.000 req/s depois. É o JIT do Java otimizando o código
   já em uso. Os dois experimentos partiram da JVM fria, então a comparação é justa, mas a média de 1
   minuto subestima a vazão de uma aplicação já aquecida.

3. **Massa de dados pequena.** Com 80 agendamentos, a consulta de conflitos é barata. O índice
   `(status, start_time)` existe, mas o efeito do crescimento da tabela não foi testado.

4. **Carga sem pausa.** Usuários reais leem a tela entre as requisições. Os números medem o limite de
   capacidade, e não o tempo que um cliente real perceberia.

## 6. Propostas de melhoria

| # | Melhoria | Efeito esperado |
|---|---|---|
| 1 | Ajustar o `maximum-pool-size` do Hikari conforme a carga esperada (ex.: 20) e medir de novo com o Actuator | Menos espera por conexão quando há mais de 10 requisições simultâneas |
| 2 | Cache do catálogo de serviços (`@Cacheable` no `findById`), já que serviços quase não mudam | Uma consulta ao banco a menos por requisição |
| 3 | Buscar só os campos `start_time` e `end_time` dos agendamentos (projeção), em vez das entidades completas | Menos dados trafegados e menos trabalho do Hibernate |
| 4 | Índice que cubra também `end_time`: `(status, start_time, end_time)` | Consulta de conflitos resolvida só pelo índice quando a tabela crescer |
| 5 | Cache curto da disponibilidade por `(serviceId, data)`, invalidado ao criar ou cancelar um agendamento | Respostas repetidas sem ir ao banco (exige cuidado para não mostrar horário já ocupado) |
| 6 | Rodar o k6 em outra máquina e repetir com milhares de agendamentos e com pausa entre requisições | Medições sem disputa de CPU e mais próximas do uso real |
| 7 | Aquecer a aplicação antes de medir (alguns segundos de carga descartados) | Médias que representam a aplicação em regime |
