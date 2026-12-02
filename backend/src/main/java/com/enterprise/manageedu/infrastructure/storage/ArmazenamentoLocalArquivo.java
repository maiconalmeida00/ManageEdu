package com.enterprise.manageedu.infrastructure.storage;

import com.enterprise.manageedu.application.port.ArmazenamentoArquivo;
import com.enterprise.manageedu.domain.exception.RegraDeNegocioException;
import com.enterprise.manageedu.domain.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
public class ArmazenamentoLocalArquivo implements ArmazenamentoArquivo {

    private static final Logger log = LoggerFactory.getLogger(ArmazenamentoLocalArquivo.class);

    private final Path diretorioRaiz;

    public ArmazenamentoLocalArquivo(@Value("${app.upload.dir:uploads}") String diretorioBase) {
        this.diretorioRaiz = Paths.get(diretorioBase).toAbsolutePath().normalize();
    }

    @Override
    public String salvar(InputStream conteudo, String extensao) {
        try {
            Files.createDirectories(diretorioRaiz);

            // Gera nome interno no servidor para evitar colisão e caminhos arbitrários do cliente.
            String nomeInterno = UUID.randomUUID() + extensao;
            Path destino = resolverCaminhoSeguro(nomeInterno);

            try (InputStream inputStream = conteudo) {
                Files.copy(inputStream, destino, StandardCopyOption.REPLACE_EXISTING);
            }
            return nomeInterno;
        } catch (IOException ex) {
            throw new RegraDeNegocioException("Não foi possível salvar o arquivo no servidor.");
        }
    }

    @Override
    public InputStream carregar(String nomeInterno) {
        try {
            Path arquivo = resolverCaminhoSeguro(nomeInterno);
            if (!Files.exists(arquivo) || !Files.isReadable(arquivo)) {
                throw new ResourceNotFoundException("Arquivo físico não encontrado.");
            }
            return Files.newInputStream(arquivo);
        } catch (IOException ex) {
            throw new ResourceNotFoundException("Arquivo físico inválido.");
        }
    }

    @Override
    public void removerSilenciosamente(String nomeInterno) {
        if (nomeInterno == null || nomeInterno.isBlank()) {
            return;
        }
        try {
            Path arquivo = resolverCaminhoSeguro(nomeInterno);
            Files.deleteIfExists(arquivo);
        } catch (IOException | RegraDeNegocioException ex) {
            // Evita mascarar erro principal em caso de rollback de arquivo órfão.
            log.warn("Falha ao remover arquivo físico {}: {}", nomeInterno, ex.getMessage());
        }
    }

    // Normaliza o caminho e garante que o arquivo continue dentro da pasta uploads (evita ataques tentando subir pastas com "../").
    private Path resolverCaminhoSeguro(String nomeInterno) {
        Path caminho = diretorioRaiz.resolve(nomeInterno).normalize();
        if (!caminho.startsWith(diretorioRaiz)) {
            throw new RegraDeNegocioException("Caminho de arquivo inválido.");
        }
        return caminho;
    }
}

