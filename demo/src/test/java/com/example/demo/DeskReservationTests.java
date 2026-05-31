package com.example.demo;

import com.example.demo.entity.Desk;
import com.example.demo.entity.DeskReservation;
import com.example.demo.entity.Fine;
import com.example.demo.entity.User;
import com.example.demo.entity.Loan;
import com.example.demo.entity.Book;
import com.example.demo.repository.FineRepository;
import com.example.demo.repository.LoanRepository;
import com.example.demo.repository.BookRepository;
import com.example.demo.service.LoanService;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
class DeskReservationTests {

    @Mock
    private LoanRepository loanRepository;

    @Mock
    private FineRepository fineRepository;

    @Mock
    private BookRepository bookRepository;

    @InjectMocks
    private LoanService loanService;

    @Test
    void testDeskReservationDefaults() {
        DeskReservation reservation = new DeskReservation();
        assertEquals(DeskReservation.ReservationStatus.Beklemede, reservation.getStatus());
        assertEquals(DeskReservation.AttendanceStatus.Belirtilmedi, reservation.getAttendanceStatus());
    }

    @Test
    void testFineForNoShowReservation() {
        User user = new User();
        user.setId(1L);
        user.setUsername("sude");

        Desk desk = new Desk();
        desk.setId(1L);
        desk.setName("Masa 1");

        DeskReservation reservation = new DeskReservation();
        reservation.setId(10L);
        reservation.setUser(user);
        reservation.setDesk(desk);
        reservation.setAttendanceStatus(DeskReservation.AttendanceStatus.Gelmedi);

        Fine fine = new Fine();
        fine.setUser(user);
        fine.setDeskReservation(reservation);
        fine.setAmount(BigDecimal.valueOf(20.00));
        fine.setPaid(false);

        assertEquals(user, fine.getUser());
        assertEquals(reservation, fine.getDeskReservation());
        assertEquals(BigDecimal.valueOf(20.00), fine.getAmount());
        assertFalse(fine.isPaid());
    }

    @Test
    void testOverdueBookFineCalculation() {
        User user = new User();
        user.setId(1L);

        Book book = new Book();
        book.setId(1L);
        book.setName("1984");
        book.setStock(5);

        Loan loan = new Loan();
        loan.setId(100L);
        loan.setUser(user);
        loan.setBook(book);
        loan.setDueDate(LocalDate.now().minusDays(5)); 
        loan.setStatus(Loan.LoanStatus.Ödünç_Verildi);

        when(loanRepository.findById(100L)).thenReturn(Optional.of(loan));
        when(fineRepository.findAll()).thenReturn(java.util.Collections.emptyList());

        loanService.returnBook(100L);

        assertEquals(6, book.getStock()); 
        assertEquals(Loan.LoanStatus.İade_Edildi, loan.getStatus());
        
        
        verify(fineRepository, times(1)).save(any(Fine.class));
    }
}
