package com.agendafacil.bdd;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

import com.agendafacil.bdd.CucumberSpringConfiguration.ControllableClock;
import io.cucumber.java.Before;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.E;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;

/** Passos dos cenários de agendamento e cancelamento. Toda interação é feita por HTTP. */
public class AgendamentoSteps {

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ControllableClock clock;

    /** Última resposta recebida da API. */
    private Response response;

    /** Id do agendamento criado no "Dado", usado pelos passos de cancelamento. */
    private Long appointmentId;

    @Before
    public void prepararCenario() {
        RestAssured.port = port;
        jdbc.update("DELETE FROM appointments");
        response = null;
        appointmentId = null;
    }

    // ---------- Dado ----------

    @Dado("que agora é {string}")
    public void queAgoraE(String dataHora) {
        clock.setNow(LocalDateTime.parse(dataHora));
    }

    @Dado("que existe o serviço {string} cadastrado")
    public void queExisteOServico(String nome) {
        assertThat(serviceId(nome)).isPositive();
    }

    @Dado("que o horário {string} do dia {string} está disponível para {string}")
    public void queOHorarioEstaDisponivel(String horario, String dia, String servico) {
        assertThat(availableSlots(servico, dia)).contains(horario);
    }

    @Dado("que existe um agendamento ativo de {string} para {string}")
    public void queExisteUmAgendamentoAtivo(String servico, String inicio) {
        Response criado = requestAppointment("Cliente Existente", "existente@email.com", serviceId(servico), inicio);
        assertThat(criado.statusCode()).isEqualTo(201);
        assertThat(criado.jsonPath().getString("status")).isEqualTo("CONFIRMED");
        appointmentId = criado.jsonPath().getLong("id");
    }

    @Dado("que existe um agendamento cancelado de {string} para {string}")
    public void queExisteUmAgendamentoCancelado(String servico, String inicio) {
        queExisteUmAgendamentoAtivo(servico, inicio);
        assertThat(cancelRequest(appointmentId).statusCode()).isEqualTo(200);
    }

    // ---------- Quando ----------

    @Quando("o cliente {string} com contato {string} solicita {string} para {string}")
    public void oClienteSolicita(String nome, String contato, String servico, String inicio) {
        response = requestAppointment(nome, contato, serviceId(servico), inicio);
    }

    @Quando("o cliente {string} com contato {string} solicita o serviço de id {long} para {string}")
    public void oClienteSolicitaServicoPorId(String nome, String contato, long serviceId, String inicio) {
        response = requestAppointment(nome, contato, serviceId, inicio);
    }

    @Quando("o cliente solicita o cancelamento desse agendamento")
    public void oClienteSolicitaOCancelamento() {
        response = cancelRequest(appointmentId);
    }

    @Quando("o cliente solicita o cancelamento do agendamento de id {long}")
    public void oClienteSolicitaOCancelamentoDoId(long id) {
        response = cancelRequest(id);
    }

    // ---------- Então ----------

    @Então("o sistema deve confirmar o agendamento")
    public void oSistemaDeveConfirmar() {
        assertThat(response.statusCode()).as(response.asString()).isEqualTo(201);
        assertThat(response.jsonPath().getString("status")).isEqualTo("CONFIRMED");
        assertThat(response.header("Location")).isEqualTo("/appointments/" + response.jsonPath().getLong("id"));
    }

    @E("o agendamento deve terminar em {string}")
    public void oAgendamentoDeveTerminarEm(String fim) {
        assertThat(response.jsonPath().getString("endTime")).isEqualTo(fim);
    }

    @Então("o sistema deve rejeitar a solicitação com status {int} e código {string}")
    public void oSistemaDeveRejeitar(int status, String codigo) {
        assertThat(response.statusCode()).as(response.asString()).isEqualTo(status);
        assertThat(response.jsonPath().getString("code")).isEqualTo(codigo);
        assertThat(response.jsonPath().getInt("status")).isEqualTo(status);
    }

    @E("deve informar a mensagem {string}")
    public void deveInformarAMensagem(String mensagem) {
        assertThat(response.jsonPath().getString("message")).isEqualTo(mensagem);
    }

    @E("deve existir apenas {int} agendamento(s) cadastrado(s)")
    public void deveExistirApenas(int quantidade) {
        List<?> todos = given().when().get("/appointments").then().statusCode(200).extract().jsonPath().getList("$");
        assertThat(todos).hasSize(quantidade);
    }

    @Então("o sistema deve atualizar o status do agendamento para {string}")
    public void oSistemaDeveAtualizarOStatus(String status) {
        assertThat(response.statusCode()).as(response.asString()).isEqualTo(200);
        assertThat(response.jsonPath().getString("status")).isEqualTo(status);
        oAgendamentoDeveContinuarComStatus(status);
    }

    @E("o agendamento deve continuar com status {string}")
    public void oAgendamentoDeveContinuarComStatus(String status) {
        String atual = given().when().get("/appointments/{id}", appointmentId)
                .then().statusCode(200).extract().jsonPath().getString("status");
        assertThat(atual).isEqualTo(status);
    }

    @E("o horário {string} do dia {string} deve estar disponível para {string}")
    public void oHorarioDeveEstarDisponivel(String horario, String dia, String servico) {
        assertThat(availableSlots(servico, dia)).contains(horario);
    }

    @E("o horário {string} do dia {string} não deve mais estar disponível para {string}")
    public void oHorarioNaoDeveEstarDisponivel(String horario, String dia, String servico) {
        assertThat(availableSlots(servico, dia)).doesNotContain(horario);
    }

    @E("um novo cliente {string} com contato {string} consegue agendar {string} para {string}")
    public void umNovoClienteConsegueAgendar(String nome, String contato, String servico, String inicio) {
        response = requestAppointment(nome, contato, serviceId(servico), inicio);
        oSistemaDeveConfirmar();
    }

    // ---------- Apoio ----------

    private long serviceId(String nome) {
        List<Map<String, Object>> servicos = given().when().get("/services")
                .then().statusCode(200).extract().jsonPath().getList("$");
        return servicos.stream()
                .filter(s -> nome.equals(s.get("name")))
                .map(s -> ((Number) s.get("id")).longValue())
                .findFirst()
                .orElseThrow(() -> new AssertionError("Serviço não cadastrado: " + nome));
    }

    private List<String> availableSlots(String servico, String dia) {
        return given().queryParam("serviceId", serviceId(servico)).queryParam("date", dia)
                .when().get("/appointments/availability")
                .then().statusCode(200).extract().jsonPath().getList("availableSlots", String.class);
    }

    private Response requestAppointment(String nome, String contato, long serviceId, String inicio) {
        Map<String, Object> body = new HashMap<>();
        body.put("customerName", nome);
        body.put("customerContact", contato);
        body.put("serviceId", serviceId);
        body.put("startTime", inicio);
        return given().contentType(ContentType.JSON).body(body).when().post("/appointments");
    }

    private Response cancelRequest(long id) {
        return given().when().patch("/appointments/{id}/cancel", id);
    }
}
