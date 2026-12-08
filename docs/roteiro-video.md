# Roteiro do vídeo demonstrativo

Proposta de roteiro para o vídeo do Trabalho Final. Segue as 5 seções exigidas pelo enunciado e a
divisão combinada: cada pessoa grava a própria parte e o P2 edita.

> **Regra do enunciado:** o vídeo precisa mostrar **evidências reais** (terminal, Swagger, relatórios,
> banco) e **não pode ser só slides**. Slides servem apenas de apoio rápido, como um título ou uma tabela.

## Visão geral

| # | Seção | Quem | Tempo sugerido | O que tem que aparecer na tela |
|---|---|---|---|---|
| 1 | Apresentação do sistema | P1 | 2 a 3 min | Contexto, RFs, RNs, tecnologias, API rodando no Swagger |
| 2 | BDD | P3 | 2 a 3 min | Arquivos `.feature`, execução ao vivo, relatório HTML |
| 3 | Fault Injection | P4 | 2 a 3 min | Pontos de injeção, testes rodando, consistência dos dados |
| 4 | Teste de Desempenho | P5 | 2 a 3 min | Execução do k6, métricas, comparação A × B |
| 5 | Conclusão | P2 | 1 a 2 min | Aprendizados, limitações e melhorias de todos |

Total sugerido: **10 a 14 minutos**.

## Preparação antes de gravar

- [ ] Todos os PRs na `main` e `git pull` feito na máquina de quem vai gravar.
- [ ] Rodar `mvn test` na pasta `api` uma vez antes, para baixar as dependências e não perder tempo no vídeo.
- [ ] Subir a aplicação com o banco zerado: `docker compose down -v` e depois `docker compose up -d --build`.
- [ ] Deixar as abas abertas: Swagger (`http://localhost:8080/swagger-ui.html`), relatório do Cucumber e documentos em `docs/`.
- [ ] Aumentar a fonte do terminal e do editor (zoom de 125% a 150%) para ficar legível no vídeo.
- [ ] Fechar notificações, e-mail e abas pessoais.
- [ ] Usar datas futuras nos exemplos do Swagger (ex.: `2027-03-10T14:00:00`).
- [ ] Gravar em 1080p (OBS Studio, ou a gravação de tela do Windows com `Win + Alt + R`).

---

## 1. Apresentação do sistema (P1)

**Objetivo:** mostrar o que é o AgendaFácil, o que foi escolhido implementar e que a API funciona.

**Fala sugerida:** "O AgendaFácil é uma API REST para agendamento de serviços, como uma barbearia com
uma agenda única, das 08:00 às 18:00. Implementamos os cinco requisitos do catálogo e as sete regras de
negócio."

**Mostrar:**
1. O README e o [documento de funcionalidades e regras](funcionalidades-e-regras.md): tabela de RF01 a RF05 e RN01 a RN07.
2. As tecnologias: Java 21, Spring Boot 3.5, PostgreSQL com Flyway, Docker Compose, Swagger,
   Cucumber, Mockito e k6.
3. O terminal subindo a aplicação: `docker compose up -d --build`.
4. No Swagger, ao vivo:
   - `GET /services`: lista os 4 serviços da carga inicial.
   - `POST /appointments`: cria um agendamento e recebe **201** com status `CONFIRMED`.
   - `POST /appointments` no mesmo horário: recebe **409** `TIME_CONFLICT` (RN04).
   - `GET /appointments/availability`: o horário agendado não aparece mais.
   - `PATCH /appointments/{id}/cancel`: recebe **200** `CANCELLED` e o horário volta (RN06).
5. Mencionar rapidamente o formato padrão de erro (`code`, `message`, `status`, `path`).

---

## 2. BDD (P3)

**Objetivo:** mostrar os cenários escritos em linguagem de negócio e a execução automatizada deles.

**Fala sugerida:** "Escrevemos os cenários em Gherkin, em português, com Dado, Quando e Então. São 9
cenários, um deles com 3 exemplos, cobrindo sucesso, falha e todas as regras de negócio. Os steps
chamam a API por HTTP de verdade, com RestAssured."

**Mostrar:**
1. O arquivo `api/src/test/resources/features/agendamento.feature`, lendo em voz alta pelo menos:
   - **Sucesso:** "Agendamento realizado com sucesso";
   - **Regra de negócio:** "Impedir agendamento em horário ocupado, considerando a duração do serviço".
     Explicar que Corte + Barba dura 60 min, das 14:00 às 15:00, e por isso o pedido das 14:30 conflita;
   - **Falha:** "Rejeitar agendamento para data passada".
2. O arquivo `cancelamento.feature`: "Cancelar agendamento libera o horário" (RN05 e RN06).
3. Um trecho de `AgendamentoSteps.java`, mostrando como uma frase do `.feature` vira código (ex.: o
   passo `o sistema deve rejeitar a solicitação com status {int} e código {string}`).
4. A execução ao vivo, na pasta `api`:
   ```bash
   mvn test "-Dtest=com.agendafacil.bdd.**"
   ```
   Destacar no final: `11 Scenarios (11 passed)` e `52 Steps (52 passed)`.
5. O relatório `api/target/cucumber-report.html` aberto no navegador, expandindo um cenário.
6. Opcional, mas causa boa impressão: rodar só uma regra com
   `mvn test "-Dtest=com.agendafacil.bdd.**" "-Dcucumber.filter.tags=@RN04"`.

Referência: [docs/bdd.md](bdd.md).

---

## 3. Fault Injection (P4)

**Objetivo:** mostrar onde as falhas foram injetadas e que a aplicação responde bem **e mantém os
dados consistentes**. O enunciado reforça que não basta provocar a exceção.

**Fala sugerida:** "Usamos spies do Mockito sobre os beans do Spring para fazer um ponto específico
falhar e, depois, conferimos a resposta HTTP e o estado do banco."

**Mostrar:**
1. A tabela de cenários em [docs/fault-injection.md](fault-injection.md), com os 3 pontos de injeção:
   - `AppointmentRepository.save` na **criação**: espera 503 e nenhum agendamento salvo;
   - `AppointmentRepository.save` no **cancelamento**: espera 503, o status continua `CONFIRMED` e o horário segue ocupado;
   - `ConflictChecker.occupiedWithin` na **disponibilidade**: espera 500, sem detalhes internos.
2. O código de `FaultInjectionApiTest.java`: o `doThrow(...)` que injeta a falha e as asserções
   sobre o banco (`appointmentCount()`, status no banco, disponibilidade).
3. A execução ao vivo, na pasta `api`:
   ```bash
   mvn test -Dtest=FaultInjectionApiTest
   ```
   Destacar os logs `ERROR ... Falha de acesso a dados`, que mostram a falha acontecendo, e o resultado
   `Tests run: 3, Failures: 0`.
4. Análise: a transação faz rollback, a resposta não vaza a mensagem interna, e o que fica de fora
   (queda real do PostgreSQL, concorrência).
5. Melhorias propostas: retry com backoff, timeout configurado, circuit breaker e lock contra
   agendamentos simultâneos.

---

## 4. Teste de Desempenho (P5)

**Objetivo:** mostrar os experimentos A (10 VUs) e B (30 VUs), ambos de 1 minuto, e comparar os resultados.

**Fala sugerida:** "Escolhemos o `GET /appointments/availability`, porque cada requisição consulta o banco
e calcula os conflitos de horário, e isso mostra melhor o efeito da carga do que uma simples listagem.
Rodamos os dois experimentos na mesma máquina, com o banco zerado e a mesma massa de dados, que o próprio
script cria."

**Mostrar:**
1. O script `performance/scripts/availability.js`: as `options` lendo `VUS`, `DURATION` e `BASE_URL`, o
   `setup()` criando os 80 agendamentos e a função principal consultando a disponibilidade.
2. O ambiente zerado (`docker compose down -v` e `up -d --build`), para mostrar as condições equivalentes.
3. A execução do **experimento A** (ou um trecho acelerado na edição), com o resumo final do k6 na tela:
   ```bash
   cd performance
   k6 run -e VUS=10 -e DURATION=1m --summary-export=results/experimento-a.json scripts/availability.js
   ```
   Apontar as linhas `{ name:GET /appointments/availability }` do resumo.
4. O resumo do **experimento B**, que é o mesmo comando com `VUS=30` (após zerar o banco de novo).
5. A tabela comparativa de [`docs/desempenho.md`](desempenho.md):

   | Métrica | A (10 VUs) | B (30 VUs) | Variação |
   |---|---:|---:|---:|
   | Tempo médio | 9,42 ms | 21,52 ms | +128% |
   | p95 | 23,46 ms | 51,53 ms | +120% |
   | RPS | 983,6 | 1.280,5 | +30% |
   | Taxa de erros | 0,00% | 0,00% | sem mudança |

6. Análise: os usuários triplicaram, mas a vazão subiu só 30% e o tempo de resposta mais que dobrou.
   É saturação: as requisições a mais ficam na fila. A Lei de Little confirma (30 ÷ 1.280 ≈ 23 ms, perto
   dos 21,5 ms medidos). Nenhum erro: a aplicação degrada só no tempo. Suspeitos do gargalo: o pool de
   10 conexões do Hikari e a CPU dividida entre k6, API e banco no mesmo notebook.
7. Melhorias: ajustar o pool do Hikari e medir com o Actuator, cache do catálogo de serviços, projeção
   só de `start_time` e `end_time`, índice cobrindo `end_time` e rodar o k6 em outra máquina.

> Uma execução de 1 minuto pode ser acelerada na edição. Mostre o início e o resumo final em tempo real.

---

## 5. Conclusão (P2)

**Objetivo:** fechar com uma visão crítica, como pedem as considerações finais do enunciado
("testar, observar, questionar e propor melhorias").

**Mostrar:** o README com a tabela de testes e a suíte inteira rodando (`mvn test`, mostrando
o total de testes passando). Pode ser um único slide de apoio com os 3 tópicos abaixo.

**Pontos para falar:**
- **Aprendizados:** o BDD aproximou os testes da regra de negócio; o fault injection mostrou a
  importância de transação e de um tratamento global de erros; o teste de carga mostrou como a
  aplicação reage com mais usuários.
- **Limitações:** a concorrência no agendamento (race condition), testes com H2 em vez de PostgreSQL,
  agenda única, sem autenticação e testes de carga em máquina local.
- **Melhorias:** lock pessimista ou constraint de exclusão no banco, paginação, cache, resiliência
  (retry e circuit breaker) e rodar a carga em um ambiente isolado.

---

## Dicas de edição (P2)

- Colocar no início de cada seção um título com o nome da seção e de quem apresenta.
- Cortar esperas longas (build do Maven e do Docker), mantendo o comando e o resultado final.
- Dar zoom ou destacar na edição as linhas importantes: `11 Scenarios (11 passed)`, `Tests run: 3`,
  métricas do k6.
- Manter o mesmo volume de áudio entre as partes gravadas por pessoas diferentes.
- Conferir no final o checklist do enunciado: sistema, BDD, Fault Injection, Desempenho e Conclusão,
  todos com tela real.
