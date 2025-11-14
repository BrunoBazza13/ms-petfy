package br.com.petfy.ms_procimento.repository;

import br.com.petfy.ms_procimento.model.Guia;
import org.springframework.data.jpa.repository.JpaRepository;


import java.util.List;
import java.util.UUID;

public interface GuiaRepository extends JpaRepository<Guia, UUID> {

}
