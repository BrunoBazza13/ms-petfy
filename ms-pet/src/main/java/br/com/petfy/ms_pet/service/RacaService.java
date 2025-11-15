package br.com.petfy.ms_pet.service;

import br.com.petfy.ms_pet.dto.RacasResponseDTO;
import br.com.petfy.ms_pet.model.Raca;
import br.com.petfy.ms_pet.repository.RacaRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class RacaService {

    @Autowired
    private RacaRepository racaRepository;

    /**
     * Busca todas as raças pertencentes a uma espécie e as converte para DTOs.
     */
    @Transactional
    public List<RacasResponseDTO> buscarRacasPorEspecieId(UUID especieId) {

        // 1. Usa o repositório para buscar todas as entidades Raca filtradas
        List<Raca> racas = racaRepository.findByEspecieId(especieId);

        // 2. Converte a lista de entidades para a lista de DTOs
        return racas.stream()
                .map(RacasResponseDTO::new)
                .toList();
    }


}
