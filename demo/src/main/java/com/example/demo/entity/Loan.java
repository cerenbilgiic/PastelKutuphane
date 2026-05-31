package com.example.demo.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;

@Entity
@Table(name = "loans")
@Data
public class Loan {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDate loanDate;
    private LocalDate dueDate;
    private LocalDate returnDate;

    @Enumerated(EnumType.STRING)
    private LoanStatus status = LoanStatus.Beklemede;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne
    @JoinColumn(name = "book_id")
    private Book book;

    private String rejectionReason;
    private String processedBy;

    public boolean isDueInOneDay() {
        return this.status == LoanStatus.Ödünç_Verildi &&
               this.dueDate != null &&
               this.dueDate.equals(java.time.LocalDate.now().plusDays(1));
    }

    public boolean isOverdue() {
        return this.status == LoanStatus.Ödünç_Verildi &&
               this.dueDate != null &&
               java.time.LocalDate.now().isAfter(this.dueDate);
    }

    public long getOverdueDays() {
        if (isOverdue()) {
            return java.time.temporal.ChronoUnit.DAYS.between(this.dueDate, java.time.LocalDate.now());
        }
        return 0;
    }

    public java.math.BigDecimal getAccumulatedFine() {
        return java.math.BigDecimal.valueOf(getOverdueDays() * 10.0);
    }

    public enum LoanStatus {
        Beklemede, Ödünç_Verildi, İade_Bekleniyor, İade_Edildi, Reddedildi
    }
}