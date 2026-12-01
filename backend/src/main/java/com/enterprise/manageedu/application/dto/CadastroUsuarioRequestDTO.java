package com.enterprise.manageedu.application.dto;

public record CadastroUsuarioRequestDTO(
        String nome,
        String email,
        String senha
) {
}
