package com.agendafacil.repository;

import com.agendafacil.domain.Appointment;
import com.agendafacil.domain.AppointmentStatus;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AppointmentRepository
        extends JpaRepository<Appointment, Long>, JpaSpecificationExecutor<Appointment> {

    @Override
    @EntityGraph(attributePaths = "service")
    Optional<Appointment> findById(Long id);

    @Override
    @EntityGraph(attributePaths = "service")
    List<Appointment> findAll(Specification<Appointment> filter, Sort sort);

    @Query("""
            select count(a) > 0 from Appointment a
            where a.status = :status and a.startTime < :end and a.endTime > :start
            """)
    boolean existsOverlapping(@Param("status") AppointmentStatus status,
                              @Param("start") LocalDateTime start,
                              @Param("end") LocalDateTime end);

    List<Appointment> findByStatusAndStartTimeLessThanAndEndTimeGreaterThan(
            AppointmentStatus status, LocalDateTime end, LocalDateTime start);
}
