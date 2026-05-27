package com.agrupa.tat_3ds.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;


public record MoverAlunoForm (

        @NotNull (message = "O id do grupo de entrada está nulo")
        @Positive
        Integer idGrupoDestino,
        @NotNull (message = "O id do grupo de saida está nulo")
        @Positive
        Integer idGrupoSaida,
        @NotBlank(message = "O nome não pode ser nulo")
        String nomeUsuario

) {
}
