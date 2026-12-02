package com.enterprise.manageedu.infrastructure.config;

import com.enterprise.manageedu.application.port.CriptografiaSenha;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class BcryptCriptografiaSenha implements CriptografiaSenha {

    private final PasswordEncoder passwordEncoder;

    public BcryptCriptografiaSenha(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public String gerarHash(String senhaPura) {
        return passwordEncoder.encode(senhaPura);
    }
}
