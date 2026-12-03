package ru.itmo.pluginservice.simplepluginregistry.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class FrontendController {

    @GetMapping({"/plugins", "/plugins/**"})
    public String index() {
        return "forward:/index.html";
    }
}
