package com.example.calorietracker.controller;

import com.example.calorietracker.model.AppUser;
import com.example.calorietracker.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final UserRepository users;
    private final PasswordEncoder encoder;

    public AuthController(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String registerForm() {
        return "register";
    }

    @PostMapping("/register")
    public String register(@RequestParam String email,
                           @RequestParam String password,
                           @RequestParam String confirmPassword,
                           RedirectAttributes redirect) {
        String mail = email == null ? "" : email.trim().toLowerCase();

        String error = null;
        if (!mail.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            error = "Please enter a valid email address.";
        } else if (password == null || password.length() < 8) {
            error = "Password must be at least 8 characters.";
        } else if (!password.equals(confirmPassword)) {
            error = "Passwords do not match.";
        } else if (users.existsByEmail(mail)) {
            error = "An account with this email already exists.";
        }

        if (error != null) {
            redirect.addFlashAttribute("error", error);
            return "redirect:/register";
        }

        AppUser u = new AppUser();
        u.setEmail(mail);
        u.setPasswordHash(encoder.encode(password));
        users.save(u);

        return "redirect:/login?registered";
    }
}
