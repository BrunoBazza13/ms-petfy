package br.com.petfy.ms_agendamento.clint;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.UUID;

@FeignClient(name = "MS-PROCIMENTO")
public interface ProcedimentoClient {

    @PutMapping("/guias/agendar")
    ResponseEntity<Void> marcarGuiasComoAgendadas(@RequestParam List<UUID> guiaIds);

}
