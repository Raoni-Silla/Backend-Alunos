package com.agrupa.tat_3ds.repository;

import com.agrupa.tat_3ds.models.Usuario;
import jakarta.validation.constraints.NotBlank;
import org.hibernate.validator.constraints.Length;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    boolean existsByNomeAndTrabalhoIdTrabalho(String nome, Integer idTrabalho);

    Optional <Usuario> findByNome(String nome);

}
