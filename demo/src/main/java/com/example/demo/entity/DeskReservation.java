package com.example.demo.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;

@Entity
@Table(name = "desk_reservations")
@Data
public class DeskReservation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne
    @JoinColumn(name = "desk_id")
    private Desk desk;

    private LocalDate reservationDate;
    private String startTime;
    private String endTime;
    private int useCount;

    @Enumerated(EnumType.STRING)
    private ReservationStatus status = ReservationStatus.Beklemede;

    @Enumerated(EnumType.STRING)
    private AttendanceStatus attendanceStatus = AttendanceStatus.Belirtilmedi;

    private String rejectionReason;
    private String processedBy;

    public enum ReservationStatus {
        Beklemede, Onaylandı, Reddedildi, İptal_Edildi
    }

    public enum AttendanceStatus {
        Belirtilmedi, Geldi, Gelmedi
    }
}
