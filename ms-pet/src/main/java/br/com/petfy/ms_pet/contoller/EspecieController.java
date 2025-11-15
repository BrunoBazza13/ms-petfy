package br.com.petfy.ms_pet.contoller;

import br.com.petfy.ms_pet.dto.EspecieDto;
import br.com.petfy.ms_pet.service.EspecieService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/especies")
public class EspecieController {

    @Autowired
    private EspecieService especieService;

    @GetMapping
    public ResponseEntity<List<EspecieDto>> listarEspecies() {
        List<EspecieDto> especies = especieService.listarTodas();
        return ResponseEntity.ok(especies);
    }


}
