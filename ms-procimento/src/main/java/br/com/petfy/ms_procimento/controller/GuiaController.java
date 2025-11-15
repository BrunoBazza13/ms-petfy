package br.com.petfy.ms_procimento.controller;

import br.com.petfy.ms_procimento.service.GuiaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/guias")
public class GuiaController {

    @Autowired
    private GuiaService guiaService;

    @PutMapping("/agendar")
    public ResponseEntity<Void> marcarGuiasComoAgendadas(@RequestParam List<UUID> guiaIds) {
        guiaService.marcarProcedimentos(guiaIds);
        return ResponseEntity.ok().build();
    }

}
