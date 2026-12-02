package com.enterprise.manageedu.application.usecase;

import com.enterprise.manageedu.application.dto.CadastroUsuarioRequestDTO;
import com.enterprise.manageedu.application.dto.UsuarioRequestDTO;
import com.enterprise.manageedu.application.dto.UsuarioResponseDTO;
import com.enterprise.manageedu.application.port.CriptografiaSenha;
import com.enterprise.manageedu.application.port.RegistradorLogAtividade;
import com.enterprise.manageedu.domain.exception.RegraDeNegocioException;
import com.enterprise.manageedu.domain.exception.ResourceNotFoundException;
import com.enterprise.manageedu.domain.model.PerfilUsuario;
import com.enterprise.manageedu.domain.model.Usuario;
import com.enterprise.manageedu.domain.repository.UsuarioRepository;

import java.util.List;

public class UsuarioUseCase {

    private final UsuarioRepository usuarioRepository;
    private final CriptografiaSenha criptografiaSenha;
    private final RegistradorLogAtividade registradorLog;

    public UsuarioUseCase(
            UsuarioRepository usuarioRepository,
            CriptografiaSenha criptografiaSenha,
            RegistradorLogAtividade registradorLog
    ) {
        this.usuarioRepository = usuarioRepository;
        this.criptografiaSenha = criptografiaSenha;
        this.registradorLog = registradorLog;
    }

    public UsuarioResponseDTO cadastrar(UsuarioRequestDTO request, Usuario usuarioAutenticado) {
        validarPermissaoAdministrador(usuarioAutenticado);
        validarRequisicao(request);
        validarSenhaObrigatoria(request.senha());

        String emailNormalizado = normalizarEmail(request.email());
        if (usuarioRepository.existePorEmail(emailNormalizado)) {
            throw new RegraDeNegocioException("Já existe um usuário cadastrado com este e-mail.");
        }

        String senhaHash = criptografiaSenha.gerarHash(request.senha());
        boolean ativo = request.ativo() == null || request.ativo();

        Usuario novoUsuario = Usuario.criar(null, request.nome(), emailNormalizado, senhaHash, request.perfil(), ativo);
        Usuario salvo = usuarioRepository.salvar(novoUsuario);

        registradorLog.registrar("CADASTRO_USUARIO",
                "Responsavel=" + usuarioAutenticado.getEmail()
                        + " | UsuarioId=" + salvo.getId()
                        + " | Email=" + salvo.getEmail()
                        + " | Perfil=" + salvo.getPerfil());

        return toResponse(salvo);
    }

    public UsuarioResponseDTO cadastrarOperadorPublico(CadastroUsuarioRequestDTO request) {
        if (request == null) {
            throw new RegraDeNegocioException("Requisição de cadastro não pode ser nula.");
        }
        validarSenhaObrigatoria(request.senha());

        String emailNormalizado = normalizarEmail(request.email());
        if (usuarioRepository.existePorEmail(emailNormalizado)) {
            throw new RegraDeNegocioException("Já existe um usuário cadastrado com este e-mail.");
        }

        String senhaHash = criptografiaSenha.gerarHash(request.senha());
        Usuario novoUsuario = Usuario.criar(
                null,
                request.nome(),
                emailNormalizado,
                senhaHash,
                PerfilUsuario.OPERADOR_CAPTACAO,
                true
        );
        Usuario salvo = usuarioRepository.salvar(novoUsuario);

        registradorLog.registrar("AUTOCADASTRO_USUARIO",
                "UsuarioId=" + salvo.getId()
                        + " | Email=" + salvo.getEmail()
                        + " | Perfil=" + salvo.getPerfil());

        return toResponse(salvo);
    }

    public List<UsuarioResponseDTO> listarTodos(Usuario usuarioAutenticado) {
        validarPermissaoAdministrador(usuarioAutenticado);
        return usuarioRepository.listarTodos().stream()
                .map(this::toResponse)
                .toList();
    }

    public UsuarioResponseDTO buscarPorId(Long id, Usuario usuarioAutenticado) {
        validarPermissaoAdministrador(usuarioAutenticado);
        return toResponse(buscarUsuarioOuFalhar(id));
    }

    public UsuarioResponseDTO atualizar(Long id, UsuarioRequestDTO request, Usuario usuarioAutenticado) {
        validarPermissaoAdministrador(usuarioAutenticado);
        validarId(id);
        validarRequisicao(request);

        Usuario existente = buscarUsuarioOuFalhar(id);

        String emailNormalizado = normalizarEmail(request.email());
        usuarioRepository.buscarPorEmail(emailNormalizado)
                .filter(outro -> !outro.getId().equals(id))
                .ifPresent(outro -> {
                    throw new RegraDeNegocioException("Já existe outro usuário cadastrado com este e-mail.");
                });

        boolean ativo = request.ativo() != null ? request.ativo() : existente.isAtivo();
        if (!ativo && existente.getId().equals(usuarioAutenticado.getId())) {
            throw new RegraDeNegocioException("O administrador não pode desativar o próprio usuário.");
        }

        String senhaHash = existente.getSenhaHash();
        if (request.senha() != null && !request.senha().isBlank()) {
            if (request.senha().trim().length() < 6) {
                throw new RegraDeNegocioException("A nova senha deve ter pelo menos 6 caracteres.");
            }
            senhaHash = criptografiaSenha.gerarHash(request.senha());
        }

        // Recria a instância conforme o perfil escolhido para manter o polimorfismo correto.
        Usuario atualizado = Usuario.criar(
                existente.getId(),
                request.nome(),
                emailNormalizado,
                senhaHash,
                request.perfil(),
                ativo
        );
        Usuario salvo = usuarioRepository.salvar(atualizado);

        registradorLog.registrar("ATUALIZACAO_USUARIO",
                "Responsavel=" + usuarioAutenticado.getEmail()
                        + " | UsuarioId=" + salvo.getId()
                        + " | Email=" + salvo.getEmail()
                        + " | Perfil=" + salvo.getPerfil()
                        + " | Ativo=" + salvo.isAtivo());

        return toResponse(salvo);
    }

    public UsuarioResponseDTO alterarAtivo(Long id, Boolean ativo, Usuario usuarioAutenticado) {
        validarPermissaoAdministrador(usuarioAutenticado);
        validarId(id);
        if (ativo == null) {
            throw new RegraDeNegocioException("O campo ativo é obrigatório.");
        }

        if (!ativo && id.equals(usuarioAutenticado.getId())) {
            throw new RegraDeNegocioException("O administrador não pode desativar o próprio usuário.");
        }

        Usuario existente = buscarUsuarioOuFalhar(id);
        existente.alterarAtivo(ativo);
        Usuario salvo = usuarioRepository.salvar(existente);

        registradorLog.registrar("STATUS_USUARIO",
                "Responsavel=" + usuarioAutenticado.getEmail()
                        + " | UsuarioId=" + salvo.getId()
                        + " | Email=" + salvo.getEmail()
                        + " | Ativo=" + salvo.isAtivo());

        return toResponse(salvo);
    }

    public Usuario buscarDominioPorEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new RegraDeNegocioException("Usuário autenticado não identificado.");
        }
        return usuarioRepository.buscarPorEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário autenticado não encontrado."));
    }

    public UsuarioResponseDTO toResponse(Usuario usuario) {
        return new UsuarioResponseDTO(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getPerfil(),
                usuario.isAtivo()
        );
    }

    private static void validarSenhaObrigatoria(String senha) {
        if (senha == null || senha.isBlank() || senha.trim().length() < 6) {
            throw new RegraDeNegocioException("A senha deve ter pelo menos 6 caracteres.");
        }
    }

    private static void validarRequisicao(UsuarioRequestDTO request) {
        if (request == null) {
            throw new RegraDeNegocioException("Requisição de usuário não pode ser nula.");
        }
        if (request.perfil() == null) {
            throw new RegraDeNegocioException("O perfil do usuário é obrigatório.");
        }
    }

    private Usuario buscarUsuarioOuFalhar(Long id) {
        validarId(id);
        return usuarioRepository.buscarPorId(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado."));
    }

    private static void validarPermissaoAdministrador(Usuario usuario) {
        if (usuario == null || !usuario.podeGerenciarUsuarios()) {
            throw new RegraDeNegocioException("Somente administradores podem gerenciar usuários.");
        }
    }

    private static String normalizarEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new RegraDeNegocioException("O e-mail do usuário é obrigatório.");
        }
        return email.trim().toLowerCase();
    }

    private static void validarId(Long id) {
        if (id == null || id <= 0) {
            throw new RegraDeNegocioException("ID do usuário inválido.");
        }
    }
}

