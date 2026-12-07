package com.e_com_backend.web.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("activeNav", "home");
        return "shop/index";
    }

    @GetMapping("/login")
    public String login(Model model) {
        model.addAttribute("mode", "login");
        return "auth/login";
    }

    @GetMapping("/register")
    public String register(Model model) {
        model.addAttribute("mode", "register");
        return "auth/login";
    }
}
