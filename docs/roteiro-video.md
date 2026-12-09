# Roteiro do vídeo demonstrativo

Roteiro do vídeo do Trabalho Final. Segue as 5 seções exigidas pelo enunciado e a divisão combinada:
cada pessoa grava a própria parte e o P2 edita. Os [slides](../slides/README.md) entram como apoio entre
as telas reais.

> **Regra do enunciado:** o vídeo precisa mostrar **evidências reais** (Swagger, terminal, relatórios,
> k6) e **não pode ser só slides**.

## Visão geral

| # | Seção | Quem | Tempo | Slides | O enunciado pede |
|---|---|---|---|---|---|
| 1 | Apresentação do sistema | P1 | 2 a 3 min | 1 e 2 | Contexto, funcionalidades escolhidas e tecnologias |
| 2 | BDD | P3 | 2 a 3 min | 3 e 4 | Alguns cenários e a execução deles |
| 3 | Fault Injection | P4 | 2 a 3 min | 5 e 6 | Pontos de injeção, testes rodando e discussão dos resultados |
| 4 | Teste de Desempenho | P5 | 3 min | 7 e 8 | Execução dos experimentos, métricas e comparação A × B |
| 5 | Casos de teste e conclusão | P2 | 2 min | 9 e 10 | Aprendizados, limitações e melhorias propostas |

Total: **10 a 14 minutos**.

## Preparação antes de gravar

Cada pessoa, na própria máquina:

- [ ] `git pull` na `main`.
- [ ] Rodar `mvn test` uma vez na pasta `api`, para baixar as dependências e não esperar no vídeo.
- [ ] Docker aberto. Quem grava a parte 1 ou a parte 4 começa com o banco zerado:
      `docker compose down -v` e `docker compose up -d --build`.
- [ ] Slides rodando: `npm --prefix slides ci` e `npm --prefix slides run dev`, em
      <http://localhost:3030>. As notas de fala ficam em <http://localhost:3030/presenter/1>.
- [ ] Fonte do terminal e do editor com zoom de 125% a 150%.
- [ ] Notificações, e-mail e abas pessoais fechados.
- [ ] Gravar em 1080p (OBS Studio, ou a gravação de tela do Windows com `Win + Alt + R`).

> ⚠️ **A ordem importa.** O `setup()` do script k6 se recusa a rodar se o banco já tiver agendamentos, e
> cria a massa de dados em março de 2027, inclusive no dia 10/03 usado no Swagger. Quem fizer a
> demonstração no Swagger e o teste de carga na mesma máquina precisa rodar `docker compose down -v`
> entre as duas partes.

---

## 1. Apresentação do sistema (P1)

**Objetivo:** mostrar o que é o AgendaFácil, o que foi implementado e que a API funciona.

**Fala sugerida:** "O AgendaFácil é uma API REST para agendamento de serviços, como uma barbearia com
uma agenda única, das 08:00 às 18:00. Implementamos os cinco requisitos do catálogo e as sete regras de
negócio."

**Mostrar:**

1. **Slide 1** (capa) e **slide 2** (RFs, regras e tecnologias). Citar também as ferramentas de teste:
   Cucumber, Mockito e k6.
2. **Tela real:** o [documento de funcionalidades e regras](funcionalidades-e-regras.md), com a tabela
   de RN01 a RN07.
3. **Tela real:** o terminal com `docker compose up -d --build` (ou os contêineres já de pé) e o Swagger
   em <http://localhost:8080/swagger-ui.html>.
4. **No Swagger, ao vivo:**

   | Requisição | Resultado esperado | O que mostra |
   |---|---|---|
   | `GET /services` | Os 4 serviços: Corte de cabelo (30 min), Barba (30 min), Corte + Barba (60 min), Coloração (90 min) | RF01 |
   | `POST /appointments` com `serviceId: 3` e `startTime: "2027-03-10T14:00:00"` | **201** `CONFIRMED`, terminando às 15:00 | RF02, RN07 |
   | `POST /appointments` com `serviceId: 1` e `startTime: "2027-03-10T14:30:00"` | **409** `TIME_CONFLICT` | RN04: o conflito considera a duração |
   | `POST /appointments` com uma data passada | **422** `PAST_DATE` | RN03 |
   | `GET /appointments/availability?serviceId=1&date=2027-03-10` | 14:00 e 14:30 não aparecem | RF05 |
   | `PATCH /appointments/{id}/cancel` | **200** `CANCELLED` | RF04, RN05 |
   | `GET /appointments/availability` de novo | 14:00 volta a aparecer | RN06 |

   Exemplo de corpo do `POST`:

   ```json
   {
     "customerName": "Maria Silva",
     "customerContact": "maria@email.com",
     "serviceId": 3,
     "startTime": "2027-03-10T14:00:00"
   }
   ```

5. Mostrar o formato padrão de erro: `code`, `message`, `status` e `path`.

---

## 2. BDD (P3)

**Objetivo:** mostrar os cenários escritos em linguagem de negócio e a execução automatizada deles.

**Fala sugerida:** "Escrevemos os cenários em Gherkin, em português, com Dado, Quando e Então. São 9
cenários, um deles com 3 exemplos, cobrindo sucesso, falha e todas as regras de negócio. Os steps
chamam a API por HTTP de verdade, com RestAssured."

**Mostrar:**

1. **Slide 3** (conflito pela duração) e **slide 4** (cenários e execução).
2. **Tela real:** `api/src/test/resources/features/agendamento.feature`, lendo pelo menos:
   - **Sucesso:** "Agendamento realizado com sucesso";
   - **Regra de negócio:** "Impedir agendamento em horário ocupado, considerando a duração do serviço".
     Corte + Barba dura 60 min, das 14:00 às 15:00, por isso o pedido das 14:30 conflita;
   - **Falha:** "Rejeitar agendamento para data passada".
3. `cancelamento.feature`: "Cancelar agendamento libera o horário" (RN05 e RN06).
4. Um trecho de `AgendamentoSteps.java`, mostrando como uma frase do `.feature` vira código (ex.: o
   passo `o sistema deve rejeitar a solicitação com status {int} e código {string}`).
5. Explicar que o passo "Dado que agora é…" fixa o relógio da aplicação, então os cenários não quebram
   com a passagem do tempo.
6. **Execução ao vivo**, na pasta `api`:

   ```bash
   mvn test "-Dtest=com.agendafacil.bdd.**"
   ```

   Destacar no final: `11 Scenarios (11 passed)` e `52 Steps (52 passed)`.
7. O relatório `api/target/cucumber-report.html` aberto no navegador, expandindo um cenário.
8. Opcional: rodar só uma regra com
   `mvn test "-Dtest=com.agendafacil.bdd.**" "-Dcucumber.filter.tags=@RN04"`.

Referência: [docs/bdd.md](bdd.md).

---

## 3. Fault Injection (P4)

**Objetivo:** mostrar onde as falhas foram injetadas e que a aplicação responde bem **e mantém os dados
consistentes**. O enunciado reforça que não basta provocar a exceção.

**Fala sugerida:** "Usamos spies do Mockito sobre os beans do Spring para fazer um ponto específico
falhar e, depois, conferimos a resposta HTTP e o estado do banco."

**Mostrar:**

1. **Slide 5**, com os 3 pontos de injeção:
   - `AppointmentRepository.save` na **criação**: espera 503 e nenhum agendamento salvo;
   - `AppointmentRepository.save` no **cancelamento**: espera 503, o status continua `CONFIRMED` e o
     horário segue ocupado;
   - `ConflictChecker.occupiedWithin` na **disponibilidade**: espera 500, sem detalhes internos.
2. **Tela real:** `FaultInjectionApiTest.java`:
   - o `doThrow(...)`, que injeta a falha;
   - as asserções da resposta: 503 ou 500, sem a mensagem interna;
   - as asserções sobre o banco: `appointmentCount()` zerado, o `SELECT status` continuando `CONFIRMED`
     e a disponibilidade ainda ocupada.
3. **Execução ao vivo**, na pasta `api`:

   ```bash
   mvn test -Dtest=FaultInjectionApiTest
   ```

   Destacar os logs `ERROR ... falha simulada`, que mostram a falha acontecendo, e o resultado
   `Tests run: 3, Failures: 0`.
4. **Discussão dos resultados:**
   - **Resposta adequada:** 503 para falha de acesso a dados e 500 para falha inesperada, sem vazar
     detalhes internos;
   - **Dados consistentes:** no cancelamento, a transação faz rollback, então o status continua
     `CONFIRMED` e o horário segue ocupado; na criação, nada é salvo;
   - **Limitações:** os testes não simulam queda real do PostgreSQL, falha no commit nem concorrência.
5. **Slide 6** (falha no cancelamento), que resume o cenário, o `doThrow(...)` e as melhorias.
6. **Melhorias propostas:** retry com backoff em operações seguras (idempotentes) e header `Retry-After`
   no 503, timeout e circuit breaker no acesso ao banco, ID de correlação no 500 para achar o erro no
   log, e teste de queda real do PostgreSQL.

Referência: [docs/fault-injection.md](fault-injection.md).

---

## 4. Teste de Desempenho (P5)

**Objetivo:** mostrar os experimentos A (10 VUs) e B (30 VUs), ambos de 1 minuto, e comparar os
resultados.

**Fala sugerida:** "Escolhemos o `GET /appointments/availability` porque cada chamada faz duas consultas
ao banco e um cálculo em memória, então mostra melhor o efeito da carga do que o `GET /services`.
Rodamos os dois experimentos na mesma máquina, com o banco zerado e a mesma massa de dados."

**Mostrar:**

1. **Slide 7** (endpoint e experimentos).
2. **Tela real:** o script `performance/scripts/availability.js`: onde ele lê `VUS`, `DURATION` e
   `BASE_URL`, e o `setup()` que cria os 80 agendamentos.
3. **Execução ao vivo do experimento A**, na raiz do repositório:

   ```bash
   docker compose down -v && docker compose up -d
   # aguarde http://localhost:8080/services responder
   cd performance
   k6 run -e VUS=10 -e DURATION=1m scripts/availability.js
   ```

   Mostrar o início e o resumo final em tempo real. O meio pode ser acelerado na edição.
4. **Experimento B:** repetir com `VUS=30`, começando de novo pelo `docker compose down -v`. Como
   alternativa, mostrar a execução registrada em
   [`docs/evidencias/desempenho/k6-experimento-b.log`](evidencias/desempenho/k6-experimento-b.log).
5. No resumo do k6, apontar as linhas `{ name:GET /appointments/availability }`, que excluem o `setup()`:
   `http_req_duration` (`avg` e `p(95)`), `http_reqs` (por segundo) e `http_req_failed`.
6. **Slide 8** ("O triplo de usuários rendeu só 30% mais vazão"), com a comparação. Usar os valores registrados no documento; os da execução ao vivo variam
   um pouco.

   | Métrica | A (10 VUs) | B (30 VUs) | Variação |
   |---|---:|---:|---:|
   | Tempo médio | 9,42 ms | 21,52 ms | +128% |
   | p95 | 23,46 ms | 51,53 ms | +120% |
   | Requisições por segundo | 983,6 | 1.280,5 | +30% |
   | Taxa de erros | 0,00% | 0,00% | sem mudança |

7. **Análise:**
   - O tempo médio e o p95 ficaram cerca de 2,2 vezes maiores.
   - **Com o triplo de usuários, a vazão subiu só 30%:** a aplicação saturou. A Lei de Little confirma
     que o tempo extra é, quase todo, espera na fila.
   - Não houve erros: a aplicação degradou só no tempo de resposta.
   - Suspeitos do gargalo: o pool do Hikari, com 10 conexões, e o k6 disputando CPU na mesma máquina.
8. **Melhorias propostas** (as mesmas do slide 8): testar um pool maior e medir com o Actuator, cache do
   catálogo de serviços, rodar o k6 em outra máquina e aquecer a JVM antes de medir. O documento ainda
   propõe uma consulta com projeção só dos horários.

> Uma execução de 1 minuto pode ser acelerada na edição. Mostre o comando, o início e o resumo final em
> tempo real.

Referência: [docs/desempenho.md](desempenho.md).

---

## 5. Casos de teste e conclusão (P2)

**Objetivo:** mostrar que, além dos três desafios, a API tem testes unitários e de integração, e fechar
com uma visão crítica, como pedem as considerações finais do enunciado ("testar, observar, questionar e
propor melhorias").

**Mostrar:**

1. **Slide 9** (casos de teste, do domínio à API), com quatro exemplos:
   - unitário: agenda ocupada das 10h às 11h e pedido das 10h15 às 10h45, os intervalos conflitam;
   - unitário: serviço de 60 min às 17h30 é rejeitado, pois termina após as 18h;
   - integração: `POST /appointments` sem o nome do cliente devolve `400 VALIDATION_ERROR` sem salvar nada;
   - integração: Corte + Barba às 14h devolve `201 CONFIRMED`, terminando às 15h, com um registro salvo.
2. **Tela real:** `TimeSlotTest.java` e `BusinessHoursTest.java`, com as entradas parametrizadas, e
   `CreationApiTest.java`, nos métodos `rejectsInvalidBody` e `createsConfirmedAppointment`. Opcional:
   rodar só esses exemplos, na pasta `api`, e destacar `Tests run: 37, Failures: 0`:

   ```bash
   mvn test "-Dtest=TimeSlotTest,BusinessHoursTest,CreationApiTest"
   ```

3. **Tela real:** a suíte inteira rodando, na pasta `api`:

   ```bash
   mvn test
   ```

   Destacar `Tests run: 74, Failures: 0`: 22 unitários, 38 de integração, 11 BDD e 3 de fault injection.
4. **Slide 10** (conclusão), com os três tópicos:
   - **Aprendizados:** o BDD aproximou os testes das regras de negócio; as falhas mostraram o valor da
     transação e do tratamento global de erros; a carga deu sinais de saturação. Na fala, citar um
     exemplo de cada desafio: o Gherkin deixou explícita a regra de sobreposição, o rollback preservou a
     reserva no cancelamento com falha e a vazão cresceu bem menos que o número de usuários.
   - **Limitações:** reservas simultâneas ficaram fora da suíte, os testes automatizados usaram H2 em
     vez de PostgreSQL, e o k6 rodou no mesmo notebook da API com só 80 agendamentos.
   - **Melhorias:** testar uma constraint de exclusão ou lock contra reservas simultâneas, avaliar retry
     com backoff e circuit breaker, e medir o efeito do ajuste do pool e do cache do catálogo.
5. Fechar com o repositório no GitHub, mostrando o README e a pasta `docs/`.

---

## Dicas de edição (P2)

- Colocar no início de cada seção um título com o nome da seção e de quem apresenta.
- Cortar esperas longas (build do Maven e do Docker), mantendo o comando e o resultado final.
- Dar zoom ou destacar na edição as linhas importantes: `11 Scenarios (11 passed)`, `Tests run: 3`,
  o resumo do k6 e `Tests run: 74`.
- Manter o mesmo volume de áudio entre as partes gravadas por pessoas diferentes.

## Conferência final

- [ ] As 5 seções estão presentes e na ordem.
- [ ] Cada seção tem pelo menos uma tela real (Swagger, terminal, relatório ou k6), não só slides.
- [ ] BDD: aparecem um cenário de sucesso, um de falha e um de regra de negócio, e a execução deles.
- [ ] Fault Injection: aparecem a resposta HTTP **e** a consistência dos dados, além das melhorias.
- [ ] Desempenho: aparecem as 4 métricas, a comparação A × B, a análise e as melhorias.
- [ ] Conclusão: aparecem aprendizados, limitações e melhorias.
