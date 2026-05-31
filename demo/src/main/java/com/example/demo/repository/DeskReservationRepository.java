package com.example.demo.repository;

import com.example.demo.entity.DeskReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DeskReservationRepository extends JpaRepository<DeskReservation, Long> {
    List<DeskReservation> findByUserId(Long userId);
}
