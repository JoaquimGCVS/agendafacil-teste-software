package com.agendafacil.controller;

import com.agendafacil.controller.dto.ServiceResponse;
import com.agendafacil.service.CatalogService;
import io.swagger.v3.oas.annotations.Operation;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/services")
public class ServiceController {

    private final CatalogService catalog;

    public ServiceController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping
    @Operation(summary = "Lista os serviços disponíveis (RF01)")
    public List<ServiceResponse> list() {
        return catalog.listAll().stream().map(ServiceResponse::from).toList();
    }
}
