package com.agrupa.tat_3ds.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.hibernate.validator.constraints.Length;

public record AdicionarNovoAlunoForm(
        @Positive
        @NotNull
        Integer idGrupo,
        @NotBlank
        @Length(min = 3)
        String nome,
        @NotBlank
        @Length(min = 3)
        String sobrenome
) {
}
