package com.enterprise.manageedu.application.dto;

import java.io.InputStream;

public record ArquivoUploadDTO(
        String nomeOriginal,
        String contentType,
        long tamanhoBytes,
        InputStream conteudo
) {
}
