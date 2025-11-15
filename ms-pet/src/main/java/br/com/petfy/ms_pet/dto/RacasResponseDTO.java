package br.com.petfy.ms_pet.dto;

import br.com.petfy.ms_pet.model.Raca;

import java.util.UUID;

public record RacasResponseDTO(UUID id,
                               String nome) {

    public RacasResponseDTO(Raca raca) {
        this(raca.getId(), raca.getNome());
    }

}
