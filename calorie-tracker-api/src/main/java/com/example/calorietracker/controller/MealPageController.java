package com.example.calorietracker.controller;

import com.example.calorietracker.model.Meal;
import com.example.calorietracker.repository.MealRepository;
import com.example.calorietracker.repository.UserRepository;
import com.example.calorietracker.service.MealAnalysis;
import com.example.calorietracker.service.OpenAiVisionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Controller
public class MealPageController {

    private static final Logger log = LoggerFactory.getLogger(MealPageController.class);
    private static final long MAX_BYTES = 10L * 1024 * 1024;

    private final MealRepository repo;
    private final UserRepository users;
    private final OpenAiVisionService vision;

    public MealPageController(MealRepository repo, UserRepository users, OpenAiVisionService vision) {
        this.repo = repo;
        this.users = users;
        this.vision = vision;
    }

    private Long currentUserId(Principal principal) {
        return users.findByEmail(principal.getName())
                .orElseThrow(() -> new IllegalStateException("User not found"))
                .getId();
    }

    @GetMapping("/")
    public String dashboard(Model model, Principal principal) {
        Long userId = currentUserId(principal);
        ZoneId zone = ZoneId.systemDefault();
        LocalDate today = LocalDate.now(zone);

        List<Meal> meals = repo.findByOwnerIdAndCreatedAtBetweenOrderByCreatedAtDesc(
                userId,
                today.atStartOfDay(zone).toInstant(),
                today.plusDays(1).atStartOfDay(zone).toInstant());

        model.addAttribute("email", principal.getName());
        model.addAttribute("meals", meals);
        model.addAttribute("totalCalories", meals.stream().mapToInt(Meal::getCalories).sum());
        model.addAttribute("totalProtein", meals.stream().mapToDouble(Meal::getProtein).sum());
        model.addAttribute("totalCarbs", meals.stream().mapToDouble(Meal::getCarbs).sum());
        model.addAttribute("totalFat", meals.stream().mapToDouble(Meal::getFat).sum());
        return "dashboard";
    }

    @PostMapping("/meals/upload")
    public String upload(@RequestParam("photo") MultipartFile photo,
                         Principal principal,
                         RedirectAttributes redirect) {
        try {
            if (photo.isEmpty()) {
                throw new IllegalArgumentException("Please choose a photo.");
            }
            if (photo.getSize() > MAX_BYTES) {
                throw new IllegalArgumentException("Photo is too large (max 10 MB).");
            }
            String type = photo.getContentType();
            if (type == null || !type.startsWith("image/")) {
                throw new IllegalArgumentException("Only image files are allowed.");
            }

            MealAnalysis result = vision.analyze(photo.getBytes(), type);

            Meal meal = new Meal();
            meal.setOwnerId(currentUserId(principal));
            meal.setDescription(result.description());
            meal.setCalories(result.calories());
            meal.setProtein(result.protein());
            meal.setCarbs(result.carbs());
            meal.setFat(result.fat());
            repo.save(meal);

            redirect.addFlashAttribute("success", "Meal added (AI estimate, may not be exact).");
        } catch (Exception e) {
            log.error("Meal upload failed", e);
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/";
    }

    @PostMapping("/meals/{id}/delete")
    public String delete(@PathVariable Long id, Principal principal) {
        Long userId = currentUserId(principal);
        repo.findById(id)
                .filter(m -> userId.equals(m.getOwnerId()))
                .ifPresent(repo::delete);
        return "redirect:/";
    }
}
