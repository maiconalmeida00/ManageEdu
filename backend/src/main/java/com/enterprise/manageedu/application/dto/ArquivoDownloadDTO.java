package com.enterprise.manageedu.application.dto;

import com.enterprise.manageedu.domain.model.Anexo;

import java.io.InputStream;

public record ArquivoDownloadDTO(
        Anexo anexo,
        InputStream conteudo
) {
}
