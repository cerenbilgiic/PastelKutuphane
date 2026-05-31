package com.example.demo;

import com.example.demo.entity.*;
import com.example.demo.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LibrarySystemIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DeskRepository deskRepository;

    @Autowired
    private DeskReservationRepository deskReservationRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private LoanRepository loanRepository;

    @Autowired
    private FineRepository fineRepository;

    private User student;
    private User employee;
    private User admin;
    private Desk desk;
    private MockHttpSession studentSession;
    private MockHttpSession employeeSession;
    private MockHttpSession adminSession;

    @BeforeEach
    void setUp() {
        
        student = userRepository.findByUsername("sude").orElseGet(() -> {
            User u = new User();
            u.setUsername("sude");
            u.setPassword(com.example.demo.config.PasswordUtil.hashPassword("password"));
            u.setEmail("sude@test.com");
            u.setTcNo("33333333339");
            u.setRole(User.Role.Kullanıcı);
            return userRepository.save(u);
        });

        
        student.setPassword(com.example.demo.config.PasswordUtil.hashPassword("password"));
        userRepository.save(student);

        employee = userRepository.findByUsername("gorevli").orElseGet(() -> {
            User u = new User();
            u.setUsername("gorevli");
            u.setPassword(com.example.demo.config.PasswordUtil.hashPassword("password"));
            u.setEmail("gorevli@test.com");
            u.setTcNo("22222222229");
            u.setRole(User.Role.Çalışan);
            return userRepository.save(u);
        });

        employee.setPassword(com.example.demo.config.PasswordUtil.hashPassword("password"));
        userRepository.save(employee);

        admin = userRepository.findByUsername("admin").orElseGet(() -> {
            User u = new User();
            u.setUsername("admin");
            u.setPassword(com.example.demo.config.PasswordUtil.hashPassword("password"));
            u.setEmail("admin@test.com");
            u.setTcNo("11111111119");
            u.setRole(User.Role.Admin);
            return userRepository.save(u);
        });

        admin.setPassword(com.example.demo.config.PasswordUtil.hashPassword("password"));
        userRepository.save(admin);

        desk = deskRepository.findAll().stream().findFirst().orElseGet(() -> {
            Desk d = new Desk();
            d.setName("Test Masası 99");
            d.setCapacity(4);
            d.setLocation("Test Salonu");
            return deskRepository.save(d);
        });

        studentSession = new MockHttpSession();
        studentSession.setAttribute("loggedInUser", student);

        employeeSession = new MockHttpSession();
        employeeSession.setAttribute("loggedInUser", employee);

        adminSession = new MockHttpSession();
        adminSession.setAttribute("loggedInUser", admin);
    }

    
    
    

    @Test
    void testScenario1_UserLogin() throws Exception {
        
        mockMvc.perform(post("/login")
                        .param("username", "sude")
                        .param("password", "password"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/user/dashboard"));

        
        mockMvc.perform(post("/login")
                        .param("username", "sude")
                        .param("password", "wrongpassword"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"))
                .andExpect(model().attributeExists("error"));
    }

    @Test
    void testScenario2_RoleBasedAuthorization() throws Exception {
        
        mockMvc.perform(get("/admin/dashboard")
                        .session(studentSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        
        mockMvc.perform(get("/employee/dashboard")
                        .session(studentSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        
        mockMvc.perform(get("/user/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void testScenario3_BookAdd() throws Exception {
        
        mockMvc.perform(post("/employee/book/save")
                        .session(employeeSession)
                        .param("name", "Test Kitap Ekleme")
                        .param("stock", "5")
                        .param("publisher", "Test Yayınları")
                        .param("publishDate", "2026")
                        .param("summary", "Eklenen kitap test özeti.")
                        .param("authorName", "Yazar Isık"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/employee/dashboard?tab=books_list"));

        
        List<Book> books = bookRepository.findAll().stream()
                .filter(b -> b.getName().equals("Test Kitap Ekleme"))
                .collect(Collectors.toList());
        assertFalse(books.isEmpty());
        assertEquals("Yazar", books.get(0).getAuthor().getAuthorName());
        assertEquals("Isık", books.get(0).getAuthor().getAuthorSurname());
        assertEquals(5, books.get(0).getStock());
    }

    @Test
    void testScenario4_BookUpdateAndDelete() throws Exception {
        
        Book book = new Book();
        book.setName("Eski Kitap Adı");
        book.setStock(2);
        book = bookRepository.save(book);

        
        mockMvc.perform(post("/employee/book/save")
                        .session(employeeSession)
                        .param("id", book.getId().toString())
                        .param("name", "Yeni Kitap Adı")
                        .param("stock", "10")
                        .param("publisher", "Yeni Yayınevi")
                        .param("authorName", "Yeni Yazar"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/employee/dashboard?tab=books_list"));

        Book updated = bookRepository.findById(book.getId()).orElse(null);
        assertNotNull(updated);
        assertEquals("Yeni Kitap Adı", updated.getName());
        assertEquals(10, updated.getStock());

        
        mockMvc.perform(get("/employee/book/delete/" + book.getId())
                        .session(employeeSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/employee/dashboard?tab=books_list"));

        assertFalse(bookRepository.findById(book.getId()).isPresent());
    }

    @Test
    void testScenario5_BorrowBookRequest() throws Exception {
        
        Book book = new Book();
        book.setName("Ödünç Testi");
        book.setStock(1);
        final Book savedBook = bookRepository.save(book);

        
        mockMvc.perform(post("/user/loan/request/" + savedBook.getId())
                        .session(studentSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/user/dashboard?tab=status"));

        
        List<Loan> myLoans = loanRepository.findAll().stream()
                .filter(l -> l.getUser().getId().equals(student.getId()) && l.getBook().getId().equals(savedBook.getId()))
                .collect(Collectors.toList());
        assertFalse(myLoans.isEmpty());
        assertEquals(Loan.LoanStatus.Beklemede, myLoans.get(0).getStatus());
    }

    @Test
    void testScenario6_ReturnBookProcess() throws Exception {
        
        Book book = new Book();
        book.setName("İade Testi");
        book.setStock(1); 
        book = bookRepository.save(book);

        
        Loan loan = new Loan();
        loan.setUser(student);
        loan.setBook(book);
        loan.setLoanDate(LocalDate.now().minusDays(5));
        loan.setDueDate(LocalDate.now().plusDays(10)); 
        loan.setStatus(Loan.LoanStatus.Ödünç_Verildi);
        loan = loanRepository.save(loan);

        
        mockMvc.perform(post("/employee/loan/return/" + loan.getId())
                        .session(employeeSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/employee/dashboard?tab=requests"));

        
        Loan returnedLoan = loanRepository.findById(loan.getId()).orElse(null);
        assertNotNull(returnedLoan);
        assertEquals(Loan.LoanStatus.İade_Edildi, returnedLoan.getStatus());
        assertEquals(2, returnedLoan.getBook().getStock());
    }

    @Test
    void testScenario7_DeskReservationFlow() throws Exception {
        
        mockMvc.perform(post("/user/desk/reserve")
                        .session(studentSession)
                        .param("deskId", desk.getId().toString())
                        .param("reservationDate", LocalDate.now().plusDays(1).toString())
                        .param("startTime", "09:00")
                        .param("useCount", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/user/dashboard?tab=desks"));

        
        List<DeskReservation> reservations = deskReservationRepository.findByUserId(student.getId());
        assertFalse(reservations.isEmpty());
        DeskReservation latest = reservations.get(reservations.size() - 1);
        assertEquals(DeskReservation.ReservationStatus.Beklemede, latest.getStatus());

        
        mockMvc.perform(post("/employee/desk/reservation/approve/" + latest.getId())
                        .session(employeeSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/employee/dashboard?tab=reservations"));

        DeskReservation updated = deskReservationRepository.findById(latest.getId()).orElse(null);
        assertNotNull(updated);
        assertEquals(DeskReservation.ReservationStatus.Onaylandı, updated.getStatus());
    }

    @Test
    void testScenario8_FineCalculationFlow() throws Exception {
        
        DeskReservation reservation = new DeskReservation();
        reservation.setUser(student);
        reservation.setDesk(desk);
        reservation.setReservationDate(LocalDate.now());
        reservation.setStartTime("11:00");
        reservation.setEndTime("13:00");
        reservation.setStatus(DeskReservation.ReservationStatus.Onaylandı);
        reservation.setAttendanceStatus(DeskReservation.AttendanceStatus.Belirtilmedi);
        final DeskReservation savedReservation = deskReservationRepository.save(reservation);

        
        mockMvc.perform(post("/employee/desk/reservation/no-show/" + savedReservation.getId())
                        .session(employeeSession))
                .andExpect(status().is3xxRedirection());

        
        List<Fine> fines = fineRepository.findAll().stream()
                .filter(f -> f.getUser().getId().equals(student.getId()) && f.getDeskReservation() != null && f.getDeskReservation().getId().equals(savedReservation.getId()))
                .collect(Collectors.toList());
        assertFalse(fines.isEmpty());
        assertEquals(0, BigDecimal.valueOf(20.00).compareTo(fines.get(0).getAmount()));

        
        Book book = new Book();
        book.setName("Geciken Ceza Kitabı");
        book.setStock(1);
        final Book savedBook = bookRepository.save(book);

        Loan loan = new Loan();
        loan.setUser(student);
        loan.setBook(savedBook);
        loan.setLoanDate(LocalDate.now().minusDays(15));
        loan.setDueDate(LocalDate.now().minusDays(4)); 
        loan.setStatus(Loan.LoanStatus.Ödünç_Verildi);
        final Loan savedLoan = loanRepository.save(loan);

        
        mockMvc.perform(post("/employee/fine/pay/" + (-savedLoan.getId()))
                        .session(employeeSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/employee/dashboard?tab=penalties"));

        
        List<Fine> bookFines = fineRepository.findAll().stream()
                .filter(f -> f.getUser().getId().equals(student.getId()) && f.getLoan() != null && f.getLoan().getId().equals(savedLoan.getId()))
                .collect(Collectors.toList());
        assertFalse(bookFines.isEmpty());
        assertEquals(0, BigDecimal.valueOf(40.00).compareTo(bookFines.get(0).getAmount()));
        assertTrue(bookFines.get(0).isPaid()); 

        
        mockMvc.perform(post("/employee/loan/return/" + savedLoan.getId())
                        .session(employeeSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/employee/dashboard?tab=requests"));
    }

    @Test
    void testScenario9_BookSearchAndFiltering() throws Exception {
        
        Book b1 = new Book();
        b1.setName("Nutuk");
        b1.setStock(1);
        bookRepository.save(b1);

        Book b2 = new Book();
        b2.setName("Sefiller");
        b2.setStock(1);
        bookRepository.save(b2);

        
        mockMvc.perform(get("/user/dashboard")
                        .session(studentSession)
                        .param("tab", "browse")
                        .param("search", "Nutuk"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("books"))
                .andExpect(model().attribute("searchQuery", "Nutuk"))
                .andDo(result -> {
                    @SuppressWarnings("unchecked")
                    List<Book> list = (List<Book>) result.getModelAndView().getModel().get("books");
                    assertTrue(list.stream().anyMatch(b -> b.getName().equals("Nutuk")));
                    assertFalse(list.stream().anyMatch(b -> b.getName().equals("Sefiller")));
                });
    }

    
    
    

    @Test
    void testScenario10_MarkAttendanceGeldi() throws Exception {
        DeskReservation reservation = new DeskReservation();
        reservation.setUser(student);
        reservation.setDesk(desk);
        reservation.setReservationDate(LocalDate.now());
        reservation.setStartTime("13:00");
        reservation.setEndTime("15:00");
        reservation.setStatus(DeskReservation.ReservationStatus.Onaylandı);
        reservation.setAttendanceStatus(DeskReservation.AttendanceStatus.Belirtilmedi);
        reservation = deskReservationRepository.save(reservation);

        mockMvc.perform(post("/employee/desk/reservation/attend/" + reservation.getId())
                        .session(employeeSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/employee/dashboard?tab=reservations"));

        DeskReservation updated = deskReservationRepository.findById(reservation.getId()).orElse(null);
        assertNotNull(updated);
        assertEquals(DeskReservation.AttendanceStatus.Geldi, updated.getAttendanceStatus());
    }

    @Test
    void testScenario11_ReturnLoanWithUnpaidFineFails() throws Exception {
        Book book = new Book();
        book.setName("Engelli İade Kitabı");
        book.setStock(2);
        book = bookRepository.save(book);

        Loan loan = new Loan();
        loan.setUser(student);
        loan.setBook(book);
        loan.setLoanDate(LocalDate.now().minusDays(20));
        loan.setDueDate(LocalDate.now().minusDays(5));
        loan.setStatus(Loan.LoanStatus.Ödünç_Verildi);
        loan = loanRepository.save(loan);

        Fine fine = new Fine();
        fine.setUser(student);
        fine.setLoan(loan);
        fine.setAmount(BigDecimal.valueOf(50.00));
        fine.setPaid(false);
        fineRepository.save(fine);

        
        mockMvc.perform(post("/employee/loan/return/" + loan.getId())
                        .session(employeeSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/employee/dashboard?tab=requests"))
                .andExpect(flash().attributeExists("error"));

        Loan updatedLoan = loanRepository.findById(loan.getId()).orElse(null);
        assertNotNull(updatedLoan);
        assertEquals(Loan.LoanStatus.Ödünç_Verildi, updatedLoan.getStatus());
    }
}
