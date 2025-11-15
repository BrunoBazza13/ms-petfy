package br.com.petfy.ms_procimento.service;

import br.com.petfy.ms_procimento.model.Guia;
import br.com.petfy.ms_procimento.model.StatusGuia;
import br.com.petfy.ms_procimento.repository.GuiaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class GuiaService {

    @Autowired
    private GuiaRepository guiaRepository;


    public void marcarProcedimentos(List<UUID> guiaId) {

        List<Guia> guias = guiaRepository.findAllById(guiaId);

        if (guias.size() != guias.size()) {
            throw new RuntimeException("Uma ou mais guias não foram encontradas.");
        }

        // Regra de negócio: Só pode finalizar uma consulta que estava CONFIRMADA.
        for (Guia guia : guias) {
            if (guia.getStatus() != StatusGuia.PENDENTE) {
                // Lança um erro se a guia já foi agendada ou realizada
                throw new IllegalStateException("A guia com ID " + guia.getId() + " não está com status PENDENTE e não pode ser agendada.");
            }
            guia.setStatus(StatusGuia.AGENDADO);
            guiaRepository.save(guia);
        }


    }

}
