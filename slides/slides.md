---
theme: default
title: AgendaFácil · Trabalho Final de Teste de Software
info: Apresentação do Trabalho Final de Teste de Software
layout: default
class: opening
colorSchema: light
transition: none
aspectRatio: 16/9
canvasWidth: 980
fonts:
  provider: none
---

<div class="cover-label">Trabalho Final de Teste de Software</div>

# AgendaFácil

<div class="cover-summary">BDD, injeção de falhas e desempenho em uma API de agendamento.</div>

<div class="cover-rule"></div>
<div class="cover-sub">PUC Minas · Dezembro de 2026</div>

<!--
P1 · Sistema (2 a 3 min, slides 1–2 e Swagger).

O AgendaFácil simula a agenda de um profissional, como numa barbearia. A equipe implementou os cinco requisitos funcionais e as sete regras de negócio do enunciado.
-->

---
class: paper
---

# Como a agenda funciona

<div class="lede">Uma agenda compartilhada pelos serviços, das 08h às 18h.</div>

<div class="api-layout">
  <ol class="api-list">
    <li><span>RF01</span> Consultar o catálogo de serviços</li>
    <li><span>RF02</span> Criar um agendamento</li>
    <li><span>RF03</span> Consultar agendamentos</li>
    <li><span>RF04</span> Cancelar um agendamento</li>
    <li><span>RF05</span> Consultar horários livres</li>
  </ol>
  <div class="side-detail">
    <h2>Regras em destaque</h2>
    <p>Nome e contato obrigatórios, serviço cadastrado e horário futuro.</p>
    <p>A duração define o conflito. Cancelar libera o horário.</p>
  </div>
</div>

<div class="source">Java 21 · Spring Boot · PostgreSQL e Flyway · Docker Compose · Swagger</div>

<!--
Mostre o Swagger em http://localhost:8080/swagger-ui.html. Para preparar a API, na raiz rode docker compose up -d --build e espere GET /services responder.

Demonstre GET /services, POST /appointments em data futura (201 CONFIRMED), uma segunda tentativa conflitante (409 TIME_CONFLICT), GET /appointments/availability e PATCH /appointments/{id}/cancel (200 CANCELLED). Consulte novamente a disponibilidade e mostre o horário de volta.

A agenda usa inícios a cada 30 min e o atendimento precisa acabar até as 18h. A criação confirma após validar (RN07). O cancelamento só vale para registros existentes e ativos (RN05).
-->

---
class: paper
---

# BDD · Conflito pela duração

<div class="lede">Corte + Barba ocupa 14h–15h. Um corte às 14h30 invade esse intervalo.</div>

<div class="timeline" role="img" aria-label="Agendamento confirmado de 14h a 15h e novo pedido de 14h30 a 15h, em sobreposição.">
  <div class="timeline-axis"><span>14h</span><span>14h30</span><span>15h</span></div>
  <div class="timeline-booked">Corte + Barba · confirmado</div>
  <div class="timeline-request">Corte · novo pedido</div>
</div>

<div class="scenario">
  <div><b>Dado</b><p>Existe um agendamento ativo de Corte + Barba às 14h.</p></div>
  <div><b>Quando</b><p>Outro cliente pede um corte às 14h30.</p></div>
  <div><b>Então</b><p>A API retorna <code>409 TIME_CONFLICT</code> e mantém só o agendamento original.</p></div>
</div>

<div class="source">RN04 · agendamento.feature · passos resumidos</div>

<!--
P3 · BDD (2 a 3 min, slides 3–4, código e execução).

Abra api/src/test/resources/features/agendamento.feature e leia os passos do cenário RN04. Em seguida, mostre a asserção de status e código em AgendamentoSteps.java. Os passos usam RestAssured contra a API em porta aleatória, com H2 e relógio fixo. Se um serviço começar exatamente às 15h, quando o outro termina, ele pode ser agendado.
-->

---
class: paper
---

# BDD · Cenários e execução

<div class="bdd-layout">
  <div class="outcomes">
    <p><b>Agendar em horário livre</b><span><code>201 CONFIRMED</code> e horário ocupado.</span></p>
    <p><b>Tentar agendar no passado</b><span><code>422 PAST_DATE</code> e zero registros.</span></p>
    <p><b>Cancelar um agendamento</b><span><code>CANCELLED</code> e horário reutilizável.</span></p>
  </div>
  <div class="terminal">
    <div class="terminal-label">Cucumber · execução de 09/12/2026</div>
    <pre>11 Scenarios (11 passed)
52 Steps (52 passed)</pre>
    <div class="terminal-command"><code>mvn test "-Dtest=com.agendafacil.bdd.**"</code></div>
  </div>
</div>

<div class="source">9 cenários Gherkin · 11 execuções com os exemplos parametrizados · Cucumber, RestAssured e H2</div>

<!--
Na pasta api, rode mvn test "-Dtest=com.agendafacil.bdd.**". Destaque o placar e abra api/target/cucumber-report.html para expandir um cenário. A cópia versionada está em docs/evidencias/bdd/cucumber-report.html.

O esquema dos dados do cliente tem três exemplos: sem nome, sem contato e sem os dois. Os demais casos incluem serviço inexistente, horários encostados, tentativa de cancelar de novo e ID de cancelamento inexistente.
-->

---
class: paper
---

# Injeção de falhas · O que foi verificado

<div class="lede">Spies do Mockito fazem um método lançar uma exceção durante a operação.</div>

<table class="data fault">
  <thead><tr><th>Operação</th><th>Ponto de injeção</th><th>Resposta</th><th>Verificação</th></tr></thead>
  <tbody>
    <tr><td>Criar</td><td><code>AppointmentRepository.save</code><small>Falha de acesso a dados</small></td><td><b>503</b><small>SERVICE_UNAVAILABLE</small></td><td>Zero agendamentos persistidos.</td></tr>
    <tr><td>Cancelar</td><td><code>AppointmentRepository.save</code><small>Falha de acesso a dados</small></td><td><b>503</b><small>SERVICE_UNAVAILABLE</small></td><td>Status <code>CONFIRMED</code> e horário ainda ocupado.</td></tr>
    <tr><td>Ver disponibilidade</td><td><code>ConflictChecker.occupiedWithin</code><small>Exceção inesperada</small></td><td><b>500</b><small>INTERNAL_ERROR</small></td><td>Resposta genérica, sem a mensagem interna.</td></tr>
  </tbody>
</table>

<div class="source">JUnit · MockMvc · Mockito · H2</div>

<!--
P4 · Fault Injection (2 a 3 min, slides 5–6, código e terminal).
As duas primeiras operações usam DataAccessResourceFailureException. A consulta usa IllegalStateException. Os três casos conferem que a mensagem interna fica fora da resposta. A terceira operação é de leitura e o teste automatizado valida a resposta, sem uma asserção adicional sobre o estado do banco.
-->

---
class: paper fault-detail
---

# Falha no cancelamento · O horário segue ocupado

<div class="check-flow">
  <div><span>Injeção</span><b><code>save()</code> lança exceção</b></div>
  <div><span>Resposta</span><b>HTTP 503</b></div>
  <div><span>Banco e API</span><b><code>CONFIRMED</code> · 14h indisponível</b></div>
</div>

<pre class="fault-code">doThrow(new DataAccessResourceFailureException("falha simulada ao cancelar"))
        .when(appointments).save(any(Appointment.class));</pre>

<div class="terminal wide">
  <div class="terminal-label">FaultInjectionApiTest · execução de 09/12/2026</div>
  <pre>Tests run: 3, Failures: 0, Errors: 0, Skipped: 0</pre>
  <div class="terminal-command"><code>mvn test -Dtest=FaultInjectionApiTest</code></div>
</div>

<div class="method improvements"><b>Melhorias:</b> retry com backoff em operações seguras e <code>Retry-After</code> no 503 · timeout e circuit breaker no acesso ao banco · ID de correlação no 500 · teste de queda real do PostgreSQL.</div>

<div class="source">Os testes simulam falhas no Spring com H2. Queda do PostgreSQL e falha no commit ficam fora do experimento.</div>

<!--
Abra FaultInjectionApiTest.java e mostre doThrow, a consulta SQL do status e a asserção da disponibilidade. O cancelamento muda a entidade antes de chamar save; o teste verifica que a transação é revertida após a exceção.

Rode mvn test -Dtest=FaultInjectionApiTest dentro de api. As mensagens ERROR de acesso a dados e erro inesperado fazem parte da simulação. Mostre a contagem final da suíte.

O retry com backoff serve para falhas transitórias em operações idempotentes. Para repetir uma criação, primeiro garanta idempotência. Envie Retry-After quando houver uma estimativa razoável de recuperação. O ID de correlação liga a resposta 500 ao log. Para testar a infraestrutura, repita com PostgreSQL e interrupção controlada da conexão.
-->

---
class: paper
---

# Desempenho · Consulta de horários livres

<div class="endpoint"><code>GET /appointments/availability</code></div>

<div class="experiments">
  <div><span>Experimento A</span><strong>10</strong><p>usuários virtuais por 1 minuto</p></div>
  <div><span>Experimento B</span><strong>30</strong><p>usuários virtuais por 1 minuto</p></div>
</div>

<div class="method">Mesmo ambiente, 80 agendamentos por execução e consultas sem pausa. Cada chamada lê o serviço e os agendamentos ativos, então calcula os horários livres.</div>

<div class="source">k6 · Spring Boot e PostgreSQL via Docker Compose · medições de 08/12/2026</div>

<!--
P5 · Desempenho (2 a 3 min, slides 7–8, script e terminal).

Abra performance/scripts/availability.js e mostre options, setup e a checagem de status 200 e availableSlots. O script cria 80 agendamentos pela API, consulta 10 de março de 2027 e alterna entre quatro serviços.

Na pasta performance: k6 run -e VUS=10 -e DURATION=1m scripts/availability.js
Repita com VUS=30 sob as mesmas condições. Use uma instância de demonstração com banco vazio antes de cada teste, pois o setup recusa um banco que já contém agendamentos. O README descreve a preparação. Na edição do vídeo, mostre o comando e o resumo; acelere a espera se necessário.
-->

---
class: paper
---

# O triplo de usuários rendeu só 30% mais vazão

<table class="data metrics">
  <thead><tr><th>Métrica</th><th>A · 10 VUs</th><th>B · 30 VUs</th><th>Variação</th></tr></thead>
  <tbody>
    <tr><td>Tempo médio</td><td>9,42 ms</td><td>21,52 ms</td><td>+128%</td></tr>
    <tr class="highlight"><td>p95</td><td>23,46 ms</td><td>51,53 ms</td><td>+120%</td></tr>
    <tr><td>Requisições por segundo</td><td>983,6</td><td>1.280,5</td><td>+30%</td></tr>
    <tr><td>Taxa de erros</td><td>0,00%</td><td>0,00%</td><td>0 p.p.</td></tr>
  </tbody>
</table>

<div class="method performance-improvements">
  <p>Espera no pool de 10 conexões e disputa por CPU podem explicar a fila.</p>
  <p><b>Melhorias:</b> testar um pool maior e medir com Actuator · usar cache no catálogo · rodar o k6 em outra máquina · aquecer a JVM antes de medir.</p>
</div>

<div class="source">Fontes · docs/desempenho.md e logs do k6 · somente requisições ao endpoint medido</div>

<!--
Mostre os resumos reais em docs/evidencias/desempenho/k6-experimento-a.log e k6-experimento-b.log. Use as linhas nomeadas do endpoint. Para RPS, os números da tabela usam a contagem filtrada e a duração total do k6, que inclui o setup. p95 significa que cerca de 95% das respostas ficaram até aquele tempo.

As duas rodadas partiram com JVM fria. O mesmo notebook recebeu k6, API e PostgreSQL. O pool padrão tinha 10 conexões; o teste não mediu espera por conexão nem CPU, então não identifica a causa do aumento de latência. Meça conexões pendentes com Actuator e CPU por contêiner, depois repita com aquecimento, massa maior e gerador de carga isolado. Avalie cache do catálogo ou projeção de horários após medir.
-->

---
class: paper
---

# Casos de teste · Do domínio à API

<div class="lede">Quatro exemplos dos testes unitários e de integração executados com JUnit.</div>

<table class="data cases">
  <thead><tr><th>Camada</th><th>Entrada e condição inicial</th><th>Resultado esperado</th><th>Execução</th></tr></thead>
  <tbody>
    <tr><td>Unitário</td><td>Agenda ocupada das 10h às 11h. Pedido das 10h15 às 10h45.</td><td>Os intervalos conflitam.</td><td>Aprovado</td></tr>
    <tr><td>Unitário</td><td>Serviço de 60 min às 17h30.</td><td>Horário rejeitado, pois termina após as 18h.</td><td>Aprovado</td></tr>
    <tr><td>Integração</td><td><code>POST /appointments</code> sem o nome do cliente.</td><td><code>400 VALIDATION_ERROR</code> e zero registros persistidos.</td><td>Aprovado</td></tr>
    <tr><td>Integração</td><td>Corte + Barba às 14h em horário livre.</td><td><code>201 CONFIRMED</code>, término às 15h e um registro persistido.</td><td>Aprovado</td></tr>
  </tbody>
</table>

<div class="source">22 unitários + 38 de integração · Maven e H2 · 09/12/2026</div>

<!--
P2 · Casos de teste e conclusão (slides 9–10).

Abra TimeSlotTest.java e BusinessHoursTest.java para mostrar entradas parametrizadas. No primeiro caso, o método overlaps deve retornar true nas duas ordens. No segundo, BusinessHours.allows deve retornar false.

Abra CreationApiTest.java e mostre rejectsInvalidBody e createsConfirmedAppointment. Explique que a integração passa pelo Spring MVC e verifica o contrato HTTP e a persistência em H2.

No terminal, na pasta api, rode mvn test. A suíte completa executa unitários, integração, BDD e injeção de falhas. Se quiser gravar apenas os exemplos deste slide, rode mvn test "-Dtest=TimeSlotTest,BusinessHoursTest,CreationApiTest".
-->

---
class: paper
---

# Conclusão · Aprendizados, limitações e melhorias

<div class="outcomes conclusion">
  <p><b>Aprendizados</b><span>O BDD aproximou os testes das regras de negócio. As falhas mostraram o valor das transações e do tratamento global de erros. A carga deu sinais de saturação.</span></p>
  <p><b>Limitações</b><span>Reservas simultâneas ficaram fora da suíte. Os testes automatizados usaram H2, e o k6 rodou no mesmo notebook da API com 80 agendamentos.</span></p>
  <p><b>Melhorias</b><span>Testar uma restrição de exclusão ou lock contra reservas simultâneas. Avaliar retry com backoff e circuit breaker. Medir o efeito do ajuste do pool e do cache do catálogo.</span></p>
</div>

<div class="source suite-summary">74 testes aprovados · 22 unitários, 38 de integração, 11 BDD e 3 de injeção de falhas</div>

<!--
P2 · Conclusão (1 a 2 min).

Mostre o total da execução completa de mvn test. Ao fechar, cite um aprendizado de cada desafio: o Gherkin tornou explícita a regra de sobreposição, o rollback preservou a reserva no cancelamento com falha e o teste de carga mostrou uma vazão crescendo bem menos que o número de usuários. Dois níveis de carga indicam sinais de saturação, mas seriam necessários mais níveis para localizar o ponto.

Feche mostrando onde reproduzir as execuções: README.md para os comandos, docs/ para a análise, docs/evidencias/ para os registros e performance/scripts/availability.js para a carga.
-->
