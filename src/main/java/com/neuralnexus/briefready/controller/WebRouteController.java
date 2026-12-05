package com.neuralnexus.briefready.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class WebRouteController {

    @GetMapping("/workspace")
    public String workspace() {
        return "forward:/workspace.html";
    }

    @GetMapping("/how-it-works")
    public String howItWorks() {
        return "forward:/how-it-works.html";
    }
}
