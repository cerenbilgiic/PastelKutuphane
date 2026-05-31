package com.example.demo.controller;

import com.example.demo.entity.Author;
import com.example.demo.entity.Book;
import com.example.demo.entity.Fine;
import com.example.demo.entity.Loan;
import com.example.demo.entity.User;
import com.example.demo.entity.Desk;
import com.example.demo.entity.DeskReservation;
import com.example.demo.repository.AuthorRepository;
import com.example.demo.repository.BookRepository;
import com.example.demo.repository.FineRepository;
import com.example.demo.repository.LoanRepository;
import com.example.demo.repository.UserRepository;
import com.example.demo.repository.DeskRepository;
import com.example.demo.repository.DeskReservationRepository;
import com.example.demo.service.LoanService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/employee")
public class EmployeeController {

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private AuthorRepository authorRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private LoanRepository loanRepository;

    @Autowired
    private FineRepository fineRepository;

    @Autowired
    private LoanService loanService;

    @Autowired
    private DeskRepository deskRepository;

    @Autowired
    private DeskReservationRepository deskReservationRepository;

    @GetMapping("/dashboard")
    public String showEmployeeDashboard(@RequestParam(defaultValue = "books") String tab,
                                        @RequestParam(required = false) Long editId,
                                        HttpSession session, Model model) {
        User loggedInUser = (User) session.getAttribute("loggedInUser");
        if (loggedInUser == null || loggedInUser.getRole() != User.Role.Çalışan) {
            return "redirect:/login";
        }

        model.addAttribute("employeeUser", loggedInUser);
        model.addAttribute("activeTab", tab);

        if (editId != null) {
            if ("books_list".equals(tab) || "books".equals(tab)) {
                bookRepository.findById(editId).ifPresent(b -> {
                    model.addAttribute("editBook", b);
                    if (b.getAuthor() != null) {
                        model.addAttribute("editAuthorName", b.getAuthor().getAuthorName() + " " + b.getAuthor().getAuthorSurname());
                    }
                });
            } else if ("members_list".equals(tab) || "members".equals(tab)) {
                userRepository.findById(editId).ifPresent(m -> model.addAttribute("editMember", m));
            } else if ("desks_list".equals(tab) || "desks".equals(tab)) {
                deskRepository.findById(editId).ifPresent(d -> model.addAttribute("editDesk", d));
            }
        }

        model.addAttribute("books", bookRepository.findAll());

        List<User> members = userRepository.findAll().stream()
                .filter(u -> u.getRole() == User.Role.Kullanıcı)
                .collect(Collectors.toList());
        model.addAttribute("members", members);

        model.addAttribute("loans", loanRepository.findAll());

        List<Fine> allFines = fineRepository.findAll();
        List<Loan> allActiveOverdueLoans = loanRepository.findAll().stream()
                .filter(l -> l.getStatus() == Loan.LoanStatus.Ödünç_Verildi &&
                        l.getDueDate() != null &&
                        LocalDate.now().isAfter(l.getDueDate()))
                .collect(Collectors.toList());

        for (Loan overdueLoan : allActiveOverdueLoans) {
            long gecikenGun = java.time.temporal.ChronoUnit.DAYS.between(overdueLoan.getDueDate(), LocalDate.now());
            if (gecikenGun > 0) {
                boolean alreadyHasFine = allFines.stream()
                        .anyMatch(f -> f.getLoan() != null && f.getLoan().getId().equals(overdueLoan.getId()));
                
                if (!alreadyHasFine) {
                    Fine dynamicFine = new Fine();
                    dynamicFine.setId(-overdueLoan.getId()); 
                    dynamicFine.setLoan(overdueLoan);
                    dynamicFine.setUser(overdueLoan.getUser());
                    dynamicFine.setAmount(java.math.BigDecimal.valueOf(gecikenGun * 10.0));
                    dynamicFine.setPaid(false);
                    allFines.add(dynamicFine);
                }
            }
        }
        model.addAttribute("fines", allFines);

        Set<Long> membersWithFines = new HashSet<>();
        fineRepository.findAll().stream()
                .filter(f -> !f.isPaid() && f.getUser() != null)
                .forEach(f -> membersWithFines.add(f.getUser().getId()));
                
        loanRepository.findAll().stream()
                .filter(l -> l.getStatus() == Loan.LoanStatus.Ödünç_Verildi &&
                        l.getDueDate() != null &&
                        LocalDate.now().isAfter(l.getDueDate()) &&
                        l.getUser() != null)
                .forEach(l -> membersWithFines.add(l.getUser().getId()));

        model.addAttribute("membersWithFines", membersWithFines);

        model.addAttribute("desks", deskRepository.findAll());
        model.addAttribute("reservations", deskReservationRepository.findAll());

        List<Loan> pendingLoans = loanRepository.findAll().stream()
                .filter(l -> l.getStatus() == Loan.LoanStatus.Beklemede)
                .collect(Collectors.toList());

        List<DeskReservation> pendingReservations = deskReservationRepository.findAll().stream()
                .filter(r -> r.getStatus() == DeskReservation.ReservationStatus.Beklemede)
                .collect(Collectors.toList());

        model.addAttribute("pendingLoansNotif", pendingLoans);
        model.addAttribute("pendingReservationsNotif", pendingReservations);
        
        int totalPending = pendingLoans.size() + pendingReservations.size();
        model.addAttribute("totalPendingCount", totalPending);

        Integer lastSeenPendingCount = (Integer) session.getAttribute("lastSeenPendingCount_" + loggedInUser.getId());
        if (lastSeenPendingCount == null) {
            lastSeenPendingCount = 0;
        }

        if ("requests".equals(tab) || "reservations".equals(tab)) {
            lastSeenPendingCount = totalPending;
            session.setAttribute("lastSeenPendingCount_" + loggedInUser.getId(), lastSeenPendingCount);
        }

        int unreadPendingCount = Math.max(0, totalPending - lastSeenPendingCount);
        model.addAttribute("unreadPendingCount", unreadPendingCount);

        return "employee_dashboard";
    }

    @PostMapping("/book/save")
    public String saveBook(@ModelAttribute Book book,
                           @RequestParam(value = "authorName", required = false) String authorStr,
                           @RequestParam(required = false) Long id,
                           @RequestParam(value = "imageFile", required = false) MultipartFile imageFile) {
        Author dbAuthor = null;
        if (authorStr != null && !authorStr.trim().isEmpty()) {
            authorStr = authorStr.trim();
            String name = "";
            String surname = "";
            int spaceIdx = authorStr.lastIndexOf(' ');
            if (spaceIdx != -1) {
                name = authorStr.substring(0, spaceIdx).trim();
                surname = authorStr.substring(spaceIdx + 1).trim();
            } else {
                name = authorStr;
            }

            final String finalName = name;
            final String finalSurname = surname;
            dbAuthor = authorRepository.findByAuthorNameAndAuthorSurname(finalName, finalSurname)
                    .orElseGet(() -> {
                        Author newAuthor = new Author();
                        newAuthor.setAuthorName(finalName);
                        newAuthor.setAuthorSurname(finalSurname);
                        return authorRepository.save(newAuthor);
                    });
        }

        String savedImagePath = null;
        if (imageFile != null && !imageFile.isEmpty()) {
            try {
                String uploadsDir = "uploads";
                java.io.File uploadDirDemo = new java.io.File("demo/uploads");
                if (uploadDirDemo.exists() && uploadDirDemo.isDirectory()) {
                    uploadsDir = "demo/uploads";
                } else {
                    java.io.File uploadDirFile = new java.io.File(uploadsDir);
                    if (!uploadDirFile.exists()) {
                        uploadDirFile.mkdirs();
                    }
                }
                String originalFileName = imageFile.getOriginalFilename();
                String fileExtension = "";
                if (originalFileName != null && originalFileName.contains(".")) {
                    fileExtension = originalFileName.substring(originalFileName.lastIndexOf("."));
                } else {
                    fileExtension = ".jpg";
                }
                String newFileName = java.util.UUID.randomUUID().toString() + fileExtension;
                java.nio.file.Path path = java.nio.file.Paths.get(uploadsDir, newFileName);
                java.nio.file.Files.write(path, imageFile.getBytes());
                savedImagePath = "/uploads/" + newFileName;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        if (id != null) {
            Book existing = bookRepository.findById(id).orElse(null);
            if (existing != null) {
                existing.setName(book.getName());
                existing.setAuthor(dbAuthor);
                existing.setStock(book.getStock());
                existing.setPublisher(book.getPublisher());
                existing.setPublishDate(book.getPublishDate());
                existing.setSummary(book.getSummary());
                
                if (savedImagePath != null) {
                    existing.setImageUrl(savedImagePath);
                } else if (book.getImageUrl() != null && !book.getImageUrl().trim().isEmpty()) {
                    existing.setImageUrl(book.getImageUrl().trim());
                } else {
                    existing.setImageUrl(""); 
                }
                
                bookRepository.save(existing);
            }
        } else {
            book.setAuthor(dbAuthor);
            if (savedImagePath != null) {
                book.setImageUrl(savedImagePath);
            }
            bookRepository.save(book);
        }
        return "redirect:/employee/dashboard?tab=books_list";
    }

    @GetMapping("/book/delete/{id}")
    public String deleteBook(@PathVariable Long id) {
        bookRepository.deleteById(id);
        return "redirect:/employee/dashboard?tab=books_list";
    }

    @PostMapping("/member/save")
    public String saveMember(@ModelAttribute User member, @RequestParam(required = false) Long id, org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        String tcNo = member.getTcNo();
        if (tcNo == null || !tcNo.trim().matches("\\d{11}")) {
            redirectAttributes.addFlashAttribute("error", "Hata: TC Kimlik Numarası 11 haneli ve sayısal olmalıdır! ❌");
            return "redirect:/employee/dashboard?tab=members";
        }
        member.setTcNo(tcNo.trim());

        if (id != null) {
            User existing = userRepository.findById(id).orElse(null);
            if (existing != null) {
                java.util.Optional<User> uByU = userRepository.findByUsername(member.getUsername().trim());
                if (uByU.isPresent() && !uByU.get().getId().equals(id)) {
                    redirectAttributes.addFlashAttribute("error", "Hata: Bu kullanıcı adı başka bir üye tarafından kullanılıyor! ❌");
                    return "redirect:/employee/dashboard?tab=members";
                }
                java.util.Optional<User> uByE = userRepository.findByEmail(member.getEmail().trim());
                if (uByE.isPresent() && !uByE.get().getId().equals(id)) {
                    redirectAttributes.addFlashAttribute("error", "Hata: Bu e-posta adresi başka bir üye tarafından kullanılıyor! ❌");
                    return "redirect:/employee/dashboard?tab=members";
                }
                java.util.Optional<User> uByT = userRepository.findByTcNo(member.getTcNo());
                if (uByT.isPresent() && !uByT.get().getId().equals(id)) {
                    redirectAttributes.addFlashAttribute("error", "Hata: Bu TC Kimlik Numarası başka bir üye tarafından kullanılıyor! ❌");
                    return "redirect:/employee/dashboard?tab=members";
                }

                existing.setFirstName(member.getFirstName().trim());
                existing.setLastName(member.getLastName().trim());
                existing.setEmail(member.getEmail().trim());
                existing.setUsername(member.getUsername().trim());
                if (member.getPassword() != null && !member.getPassword().trim().isEmpty()) {
                    existing.setPassword(com.example.demo.config.PasswordUtil.hashPassword(member.getPassword()));
                }
                userRepository.save(existing);
                redirectAttributes.addFlashAttribute("success", "Üye bilgileri başarıyla güncellendi! 💾");
            }
        } else {
            if (userRepository.findByUsername(member.getUsername().trim()).isPresent()) {
                redirectAttributes.addFlashAttribute("error", "Hata: Bu kullanıcı adı zaten kullanımda! ❌");
                return "redirect:/employee/dashboard?tab=members";
            }
            if (userRepository.findByEmail(member.getEmail().trim()).isPresent()) {
                redirectAttributes.addFlashAttribute("error", "Hata: Bu e-posta adresi zaten kayıtlı! ❌");
                return "redirect:/employee/dashboard?tab=members";
            }
            if (userRepository.findByTcNo(member.getTcNo()).isPresent()) {
                redirectAttributes.addFlashAttribute("error", "Hata: Bu TC Kimlik Numarası zaten kayıtlı! ❌");
                return "redirect:/employee/dashboard?tab=members";
            }

            member.setUsername(member.getUsername().trim());
            member.setEmail(member.getEmail().trim());
            member.setFirstName(member.getFirstName().trim());
            member.setLastName(member.getLastName().trim());
            member.setPassword(com.example.demo.config.PasswordUtil.hashPassword(member.getPassword()));
            member.setRole(User.Role.Kullanıcı);
            member.setMaxAllowedBooks(3);
            userRepository.save(member);
            redirectAttributes.addFlashAttribute("success", "Yeni üye başarıyla kaydedildi! 🎉");
        }
        return "redirect:/employee/dashboard?tab=members_list";
    }

    @GetMapping("/member/delete/{id}")
    public String deleteMember(@PathVariable Long id) {
        userRepository.deleteById(id);
        return "redirect:/employee/dashboard?tab=members_list";
    }

    @PostMapping("/loan/approve/{id}")
    public String approveLoan(@PathVariable Long id, HttpSession session, org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        Loan loan = loanRepository.findById(id).orElse(null);
        User loggedInUser = (User) session.getAttribute("loggedInUser");
        if (loan != null) {
            if (loan.getBook().getStock() > 0) {
                loan.setStatus(Loan.LoanStatus.Ödünç_Verildi);
                loan.setDueDate(LocalDate.now().plusDays(14));
                if (loggedInUser != null) {
                    loan.setProcessedBy(loggedInUser.getFirstName() + " " + loggedInUser.getLastName());
                }

                Book book = loan.getBook();
                book.setStock(book.getStock() - 1);
                bookRepository.save(book);

                loanRepository.save(loan);
                redirectAttributes.addFlashAttribute("success", "Ödünç talebi başarıyla onaylandı! 📖");
            } else {
                redirectAttributes.addFlashAttribute("error", "Hata: Seçilen kitap ('" + loan.getBook().getName() + "') stokta kalmadığı için bu talebi onaylayamazsınız! ❌");
            }
        }
        return "redirect:/employee/dashboard?tab=requests";
    }

    @PostMapping("/loan/reject/{id}")
    public String rejectLoan(@PathVariable Long id, @RequestParam(value = "reason", required = false) String reason, HttpSession session, org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        Loan loan = loanRepository.findById(id).orElse(null);
        User loggedInUser = (User) session.getAttribute("loggedInUser");
        if (loan != null) {
            loan.setStatus(Loan.LoanStatus.Reddedildi);
            if (reason == null || reason.trim().isEmpty()) {
                reason = "Gerekçe belirtilmedi.";
            }
            loan.setRejectionReason(reason.trim());
            if (loggedInUser != null) {
                loan.setProcessedBy(loggedInUser.getFirstName() + " " + loggedInUser.getLastName());
            }
            loanRepository.save(loan);
            redirectAttributes.addFlashAttribute("success", "Ödünç talebi başarıyla reddedildi. ❌");
        }
        return "redirect:/employee/dashboard?tab=requests";
    }

    @PostMapping("/loan/return/{id}")
    public String returnLoan(@PathVariable Long id, HttpSession session, org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        User loggedInUser = (User) session.getAttribute("loggedInUser");
        Loan loan = loanRepository.findById(id).orElse(null);
        if (loan != null) {
            if (loan.isOverdue()) {
                boolean isFinePaid = fineRepository.findAll().stream()
                        .anyMatch(f -> f.getLoan() != null && f.getLoan().getId().equals(loan.getId()) && f.isPaid());
                
                if (!isFinePaid) {
                    long gecikenGun = java.time.temporal.ChronoUnit.DAYS.between(loan.getDueDate(), LocalDate.now());
                    double cezaTutari = gecikenGun * 10.0;
                    redirectAttributes.addFlashAttribute("error", 
                        "Hata: Bu kitabın gecikme cezası (" + cezaTutari + " TL) bulunmaktadır! Lütfen önce Cezalar sekmesinden ödemeyi tahsil edin. 💳");
                    return "redirect:/employee/dashboard?tab=requests";
                }
            }
        }

        try {
            loanService.returnBook(id);
            Loan updatedLoan = loanRepository.findById(id).orElse(null);
            if (updatedLoan != null && loggedInUser != null) {
                updatedLoan.setProcessedBy(loggedInUser.getFirstName() + " " + loggedInUser.getLastName());
                loanRepository.save(updatedLoan);
            }
            redirectAttributes.addFlashAttribute("success", "Kitap başarıyla iade alındı ve onaylandı! 📥");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Hata: İade alınırken bir problem oluştu! ❌");
        }
        return "redirect:/employee/dashboard?tab=requests";
    }

    @PostMapping("/fine/pay/{id}")
    public String payFine(@PathVariable Long id) {
        if (id < 0) {
            Long loanId = -id;
            Loan loan = loanRepository.findById(loanId).orElse(null);
            if (loan != null) {
                Fine fine = new Fine();
                fine.setLoan(loan);
                fine.setUser(loan.getUser());
                long gecikenGun = java.time.temporal.ChronoUnit.DAYS.between(loan.getDueDate(), LocalDate.now());
                fine.setAmount(java.math.BigDecimal.valueOf(gecikenGun * 10.0));
                fine.setPaid(true);
                fineRepository.save(fine);
            }
        } else {
            Fine fine = fineRepository.findById(id).orElse(null);
            if (fine != null) {
                fine.setPaid(true);
                fineRepository.save(fine);
            }
        }
        return "redirect:/employee/dashboard?tab=penalties";
    }

    // --- MASA CRUD ---
    @PostMapping("/desk/save")
    public String saveDesk(@ModelAttribute Desk desk, @RequestParam(required = false) Long id, org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        if (desk.getName() == null || desk.getName().trim().isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Hata: Masa adı boş olamaz! ❌");
            return "redirect:/employee/dashboard?tab=desks";
        }
        if (desk.getCapacity() <= 0) {
            redirectAttributes.addFlashAttribute("error", "Hata: Masa kapasitesi en az 1 olmalıdır! ❌");
            return "redirect:/employee/dashboard?tab=desks";
        }

        if (id != null) {
            Desk existing = deskRepository.findById(id).orElse(null);
            if (existing != null) {
                java.util.Optional<Desk> dByName = deskRepository.findByName(desk.getName().trim());
                if (dByName.isPresent() && !dByName.get().getId().equals(id)) {
                    redirectAttributes.addFlashAttribute("error", "Hata: Bu masa adı zaten kullanımda! ❌");
                    return "redirect:/employee/dashboard?tab=desks";
                }
                existing.setName(desk.getName().trim());
                existing.setCapacity(desk.getCapacity());
                existing.setLocation(desk.getLocation().trim());
                existing.setDescription(desk.getDescription().trim());
                deskRepository.save(existing);
                redirectAttributes.addFlashAttribute("success", "Masa başarıyla güncellendi! 💾");
            }
        } else {
            if (deskRepository.findByName(desk.getName().trim()).isPresent()) {
                redirectAttributes.addFlashAttribute("error", "Hata: Bu masa adı zaten mevcut! ❌");
                return "redirect:/employee/dashboard?tab=desks";
            }
            desk.setName(desk.getName().trim());
            desk.setLocation(desk.getLocation().trim());
            desk.setDescription(desk.getDescription().trim());
            deskRepository.save(desk);
            redirectAttributes.addFlashAttribute("success", "Yeni masa başarıyla eklendi! 🎉");
        }
        return "redirect:/employee/dashboard?tab=desks_list";
    }

    @GetMapping("/desk/delete/{id}")
    public String deleteDesk(@PathVariable Long id, org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        try {
            deskRepository.deleteById(id);
            redirectAttributes.addFlashAttribute("success", "Masa başarıyla silindi! 🗑️");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Hata: Bu masa silinemedi! ❌");
        }
        return "redirect:/employee/dashboard?tab=desks_list";
    }

    @PostMapping("/desk/reservation/approve/{id}")
    public String approveDeskReservation(@PathVariable Long id, HttpSession session, org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        DeskReservation reservation = deskReservationRepository.findById(id).orElse(null);
        User loggedInUser = (User) session.getAttribute("loggedInUser");
        if (reservation != null) {
            reservation.setStatus(DeskReservation.ReservationStatus.Onaylandı);
            if (loggedInUser != null) {
                reservation.setProcessedBy(loggedInUser.getFirstName() + " " + loggedInUser.getLastName());
            }
            deskReservationRepository.save(reservation);
            redirectAttributes.addFlashAttribute("success", "Masa rezervasyon talebi başarıyla onaylandı! ✔️");
        }
        return "redirect:/employee/dashboard?tab=reservations";
    }

    @PostMapping("/desk/reservation/reject/{id}")
    public String rejectDeskReservation(@PathVariable Long id, @RequestParam(value = "reason", required = false) String reason, HttpSession session, org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        DeskReservation reservation = deskReservationRepository.findById(id).orElse(null);
        User loggedInUser = (User) session.getAttribute("loggedInUser");
        if (reservation != null) {
            reservation.setStatus(DeskReservation.ReservationStatus.Reddedildi);
            if (reason == null || reason.trim().isEmpty()) {
                reason = "Gerekçe belirtilmedi.";
            }
            reservation.setRejectionReason(reason.trim());
            if (loggedInUser != null) {
                reservation.setProcessedBy(loggedInUser.getFirstName() + " " + loggedInUser.getLastName());
            }
            deskReservationRepository.save(reservation);
            redirectAttributes.addFlashAttribute("success", "Masa rezervasyon talebi reddedildi! ❌");
        }
        return "redirect:/employee/dashboard?tab=reservations";
    }

    @PostMapping("/desk/reservation/attend/{id}")
    public String attendDeskReservation(@PathVariable Long id, org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        DeskReservation reservation = deskReservationRepository.findById(id).orElse(null);
        if (reservation != null) {
            reservation.setAttendanceStatus(DeskReservation.AttendanceStatus.Geldi);
            deskReservationRepository.save(reservation);
            redirectAttributes.addFlashAttribute("success", "Kullanıcının masaya katılımı 'GELDİ' olarak işaretlendi. ✔️");
        }
        return "redirect:/employee/dashboard?tab=reservations";
    }

    @PostMapping("/desk/reservation/no-show/{id}")
    public String noShowDeskReservation(@PathVariable Long id, org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        DeskReservation reservation = deskReservationRepository.findById(id).orElse(null);
        if (reservation != null) {
            reservation.setAttendanceStatus(DeskReservation.AttendanceStatus.Gelmedi);
            deskReservationRepository.save(reservation);

            Fine fine = new Fine();
            fine.setUser(reservation.getUser());
            fine.setDeskReservation(reservation);
            fine.setAmount(java.math.BigDecimal.valueOf(20.00));
            fine.setPaid(false);
            fineRepository.save(fine);

            redirectAttributes.addFlashAttribute("error", "Kullanıcı masaya gelmedi olarak işaretlendi ve 20 TL ceza yansıtıldı! ❌");
        }
        return "redirect:/employee/dashboard?tab=reservations";
    }

    @PostMapping("/notifications/read")
    @ResponseBody
    public String markNotificationsAsRead(HttpSession session) {
        User loggedInUser = (User) session.getAttribute("loggedInUser");
        if (loggedInUser != null && loggedInUser.getRole() == User.Role.Çalışan) {
            List<Loan> pendingLoans = loanRepository.findAll().stream()
                    .filter(l -> l.getStatus() == Loan.LoanStatus.Beklemede)
                    .collect(Collectors.toList());

            List<DeskReservation> pendingReservations = deskReservationRepository.findAll().stream()
                    .filter(r -> r.getStatus() == DeskReservation.ReservationStatus.Beklemede)
                    .collect(Collectors.toList());

            int totalPending = pendingLoans.size() + pendingReservations.size();
            session.setAttribute("lastSeenPendingCount_" + loggedInUser.getId(), totalPending);
        }
        return "OK";
    }
}
