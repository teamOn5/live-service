package com.teamon5.livepick.livereservation.infrastructure.mysql.repository;

import com.teamon5.livepick.livereservation.infrastructure.mysql.entity.LiveReservationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LiveReservationJpaRepository extends JpaRepository<LiveReservationEntity, Long> {}
