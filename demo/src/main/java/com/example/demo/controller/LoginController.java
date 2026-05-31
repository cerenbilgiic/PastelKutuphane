package com.example.demo.controller;

import com.example.demo.entity.User;
import com.example.demo.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class LoginController {

    @Autowired
    private UserRepository userRepository;

    
    @GetMapping("/login")
    public String showLoginPage() {
        return "login"; 
    }

    
    @PostMapping("/login")
    public String loginUser(@RequestParam String username,
                            @RequestParam String password,
                            HttpSession session,
                            Model model) {

        
        User user = userRepository.findByUsername(username).orElse(null);

        
        if (user != null && user.getPassword().equals(com.example.demo.config.PasswordUtil.hashPassword(password))) {

            
            session.setAttribute("loggedInUser", user);

            
            if (user.getRole() == User.Role.Admin) {
                return "redirect:/admin/dashboard";
            } else if (user.getRole() == User.Role.Çalışan) {
                return "redirect:/employee/dashboard";
            } else {
                return "redirect:/user/dashboard";
            }
        }

        
        model.addAttribute("error", "Kullanıcı adı veya şifre hatalı! Lütfen tekrar deneyin.");
        return "login";
    }
    
    @GetMapping("/register")
    public String showRegisterPage() {
        return "register";
    }

    
    @PostMapping("/register")
    public String registerUser(@RequestParam String firstName,
                               @RequestParam String lastName,
                               @RequestParam String username,
                               @RequestParam String email,
                               @RequestParam String password,
                               @RequestParam String tcNo,
                               Model model) {

        
        if (tcNo == null || !tcNo.trim().matches("\\d{11}")) {
            model.addAttribute("error", "TC Kimlik Numarası tam olarak 11 haneli ve rakamlardan oluşmalıdır!");
            return "register";
        }
        tcNo = tcNo.trim();

        
        if (userRepository.findByTcNo(tcNo).isPresent()) {
            model.addAttribute("error", "Bu TC Kimlik Numarası zaten sistemde kayıtlı!");
            return "register";
        }

        
        if (userRepository.findByUsername(username.trim()).isPresent()) {
            model.addAttribute("error", "Bu kullanıcı adı zaten kullanılıyor!");
            return "register";
        }

        
        if (userRepository.findByEmail(email.trim()).isPresent()) {
            model.addAttribute("error", "Bu e-posta adresi zaten kayıtlı!");
            return "register";
        }

        
        User newUser = new User();
        newUser.setFirstName(firstName.trim());
        newUser.setLastName(lastName.trim());
        newUser.setUsername(username.trim());
        newUser.setEmail(email.trim());
        newUser.setTcNo(tcNo);
        newUser.setPassword(com.example.demo.config.PasswordUtil.hashPassword(password));

        
        newUser.setRole(User.Role.Kullanıcı);
        newUser.setMaxAllowedBooks(3); 

        userRepository.save(newUser);

        
        model.addAttribute("success", "Kaydınız başarıyla oluşturuldu! Şimdi giriş yapabilirsiniz.");
        return "login";
    }

    
    @GetMapping("/forgot-password")
    public String showForgotPasswordPage() {
        return "forgot_password";
    }

    
    @PostMapping("/forgot-password")
    public String processForgotPassword(@RequestParam String username,
                                        @RequestParam String email,
                                        @RequestParam String tcNo,
                                        @RequestParam String newPassword,
                                        @RequestParam String newPasswordConfirm,
                                        Model model) {

        if (!newPassword.equals(newPasswordConfirm)) {
            model.addAttribute("error", "Şifreler uyuşmuyor!");
            return "forgot_password";
        }

        User user = userRepository.findByUsername(username.trim()).orElse(null);

        if (user == null || !user.getEmail().equalsIgnoreCase(email.trim()) || !user.getTcNo().equals(tcNo.trim())) {
            model.addAttribute("error", "Girilen bilgiler eşleşmedi! Lütfen bilgilerinizi kontrol edin.");
            return "forgot_password";
        }

        
        String hashedNewPassword = com.example.demo.config.PasswordUtil.hashPassword(newPassword);
        if (user.getPassword().equals(hashedNewPassword)) {
            model.addAttribute("error", "Yeni şifreniz eski şifrenizle aynı olamaz!");
            return "forgot_password";
        }

        user.setPassword(hashedNewPassword);
        userRepository.save(user);

        model.addAttribute("success", "Şifreniz başarıyla güncellendi! Yeni şifrenizle giriş yapabilirsiniz.");
        return "login";
    }

    
    @GetMapping("/profile")
    public String showProfilePage(HttpSession session, Model model) {
        User loggedInUser = (User) session.getAttribute("loggedInUser");
        if (loggedInUser == null) {
            return "redirect:/login";
        }

        
        User user = userRepository.findById(loggedInUser.getId()).orElse(loggedInUser);
        model.addAttribute("user", user);
        return "profile_edit";
    }

    
    @PostMapping("/profile")
    public String updateProfile(@RequestParam String firstName,
                                @RequestParam String lastName,
                                @RequestParam String email,
                                @RequestParam String tcNo,
                                @RequestParam(required = false) String newPassword,
                                @RequestParam(required = false) String newPasswordConfirm,
                                HttpSession session,
                                org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes,
                                Model model) {

        User loggedInUser = (User) session.getAttribute("loggedInUser");
        if (loggedInUser == null) {
            return "redirect:/login";
        }

        User user = userRepository.findById(loggedInUser.getId()).orElse(null);
        if (user == null) {
            return "redirect:/login";
        }

        
        if (tcNo == null || !tcNo.trim().matches("\\d{11}")) {
            model.addAttribute("user", user);
            model.addAttribute("error", "TC Kimlik Numarası tam olarak 11 haneli ve rakamlardan oluşmalıdır!");
            return "profile_edit";
        }

        
        java.util.Optional<User> existingEmailUser = userRepository.findByEmail(email.trim());
        if (existingEmailUser.isPresent() && !existingEmailUser.get().getId().equals(user.getId())) {
            model.addAttribute("user", user);
            model.addAttribute("error", "Bu e-posta adresi başka bir kullanıcı tarafından kullanılıyor!");
            return "profile_edit";
        }

        
        java.util.Optional<User> existingTcUser = userRepository.findByTcNo(tcNo.trim());
        if (existingTcUser.isPresent() && !existingTcUser.get().getId().equals(user.getId())) {
            model.addAttribute("user", user);
            model.addAttribute("error", "Bu TC Kimlik Numarası başka bir kullanıcı tarafından kullanılıyor!");
            return "profile_edit";
        }

        
        if (newPassword != null && !newPassword.isEmpty()) {
            if (!newPassword.equals(newPasswordConfirm)) {
                model.addAttribute("user", user);
                model.addAttribute("error", "Yeni şifreler uyuşmuyor!");
                return "profile_edit";
            }
            String hashedNewPassword = com.example.demo.config.PasswordUtil.hashPassword(newPassword);
            if (user.getPassword().equals(hashedNewPassword)) {
                model.addAttribute("user", user);
                model.addAttribute("error", "Yeni şifreniz eski şifrenizle aynı olamaz!");
                return "profile_edit";
            }
            user.setPassword(hashedNewPassword);
        }

        user.setFirstName(firstName.trim());
        user.setLastName(lastName.trim());
        user.setEmail(email.trim());
        user.setTcNo(tcNo.trim());

        userRepository.save(user);

        
        session.setAttribute("loggedInUser", user);

        redirectAttributes.addFlashAttribute("success", "Profil bilgileriniz başarıyla güncellendi!");

        
        if (user.getRole() == User.Role.Admin) {
            return "redirect:/admin/dashboard";
        } else if (user.getRole() == User.Role.Çalışan) {
            return "redirect:/employee/dashboard";
        } else {
            return "redirect:/user/dashboard";
        }
    }
}