package com.example.demo.controller;

import com.example.demo.entity.User;
import com.example.demo.entity.Loan;
import com.example.demo.entity.DeskReservation;
import com.example.demo.repository.BookRepository;
import com.example.demo.repository.LoanRepository;
import com.example.demo.repository.UserRepository;
import com.example.demo.repository.DeskReservationRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin")
public class AdminController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private LoanRepository loanRepository;

    @Autowired
    private DeskReservationRepository deskReservationRepository;

    @GetMapping("/dashboard")
    public String showAdminDashboard(@RequestParam(defaultValue = "stats") String tab,
                                     HttpSession session, Model model) {
        User loggedInUser = (User) session.getAttribute("loggedInUser");
        if (loggedInUser == null || loggedInUser.getRole() != User.Role.Admin) {
            return "redirect:/login";
        }

        model.addAttribute("adminUser", loggedInUser);
        model.addAttribute("activeTab", tab); 

        
        long totalBooks = bookRepository.count();
        long totalUsers = userRepository.findAll().stream().filter(u -> u.getRole() == User.Role.Kullanıcı).count();
        long totalEmployees = userRepository.findAll().stream().filter(u -> u.getRole() == User.Role.Çalışan).count();

        model.addAttribute("totalBooks", totalBooks);
        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("totalEmployees", totalEmployees);

        
        
        long totalStock = bookRepository.findAll().stream().mapToLong(b -> b.getStock()).sum();
        long totalBorrowed = loanRepository.findAll().stream().filter(l -> l.getStatus() == Loan.LoanStatus.Ödünç_Verildi).count();
        long totalPendingLoans = loanRepository.findAll().stream().filter(l -> l.getStatus() == Loan.LoanStatus.Beklemede).count();

        model.addAttribute("totalStock", totalStock);
        model.addAttribute("totalBorrowed", totalBorrowed);
        model.addAttribute("totalPendingLoans", totalPendingLoans);

        
        long pendingResCount = deskReservationRepository.findAll().stream().filter(r -> r.getStatus() == DeskReservation.ReservationStatus.Beklemede).count();
        long approvedResCount = deskReservationRepository.findAll().stream().filter(r -> r.getStatus() == DeskReservation.ReservationStatus.Onaylandı).count();
        long rejectedResCount = deskReservationRepository.findAll().stream().filter(r -> r.getStatus() == DeskReservation.ReservationStatus.Reddedildi).count();

        model.addAttribute("pendingResCount", pendingResCount);
        model.addAttribute("approvedResCount", approvedResCount);
        model.addAttribute("rejectedResCount", rejectedResCount);

        
        List<User> employees = userRepository.findAll().stream()
                .filter(u -> u.getRole() == User.Role.Çalışan)
                .collect(Collectors.toList());
        model.addAttribute("employees", employees);

        
        List<User> members = userRepository.findAll().stream()
                .filter(u -> u.getRole() == User.Role.Kullanıcı)
                .collect(Collectors.toList());
        model.addAttribute("members", members);

        
        List<Map<String, Object>> activities = new ArrayList<>();

        
        for (Loan loan : loanRepository.findAll()) {
            Map<String, Object> act = new HashMap<>();
            act.put("id", loan.getId());
            act.put("date", loan.getLoanDate() != null ? loan.getLoanDate().toString() : "-");
            act.put("type", "Kitap Ödünç");
            
            String userStr = (loan.getUser() != null) ? (loan.getUser().getFirstName() + " " + loan.getUser().getLastName()) : "Bilinmeyen Üye";
            String bookStr = (loan.getBook() != null) ? loan.getBook().getName() : "Silinmiş Kitap";
            
            String detail = "";
            if (loan.getStatus() == Loan.LoanStatus.Beklemede) {
                detail = userStr + " «" + bookStr + "» kitabı için onay bekleyen ödünç talebi oluşturdu.";
            } else if (loan.getStatus() == Loan.LoanStatus.Ödünç_Verildi) {
                detail = userStr + " «" + bookStr + "» kitabını ödünç aldı. (İşlem: " + (loan.getProcessedBy() != null ? loan.getProcessedBy() : "Görevli") + ")";
            } else if (loan.getStatus() == Loan.LoanStatus.Reddedildi) {
                detail = userStr + " «" + bookStr + "» kitap talebi reddedildi. Nedeni: " + (loan.getRejectionReason() != null ? loan.getRejectionReason() : "-") + " (İşlem: " + (loan.getProcessedBy() != null ? loan.getProcessedBy() : "Görevli") + ")";
            } else if (loan.getStatus() == Loan.LoanStatus.İade_Edildi) {
                detail = userStr + " «" + bookStr + "» kitabını iade etti. (İşlem: " + (loan.getProcessedBy() != null ? loan.getProcessedBy() : "Görevli") + ")";
            }
            
            act.put("detail", detail);
            act.put("status", loan.getStatus().name());
            act.put("sortKey", loan.getId() * 2);
            activities.add(act);
        }

        
        for (DeskReservation res : deskReservationRepository.findAll()) {
            Map<String, Object> act = new HashMap<>();
            act.put("id", res.getId());
            act.put("date", res.getReservationDate() != null ? res.getReservationDate().toString() : "-");
            act.put("type", "Masa Rezervasyonu");
            
            String userStr = (res.getUser() != null) ? (res.getUser().getFirstName() + " " + res.getUser().getLastName()) : "Bilinmeyen Üye";
            String deskStr = (res.getDesk() != null) ? res.getDesk().getName() : "Silinmiş Masa";
            
            String detail = "";
            if (res.getStatus() == DeskReservation.ReservationStatus.Beklemede) {
                detail = userStr + " «" + deskStr + "» masası için " + res.getStartTime() + " saatine rezervasyon talebi gönderdi.";
            } else if (res.getStatus() == DeskReservation.ReservationStatus.Onaylandı) {
                detail = userStr + " «" + deskStr + "» rezervasyonu onaylandı. Saat: " + res.getStartTime() + " - " + res.getEndTime() + " (İşlem: " + (res.getProcessedBy() != null ? res.getProcessedBy() : "Görevli") + ")";
            } else if (res.getStatus() == DeskReservation.ReservationStatus.Reddedildi) {
                detail = userStr + " «" + deskStr + "» rezervasyon talebi reddedildi. Nedeni: " + (res.getRejectionReason() != null ? res.getRejectionReason() : "-") + " (İşlem: " + (res.getProcessedBy() != null ? res.getProcessedBy() : "Görevli") + ")";
            } else if (res.getStatus() == DeskReservation.ReservationStatus.İptal_Edildi) {
                detail = userStr + " «" + deskStr + "» rezervasyon talebini iptal etti.";
            }
            
            act.put("detail", detail);
            act.put("status", res.getStatus().name());
            act.put("sortKey", res.getId() * 2 + 1);
            activities.add(act);
        }

        
        activities.sort((a1, a2) -> ((Long) a2.get("sortKey")).compareTo((Long) a1.get("sortKey")));
        List<Map<String, Object>> limitedActivities = activities.stream().limit(50).collect(Collectors.toList());
        model.addAttribute("activities", limitedActivities);

        return "admin_dashboard";
    }

    
    @PostMapping("/employee/save")
    public String saveEmployee(@ModelAttribute User employee, @RequestParam(required = false) Long id, org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        
        String tcNo = employee.getTcNo();
        if (tcNo == null || !tcNo.trim().matches("\\d{11}")) {
            redirectAttributes.addFlashAttribute("error", "Hata: TC Kimlik Numarası 11 haneli ve sayısal olmalıdır! ❌");
            return "redirect:/admin/dashboard?tab=employees";
        }
        employee.setTcNo(tcNo.trim());

        if (id != null) {
            
            User existing = userRepository.findById(id).orElse(null);
            if (existing != null) {
                
                java.util.Optional<User> uByU = userRepository.findByUsername(employee.getUsername().trim());
                if (uByU.isPresent() && !uByU.get().getId().equals(id)) {
                    redirectAttributes.addFlashAttribute("error", "Hata: Bu kullanıcı adı başka bir çalışan tarafından kullanılıyor! ❌");
                    return "redirect:/admin/dashboard?tab=employees";
                }
                
                java.util.Optional<User> uByE = userRepository.findByEmail(employee.getEmail().trim());
                if (uByE.isPresent() && !uByE.get().getId().equals(id)) {
                    redirectAttributes.addFlashAttribute("error", "Hata: Bu e-posta adresi başka bir çalışan tarafından kullanılıyor! ❌");
                    return "redirect:/admin/dashboard?tab=employees";
                }
                
                java.util.Optional<User> uByT = userRepository.findByTcNo(employee.getTcNo());
                if (uByT.isPresent() && !uByT.get().getId().equals(id)) {
                    redirectAttributes.addFlashAttribute("error", "Hata: Bu TC Kimlik Numarası başka bir çalışan tarafından kullanılıyor! ❌");
                    return "redirect:/admin/dashboard?tab=employees";
                }

                existing.setFirstName(employee.getFirstName().trim());
                existing.setLastName(employee.getLastName().trim());
                existing.setEmail(employee.getEmail().trim());
                existing.setUsername(employee.getUsername().trim());
                existing.setTcNo(employee.getTcNo());
                if (employee.getPassword() != null && !employee.getPassword().isEmpty() && !employee.getPassword().equals("********")) {
                    existing.setPassword(com.example.demo.config.PasswordUtil.hashPassword(employee.getPassword()));
                }
                userRepository.save(existing);
                redirectAttributes.addFlashAttribute("success", "Çalısan bilgileri başarıyla güncellendi! 💾");
            }
        } else {
            
            if (userRepository.findByUsername(employee.getUsername().trim()).isPresent()) {
                redirectAttributes.addFlashAttribute("error", "Hata: Bu kullanıcı adı zaten kullanımda! ❌");
                return "redirect:/admin/dashboard?tab=employees";
            }
            if (userRepository.findByEmail(employee.getEmail().trim()).isPresent()) {
                redirectAttributes.addFlashAttribute("error", "Hata: Bu e-posta adresi zaten kullanımda! ❌");
                return "redirect:/admin/dashboard?tab=employees";
            }
            if (userRepository.findByTcNo(employee.getTcNo()).isPresent()) {
                redirectAttributes.addFlashAttribute("error", "Hata: Bu TC Kimlik Numarası zaten kayıtlı! ❌");
                return "redirect:/admin/dashboard?tab=employees";
            }

            employee.setUsername(employee.getUsername().trim());
            employee.setEmail(employee.getEmail().trim());
            employee.setFirstName(employee.getFirstName().trim());
            employee.setLastName(employee.getLastName().trim());
            employee.setPassword(com.example.demo.config.PasswordUtil.hashPassword(employee.getPassword()));
            employee.setRole(User.Role.Çalışan);
            employee.setMaxAllowedBooks(5);
            userRepository.save(employee);
            redirectAttributes.addFlashAttribute("success", "Yeni çalışan başarıyla kaydedildi! 🎉");
        }
        return "redirect:/admin/dashboard?tab=employees";
    }

    
    @GetMapping("/employee/delete/{id}")
    public String deleteEmployee(@PathVariable Long id, org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        userRepository.deleteById(id);
        redirectAttributes.addFlashAttribute("success", "Çalışan başarıyla silindi! 🗑️");
        return "redirect:/admin/dashboard?tab=employees";
    }
}