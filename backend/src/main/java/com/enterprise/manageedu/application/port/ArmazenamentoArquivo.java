package com.enterprise.manageedu.application.port;

import java.io.InputStream;

public interface ArmazenamentoArquivo {

    String salvar(InputStream conteudo, String extensao);

    InputStream carregar(String nomeInterno);

    void removerSilenciosamente(String nomeInterno);
}
