package com.netcom.helpdesk.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PortalPuenteController {

    @GetMapping("/ti/bandeja")
    public String bandejaTi() {
        return "ti/bandeja";
    }

    @GetMapping("/mis-tickets")
    public String misTickets() {
        return "solicitante/mis-tickets";
    }
}
