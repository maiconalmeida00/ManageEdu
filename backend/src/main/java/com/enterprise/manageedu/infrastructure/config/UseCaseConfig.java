package com.enterprise.manageedu.infrastructure.config;

import com.enterprise.manageedu.application.port.ArmazenamentoArquivo;
import com.enterprise.manageedu.application.port.CriptografiaSenha;
import com.enterprise.manageedu.application.port.RegistradorLogAtividade;
import com.enterprise.manageedu.application.usecase.AnexoUseCase;
import com.enterprise.manageedu.application.usecase.CursoUseCase;
import com.enterprise.manageedu.application.usecase.LeadCandidatoUseCase;
import com.enterprise.manageedu.application.usecase.OportunidadeMatriculaUseCase;
import com.enterprise.manageedu.application.usecase.UsuarioUseCase;
import com.enterprise.manageedu.domain.repository.AnexoRepository;
import com.enterprise.manageedu.domain.repository.CursoRepository;
import com.enterprise.manageedu.domain.repository.LeadRepository;
import com.enterprise.manageedu.domain.repository.OportunidadeRepository;
import com.enterprise.manageedu.domain.repository.UsuarioRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Ponto central onde o Spring conecta os casos de uso (Java puro) às implementações concretas de banco, criptografia, arquivos e log, sem poluir a camada de aplicação com @Service.
@Configuration
public class UseCaseConfig {

    @Bean
    public CursoUseCase cursoUseCase(
            CursoRepository cursoRepository,
            LeadRepository leadRepository,
            OportunidadeRepository oportunidadeRepository
    ) {
        return new CursoUseCase(cursoRepository, leadRepository, oportunidadeRepository);
    }

    @Bean
    public LeadCandidatoUseCase leadCandidatoUseCase(
            LeadRepository leadRepository,
            CursoRepository cursoRepository,
            OportunidadeRepository oportunidadeRepository
    ) {
        return new LeadCandidatoUseCase(leadRepository, cursoRepository, oportunidadeRepository);
    }

    @Bean
    public OportunidadeMatriculaUseCase oportunidadeMatriculaUseCase(
            OportunidadeRepository oportunidadeRepository,
            LeadRepository leadRepository,
            CursoRepository cursoRepository
    ) {
        return new OportunidadeMatriculaUseCase(oportunidadeRepository, leadRepository, cursoRepository);
    }

    @Bean
    public UsuarioUseCase usuarioUseCase(
            UsuarioRepository usuarioRepository,
            CriptografiaSenha criptografiaSenha,
            RegistradorLogAtividade registradorLog
    ) {
        return new UsuarioUseCase(usuarioRepository, criptografiaSenha, registradorLog);
    }

    @Bean
    public AnexoUseCase anexoUseCase(
            AnexoRepository anexoRepository,
            LeadRepository leadRepository,
            OportunidadeRepository oportunidadeRepository,
            ArmazenamentoArquivo armazenamentoArquivo,
            RegistradorLogAtividade registradorLog
    ) {
        return new AnexoUseCase(
                anexoRepository,
                leadRepository,
                oportunidadeRepository,
                armazenamentoArquivo,
                registradorLog
        );
    }
}
