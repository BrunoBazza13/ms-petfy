package br.com.petfy.ms_pet.contoller;

import br.com.petfy.ms_pet.dto.RacasResponseDTO;
import br.com.petfy.ms_pet.service.RacaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/racas")
public class RacaController {

    @Autowired
    private RacaService racaService;

    /**
     * Endpoint para buscar raças por ID de espécie.
     * URL: GET /racas/por-especie/{especieId}
     */
    @GetMapping("/por-especie/{especieId}")
    public ResponseEntity<List<RacasResponseDTO>> buscarPorEspecie(@PathVariable UUID especieId) {
        List<RacasResponseDTO> racas = racaService.buscarRacasPorEspecieId(especieId);

        if (racas.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(racas);
    }

}
