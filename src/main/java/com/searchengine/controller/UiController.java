package com.searchengine.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves the single-page HTML frontend at the root path.
 * Spring Boot's static resource handling will pick up index.html from
 * src/main/resources/static/ automatically, so this controller just
 * ensures the root URL "/" forwards to it.
 */
@Controller
public class UiController {

    @GetMapping("/")
    public String index() {
        return "forward:/index.html";
    }
}
