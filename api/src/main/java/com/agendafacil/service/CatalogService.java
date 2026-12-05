package com.agendafacil.service;

import com.agendafacil.domain.ServiceOffering;
import com.agendafacil.repository.ServiceOfferingRepository;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

/** RF01. */
@Service
public class CatalogService {

    private final ServiceOfferingRepository services;

    public CatalogService(ServiceOfferingRepository services) {
        this.services = services;
    }

    public List<ServiceOffering> listAll() {
        return services.findAll(Sort.by("id"));
    }
}
