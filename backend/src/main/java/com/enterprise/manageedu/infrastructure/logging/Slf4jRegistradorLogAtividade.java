package com.enterprise.manageedu.infrastructure.logging;

import com.enterprise.manageedu.application.port.RegistradorLogAtividade;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class Slf4jRegistradorLogAtividade implements RegistradorLogAtividade {

    private static final Logger log = LoggerFactory.getLogger("com.enterprise.manageedu.auditoria");

    @Override
    public void registrar(String acao, String detalhes) {
        log.info("Ação={} | {}", acao, detalhes);
    }

    @Override
    public void registrarAlerta(String acao, String detalhes) {
        log.warn("Ação={} | {}", acao, detalhes);
    }
}
