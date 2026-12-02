package com.enterprise.manageedu.application.port;

public interface RegistradorLogAtividade {

    void registrar(String acao, String detalhes);

    void registrarAlerta(String acao, String detalhes);
}
