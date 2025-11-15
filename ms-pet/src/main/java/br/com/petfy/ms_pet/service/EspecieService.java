package br.com.petfy.ms_pet.service;

import br.com.petfy.ms_pet.dto.EspecieDto;
import br.com.petfy.ms_pet.repository.EspecieRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EspecieService {


    @Autowired
    private EspecieRepository especieRepository;

    public List<EspecieDto> listarTodas() {
        return especieRepository.findAll().stream()
                .map(especie -> new EspecieDto(especie.getId(), especie.getNome()))
                .toList();
    }
}
