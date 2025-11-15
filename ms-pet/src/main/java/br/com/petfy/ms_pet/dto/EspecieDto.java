package br.com.petfy.ms_pet.dto;

import br.com.petfy.ms_pet.model.Especie;

import java.util.UUID;

public record EspecieDto(UUID id,
                         String nome) {

    public EspecieDto(Especie especie) {
        this(especie.getId(), especie.getNome());
    }

}
