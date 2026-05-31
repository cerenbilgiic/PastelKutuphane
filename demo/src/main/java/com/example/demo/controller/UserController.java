package com.example.demo.controller;

import com.example.demo.entity.Book;
import com.example.demo.entity.Fine;
import com.example.demo.entity.Loan;
import com.example.demo.entity.User;
import com.example.demo.entity.Desk;
import com.example.demo.entity.DeskReservation;
import com.example.demo.repository.BookRepository;
import com.example.demo.repository.FineRepository;
import com.example.demo.repository.LoanRepository;
import com.example.demo.repository.DeskRepository;
import com.example.demo.repository.DeskReservationRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/user")
public class UserController {

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private LoanRepository loanRepository;

    @Autowired
    private FineRepository fineRepository;

    @Autowired
    private DeskRepository deskRepository;

    @Autowired
    private DeskReservationRepository deskReservationRepository;

    @GetMapping("/dashboard")
    public String showUserDashboard(@RequestParam(defaultValue = "browse") String tab,
                                    @RequestParam(required = false) String search,
                                    HttpSession session, Model model) {
        User loggedInUser = (User) session.getAttribute("loggedInUser");
        if (loggedInUser == null || loggedInUser.getRole() != User.Role.Kullanıcı) {
            return "redirect:/login";
        }

        model.addAttribute("studentUser", loggedInUser);
        model.addAttribute("activeTab", tab);

        
        List<Book> books;
        if (search != null && !search.trim().isEmpty()) {
            String query = search.trim().toLowerCase();
            books = bookRepository.findAll().stream()
                    .filter(b -> b.getName().toLowerCase().contains(query) ||
                            (b.getAuthor() != null && ((b.getAuthor().getAuthorName() != null && b.getAuthor().getAuthorName().toLowerCase().contains(query)) ||
                                                       (b.getAuthor().getAuthorSurname() != null && b.getAuthor().getAuthorSurname().toLowerCase().contains(query)))) ||
                            (b.getCategory() != null && b.getCategory().getCategoryName() != null && b.getCategory().getCategoryName().toLowerCase().contains(query)))
                    .collect(Collectors.toList());
            model.addAttribute("searchQuery", search.trim());
        } else {
            books = bookRepository.findAll();
            model.addAttribute("searchQuery", "");
        }
        model.addAttribute("books", books);

        
        List<Loan> myLoans = loanRepository.findAll().stream()
                .filter(l -> l.getUser().getId().equals(loggedInUser.getId()))
                .collect(Collectors.toList());
        model.addAttribute("myLoans", myLoans);

        
        List<Fine> myFines = fineRepository.findAll().stream()
                .filter(f -> f.getUser().getId().equals(loggedInUser.getId()))
                .collect(Collectors.toList());

        
        List<Loan> myOverdueLoans = loanRepository.findAll().stream()
                .filter(l -> l.getUser() != null && l.getUser().getId().equals(loggedInUser.getId()) &&
                        l.getStatus() == Loan.LoanStatus.Ödünç_Verildi &&
                        l.getDueDate() != null &&
                        LocalDate.now().isAfter(l.getDueDate()))
                .collect(Collectors.toList());

        for (Loan overdueLoan : myOverdueLoans) {
            long gecikenGun = java.time.temporal.ChronoUnit.DAYS.between(overdueLoan.getDueDate(), LocalDate.now());
            if (gecikenGun > 0) {
                
                boolean alreadyHasFine = myFines.stream()
                        .anyMatch(f -> f.getLoan() != null && f.getLoan().getId().equals(overdueLoan.getId()));
                
                if (!alreadyHasFine) {
                    Fine dynamicFine = new Fine();
                    dynamicFine.setId(-overdueLoan.getId()); 
                    dynamicFine.setLoan(overdueLoan);
                    dynamicFine.setUser(overdueLoan.getUser());
                    dynamicFine.setAmount(java.math.BigDecimal.valueOf(gecikenGun * 10.0));
                    dynamicFine.setPaid(false);
                    myFines.add(dynamicFine);
                }
            }
        }
        model.addAttribute("myFines", myFines);

        
        List<Loan> myNotifications = loanRepository.findAll().stream()
                .filter(l -> l.getUser() != null && l.getUser().getId().equals(loggedInUser.getId()) && 
                        l.getStatus() != null &&
                        (l.getStatus() == Loan.LoanStatus.Reddedildi || l.getStatus() == Loan.LoanStatus.İade_Edildi || l.getStatus() == Loan.LoanStatus.Ödünç_Verildi))
                .sorted((l1, l2) -> l2.getId().compareTo(l1.getId())) 
                .collect(Collectors.toList());
        model.addAttribute("myNotifications", myNotifications);

        
        List<DeskReservation> myDeskNotifications = deskReservationRepository.findByUserId(loggedInUser.getId()).stream()
                .filter(r -> r.getStatus() != null && 
                        (r.getStatus() == DeskReservation.ReservationStatus.Onaylandı || r.getStatus() == DeskReservation.ReservationStatus.Reddedildi))
                .sorted((r1, r2) -> r2.getId().compareTo(r1.getId()))
                .collect(Collectors.toList());
        model.addAttribute("myDeskNotifications", myDeskNotifications);

        
        model.addAttribute("desks", deskRepository.findAll());
        model.addAttribute("myReservations", deskReservationRepository.findByUserId(loggedInUser.getId()));

        
        java.util.Set<Long> occupiedDeskIds = deskReservationRepository.findAll().stream()
                .filter(r -> r.getStatus() == DeskReservation.ReservationStatus.Onaylandı &&
                             r.getReservationDate().equals(LocalDate.now()))
                .filter(r -> {
                    try {
                        java.time.LocalTime now = java.time.LocalTime.now();
                        java.time.LocalTime start = java.time.LocalTime.parse(r.getStartTime());
                        java.time.LocalTime end = java.time.LocalTime.parse(r.getEndTime());
                        return !now.isBefore(start) && !now.isAfter(end);
                    } catch(Exception e) {
                        return false;
                    }
                })
                .filter(r -> r.getDesk() != null)
                .map(r -> r.getDesk().getId())
                .collect(Collectors.toSet());
        model.addAttribute("occupiedDeskIds", occupiedDeskIds);

        
        int totalNotificationsCount = myNotifications.size() + myDeskNotifications.size();
        Integer lastSeenCount = (Integer) session.getAttribute("lastSeenNotificationCount_" + loggedInUser.getId());
        if (lastSeenCount == null) {
            lastSeenCount = 0;
        }

        if ("notifications".equals(tab)) {
            
            lastSeenCount = totalNotificationsCount;
            session.setAttribute("lastSeenNotificationCount_" + loggedInUser.getId(), lastSeenCount);
        }

        int newNotificationCount = Math.max(0, totalNotificationsCount - lastSeenCount);
        model.addAttribute("unreadNotificationCount", newNotificationCount);

        
        java.util.List<java.util.Map<String, Object>> bannerCandidates = new java.util.ArrayList<>();

        
        for (Loan loan : myLoans) {
            if (loan.isOverdue()) {
                java.util.Map<String, Object> banner = new java.util.HashMap<>();
                banner.put("id", loan.getId());
                banner.put("class", "alert-error");
                banner.put("style", "background: linear-gradient(135deg, #FFF0F2 0%, #FFE4E6 100%); border: 1.5px dashed var(--danger); color: var(--text-primary); animation: pulse 2.5s infinite;");
                banner.put("icon", "⚠️");
                banner.put("title", "Gecikme Cezası Bildirimi! 🛑");
                banner.put("message", "«" + (loan.getBook() != null ? loan.getBook().getName() : "Silinmiş Kitap") + "» kitabınızın teslim tarihi geçmiştir! Günlük 10 TL ceza birikmektedir. Biriken Ceza: " + loan.getAccumulatedFine() + " TL");
                banner.put("link", "/user/dashboard?tab=penalties");
                banner.put("btnText", "Cezalarımı Gör ➡️");
                banner.put("btnStyle", "background: linear-gradient(135deg, var(--danger), #FFB7B2); color: white;");
                bannerCandidates.add(banner);
            }
        }

        
        for (Loan loan : myLoans) {
            if (loan.isDueInOneDay()) {
                java.util.Map<String, Object> banner = new java.util.HashMap<>();
                banner.put("id", loan.getId());
                banner.put("class", "alert-warning");
                banner.put("style", "background: linear-gradient(135deg, #FFFDF0 0%, #FFF3CD 100%); border: 1.5px dashed #FFD54F; color: #856404; animation: pulse-warning 2.5s infinite;");
                banner.put("icon", "⚠️");
                banner.put("title", "Kitap İade Hatırlatması! ⏰");
                banner.put("message", "«" + (loan.getBook() != null ? loan.getBook().getName() : "Silinmiş Kitap") + "» kitabını teslim etmeniz için son 1 gün! Lütfen yarın sonuna kadar kütüphaneye iade edin.");
                banner.put("link", "/user/dashboard?tab=status");
                banner.put("btnText", "Durumumu Gör ➡️");
                banner.put("btnStyle", "background: linear-gradient(135deg, #FFD54F, #FFC107); color: #856404;");
                bannerCandidates.add(banner);
            }
        }

        
        if (!myNotifications.isEmpty()) {
            Loan notif = myNotifications.get(0);
            java.util.Map<String, Object> banner = new java.util.HashMap<>();
            banner.put("id", notif.getId());
            banner.put("link", "/user/dashboard?tab=notifications");
            banner.put("btnText", "Detayları Gör ➡️");
            
            if (notif.getStatus() == Loan.LoanStatus.Reddedildi) {
                banner.put("class", "alert-error");
                banner.put("style", "background: linear-gradient(135deg, #FFF0F2 0%, #FFE4E6 100%); border: 1.5px dashed var(--danger); color: var(--text-primary); animation: pulse 2.5s infinite;");
                banner.put("icon", "🔔");
                banner.put("title", "Ödünç Talebiniz Reddedildi!");
                banner.put("message", "Görevli tarafından «" + (notif.getBook() != null ? notif.getBook().getName() : "Silinmiş Kitap") + "» kitabı için ödünç talebiniz reddedildi.");
                banner.put("btnText", "Gerekçeyi Gör ➡️");
                banner.put("btnStyle", "background: linear-gradient(135deg, var(--danger), #FFB7B2); color: white;");
            } else if (notif.getStatus() == Loan.LoanStatus.Ödünç_Verildi && !notif.isDueInOneDay() && !notif.isOverdue()) {
                banner.put("class", "alert-success");
                banner.put("style", "background: linear-gradient(135deg, #F0F8FF 0%, #E6F2FF 100%); border: 1.5px dashed #AEC6CF; color: var(--text-primary); animation: pulse-blue 2.5s infinite;");
                banner.put("icon", "🎉");
                banner.put("title", "Ödünç Talebiniz Onaylandı!");
                banner.put("message", "«" + (notif.getBook() != null ? notif.getBook().getName() : "Silinmiş Kitap") + "» kitabını almak için kütüphaneye gidebilirsiniz.");
                banner.put("btnStyle", "background: linear-gradient(135deg, #AEC6CF, #B5C4F1); color: white;");
            } else if (notif.getStatus() == Loan.LoanStatus.İade_Edildi) {
                banner.put("class", "alert-success");
                banner.put("style", "background: linear-gradient(135deg, #F0FDF4 0%, #DCFCE7 100%); border: 1.5px dashed #86efac; color: var(--text-primary); animation: pulse-green 2.5s infinite;");
                banner.put("icon", "🎉");
                banner.put("title", "Kitap İadesi Onaylandı!");
                banner.put("message", "«" + (notif.getBook() != null ? notif.getBook().getName() : "Silinmiş Kitap") + "» kitabı başarıyla teslim alındı ve iadesi onaylandı.");
                banner.put("btnStyle", "background: linear-gradient(135deg, #86efac, #AEC6CF); color: #166534;");
            }
            if (banner.containsKey("class")) {
                bannerCandidates.add(banner);
            }
        }

        
        if (!myDeskNotifications.isEmpty()) {
            DeskReservation notif = myDeskNotifications.get(0);
            java.util.Map<String, Object> banner = new java.util.HashMap<>();
            banner.put("id", notif.getId());
            banner.put("link", "/user/dashboard?tab=notifications");
            banner.put("btnText", "Detayları Gör ➡️");
            
            if (notif.getStatus() == DeskReservation.ReservationStatus.Reddedildi) {
                banner.put("class", "alert-error");
                banner.put("style", "background: linear-gradient(135deg, #FFF0F2 0%, #FFE4E6 100%); border: 1.5px dashed var(--danger); color: var(--text-primary); animation: pulse 2.5s infinite;");
                banner.put("icon", "🔔");
                banner.put("title", "Masa Rezervasyonunuz Reddedildi!");
                banner.put("message", "Görevli tarafından «" + (notif.getDesk() != null ? notif.getDesk().getName() : "Silinmiş Masa") + "» masası için rezervasyon talebiniz reddedildi.");
                banner.put("btnText", "Gerekçeyi Gör ➡️");
                banner.put("btnStyle", "background: linear-gradient(135deg, var(--danger), #FFB7B2); color: white;");
            } else if (notif.getStatus() == DeskReservation.ReservationStatus.Onaylandı) {
                banner.put("class", "alert-success");
                banner.put("style", "background: linear-gradient(135deg, #F0FDF4 0%, #DCFCE7 100%); border: 1.5px dashed #86efac; color: var(--text-primary); animation: pulse-green 2.5s infinite;");
                banner.put("icon", "🎉");
                banner.put("title", "Masa Rezervasyonunuz Onaylandı!");
                banner.put("message", "«" + (notif.getDesk() != null ? notif.getDesk().getName() : "Silinmiş Masa") + "» masası için rezervasyonunuz onaylanmıştır. Saat: " + notif.getStartTime() + " - " + notif.getEndTime());
                banner.put("btnStyle", "background: linear-gradient(135deg, #86efac, #AEC6CF); color: #166534;");
            }
            if (banner.containsKey("class")) {
                bannerCandidates.add(banner);
            }
        }

        
        java.util.Map<String, Object> latestBanner = null;
        if (!bannerCandidates.isEmpty()) {
            bannerCandidates.sort((b1, b2) -> ((Long) b2.get("id")).compareTo((Long) b1.get("id")));
            latestBanner = bannerCandidates.get(0);
        }
        model.addAttribute("latestBanner", latestBanner);

        return "user_dashboard";
    }

    
    @PostMapping("/loan/request/{bookId}")
    public String requestBook(@PathVariable Long bookId, HttpSession session) {
        User loggedInUser = (User) session.getAttribute("loggedInUser");
        Book book = bookRepository.findById(bookId).orElse(null);

        if (loggedInUser != null && book != null && book.getStock() > 0) {
            Loan newLoan = new Loan();
            newLoan.setUser(loggedInUser);
            newLoan.setBook(book);
            newLoan.setLoanDate(LocalDate.now());
            newLoan.setStatus(Loan.LoanStatus.Beklemede); 

            loanRepository.save(newLoan);
        }
        return "redirect:/user/dashboard?tab=status";
    }

    
    @PostMapping("/loan/cancel/{loanId}")
    public String cancelLoanRequest(@PathVariable Long loanId, HttpSession session, org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        User loggedInUser = (User) session.getAttribute("loggedInUser");
        if (loggedInUser == null || loggedInUser.getRole() != User.Role.Kullanıcı) {
            return "redirect:/login";
        }

        Loan loan = loanRepository.findById(loanId).orElse(null);
        if (loan != null && loan.getUser().getId().equals(loggedInUser.getId()) && loan.getStatus() == Loan.LoanStatus.Beklemede) {
            loanRepository.delete(loan);
            redirectAttributes.addFlashAttribute("success", "Ödünç talebiniz başarıyla iptal edildi! ❌");
        } else {
            redirectAttributes.addFlashAttribute("error", "Talep iptal edilemedi veya bu işlem için yetkiniz yok! ⚠️");
        }
        return "redirect:/user/dashboard?tab=status";
    }

    
    @PostMapping("/desk/reserve")
    public String reserveDesk(@RequestParam Long deskId,
                              @RequestParam String reservationDate,
                              @RequestParam String startTime,
                              @RequestParam int useCount,
                              HttpSession session,
                              org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        User loggedInUser = (User) session.getAttribute("loggedInUser");
        if (loggedInUser == null || loggedInUser.getRole() != User.Role.Kullanıcı) {
            return "redirect:/login";
        }

        Desk desk = deskRepository.findById(deskId).orElse(null);
        if (desk == null) {
            redirectAttributes.addFlashAttribute("error", "Hata: Seçilen masa bulunamadı! ❌");
            return "redirect:/user/dashboard?tab=desks";
        }

        if (useCount <= 0) {
            redirectAttributes.addFlashAttribute("error", "Hata: Rezervasyon yapacak kişi sayısı en az 1 olmalıdır! ❌");
            return "redirect:/user/dashboard?tab=desks";
        }

        if (useCount > desk.getCapacity()) {
            redirectAttributes.addFlashAttribute("error", "Hata: Seçtiğiniz kişi sayısı bu masanın kapasitesinden fazladır! (Maksimum Kapasite: " + desk.getCapacity() + " kişi) ❌");
            return "redirect:/user/dashboard?tab=desks";
        }

        LocalDate date;
        try {
            date = LocalDate.parse(reservationDate);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Hata: Geçersiz rezervasyon tarihi! ❌");
            return "redirect:/user/dashboard?tab=desks";
        }

        if (date.isBefore(LocalDate.now())) {
            redirectAttributes.addFlashAttribute("error", "Hata: Geçmiş bir tarihe rezervasyon yapamazsınız! ❌");
            return "redirect:/user/dashboard?tab=desks";
        }

        
        String endTime = "";
        try {
            java.time.LocalTime start = java.time.LocalTime.parse(startTime.trim());
            
            if (date.equals(LocalDate.now())) {
                java.time.LocalTime now = java.time.LocalTime.now();
                if (start.isBefore(now)) {
                    redirectAttributes.addFlashAttribute("error", "Hata: Bugün için şu anki saatten (" + now.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")) + ") önceki bir saat dilimine rezervasyon yapamazsınız! ❌");
                    return "redirect:/user/dashboard?tab=desks";
                }
            }
            
            java.time.LocalTime end = start.plusHours(2);
            endTime = end.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Hata: Başlangıç saati formatı geçersiz (Örn: 09:00)! ❌");
            return "redirect:/user/dashboard?tab=desks";
        }

        
        final LocalDate finalDate = date;
        List<DeskReservation> activeReservations = deskReservationRepository.findAll().stream()
                .filter(r -> r.getDesk() != null &&
                             r.getDesk().getId().equals(deskId) &&
                             r.getReservationDate().equals(finalDate) &&
                             (r.getStatus() == DeskReservation.ReservationStatus.Onaylandı || r.getStatus() == DeskReservation.ReservationStatus.Beklemede))
                .collect(Collectors.toList());

        java.time.LocalTime newStart = java.time.LocalTime.parse(startTime.trim());
        java.time.LocalTime newEnd = newStart.plusHours(2);

        boolean overlap = false;
        for (DeskReservation existing : activeReservations) {
            try {
                java.time.LocalTime extStart = java.time.LocalTime.parse(existing.getStartTime());
                java.time.LocalTime extEnd = java.time.LocalTime.parse(existing.getEndTime());
                if (newStart.isBefore(extEnd) && extStart.isBefore(newEnd)) {
                    overlap = true;
                    break;
                }
            } catch (Exception e) {
                
            }
        }

        if (overlap) {
            redirectAttributes.addFlashAttribute("error", "Hata: Bu masa belirtilen tarih ve saat aralığında (" + startTime + " - " + endTime + ") zaten rezerve edilmiş veya onay bekliyor! ❌");
            return "redirect:/user/dashboard?tab=desks";
        }

        DeskReservation reservation = new DeskReservation();
        reservation.setUser(loggedInUser);
        reservation.setDesk(desk);
        reservation.setReservationDate(date);
        reservation.setStartTime(startTime.trim());
        reservation.setEndTime(endTime);
        reservation.setUseCount(useCount);
        reservation.setStatus(DeskReservation.ReservationStatus.Beklemede);

        deskReservationRepository.save(reservation);
        redirectAttributes.addFlashAttribute("success", "Masa rezervasyon talebiniz başarıyla oluşturuldu ve görevli onayına gönderildi! 🪑");
        return "redirect:/user/dashboard?tab=desks";
    }

    
    @PostMapping("/desk/cancel/{reservationId}")
    public String cancelDeskReservation(@PathVariable Long reservationId, HttpSession session, org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        User loggedInUser = (User) session.getAttribute("loggedInUser");
        if (loggedInUser == null || loggedInUser.getRole() != User.Role.Kullanıcı) {
            return "redirect:/login";
        }

        DeskReservation reservation = deskReservationRepository.findById(reservationId).orElse(null);
        if (reservation != null && reservation.getUser().getId().equals(loggedInUser.getId()) && reservation.getStatus() == DeskReservation.ReservationStatus.Beklemede) {
            deskReservationRepository.delete(reservation);
            redirectAttributes.addFlashAttribute("success", "Masa rezervasyon talebiniz başarıyla iptal edildi! ❌");
        } else {
            redirectAttributes.addFlashAttribute("error", "Rezervasyon iptal edilemedi veya bu işlem için yetkiniz yok! ⚠️");
        }
        return "redirect:/user/dashboard?tab=desks";
    }

    @PostMapping("/notifications/read")
    @ResponseBody
    public String markNotificationsAsRead(HttpSession session) {
        User loggedInUser = (User) session.getAttribute("loggedInUser");
        if (loggedInUser != null && loggedInUser.getRole() == User.Role.Kullanıcı) {
            List<Loan> myNotifications = loanRepository.findAll().stream()
                    .filter(l -> l.getUser() != null && l.getUser().getId().equals(loggedInUser.getId()) && 
                            l.getStatus() != null &&
                            (l.getStatus() == Loan.LoanStatus.Reddedildi || l.getStatus() == Loan.LoanStatus.İade_Edildi || l.getStatus() == Loan.LoanStatus.Ödünç_Verildi))
                    .collect(Collectors.toList());

            List<DeskReservation> myDeskNotifications = deskReservationRepository.findByUserId(loggedInUser.getId()).stream()
                    .filter(r -> r.getStatus() != null && 
                            (r.getStatus() == DeskReservation.ReservationStatus.Onaylandı || r.getStatus() == DeskReservation.ReservationStatus.Reddedildi))
                    .collect(Collectors.toList());

            int total = myNotifications.size() + myDeskNotifications.size();
            session.setAttribute("lastSeenNotificationCount_" + loggedInUser.getId(), total);
        }
        return "OK";
    }
}