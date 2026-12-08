package se.ltu.grupp10.schema.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Gränssnittet – Person C.
 */
@Controller
public class StartController {

    @GetMapping("/")
    public String start() {
        return "index";
    }
}
