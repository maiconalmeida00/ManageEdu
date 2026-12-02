package com.enterprise.manageedu.application.usecase;

import com.enterprise.manageedu.application.dto.AnexoResponseDTO;
import com.enterprise.manageedu.application.dto.ArquivoDownloadDTO;
import com.enterprise.manageedu.application.dto.ArquivoUploadDTO;
import com.enterprise.manageedu.application.port.ArmazenamentoArquivo;
import com.enterprise.manageedu.application.port.RegistradorLogAtividade;
import com.enterprise.manageedu.domain.exception.RegraDeNegocioException;
import com.enterprise.manageedu.domain.exception.ResourceNotFoundException;
import com.enterprise.manageedu.domain.model.Anexo;
import com.enterprise.manageedu.domain.model.TipoAnexo;
import com.enterprise.manageedu.domain.model.Usuario;
import com.enterprise.manageedu.domain.repository.AnexoRepository;
import com.enterprise.manageedu.domain.repository.LeadRepository;
import com.enterprise.manageedu.domain.repository.OportunidadeRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class AnexoUseCase {

    private static final long TAMANHO_MAXIMO_FOTO = 5L * 1024 * 1024;
    private static final long TAMANHO_MAXIMO_ANEXO = 10L * 1024 * 1024;

    private static final Map<String, String> EXTENSOES_POR_CONTENT_TYPE_FOTO = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp"
    );

    private static final Map<String, String> EXTENSOES_POR_CONTENT_TYPE_ANEXO = Map.of(
            "application/pdf", ".pdf",
            "image/jpeg", ".jpg",
            "image/png", ".png"
    );

    private static final Set<String> EXTENSOES_FOTO = Set.of(".jpg", ".jpeg", ".png", ".webp");
    private static final Set<String> EXTENSOES_ANEXO = Set.of(".pdf", ".jpg", ".jpeg", ".png");

    private final AnexoRepository anexoRepository;
    private final LeadRepository leadRepository;
    private final OportunidadeRepository oportunidadeRepository;
    private final ArmazenamentoArquivo armazenamento;
    private final RegistradorLogAtividade registradorLog;

    public AnexoUseCase(
            AnexoRepository anexoRepository,
            LeadRepository leadRepository,
            OportunidadeRepository oportunidadeRepository,
            ArmazenamentoArquivo armazenamento,
            RegistradorLogAtividade registradorLog
    ) {
        this.anexoRepository = anexoRepository;
        this.leadRepository = leadRepository;
        this.oportunidadeRepository = oportunidadeRepository;
        this.armazenamento = armazenamento;
        this.registradorLog = registradorLog;
    }

    public AnexoResponseDTO enviarFotoLead(Long leadId, ArquivoUploadDTO arquivo, Usuario usuario) {
        validarUsuario(usuario);
        validarExistenciaLead(leadId);

        String extensao = validarArquivo(arquivo, TAMANHO_MAXIMO_FOTO, EXTENSOES_POR_CONTENT_TYPE_FOTO, EXTENSOES_FOTO,
                "A foto deve ser JPG, PNG ou WEBP com no máximo 5 MB.");

        List<Anexo> fotosAnteriores = anexoRepository.listarPorLeadIdETipo(leadId, TipoAnexo.FOTO_LEAD);
        Anexo salvo = salvarArquivoEVinculo(arquivo, extensao, TipoAnexo.FOTO_LEAD, leadId, null, usuario);

        // Remove fotos antigas para evitar arquivos órfãos no disco ao substituir a foto do lead.
        for (var anterior : fotosAnteriores) {
            anexoRepository.remover(anterior.getId());
            armazenamento.removerSilenciosamente(anterior.getNomeInterno());
        }

        registradorLog.registrar("UPLOAD_FOTO_LEAD",
                "Responsavel=" + usuario.getEmail() + " | LeadId=" + leadId + " | AnexoId=" + salvo.getId());
        return toResponse(salvo);
    }

    public AnexoResponseDTO enviarAnexoLead(Long leadId, ArquivoUploadDTO arquivo, Usuario usuario) {
        validarUsuario(usuario);
        validarExistenciaLead(leadId);

        String extensao = validarArquivoAnexo(arquivo);

        Anexo salvo = salvarArquivoEVinculo(arquivo, extensao, TipoAnexo.ANEXO_LEAD, leadId, null, usuario);
        registradorLog.registrar("UPLOAD_ANEXO_LEAD",
                "Responsavel=" + usuario.getEmail() + " | LeadId=" + leadId + " | AnexoId=" + salvo.getId());
        return toResponse(salvo);
    }

    public AnexoResponseDTO enviarAnexoOportunidade(Long oportunidadeId, ArquivoUploadDTO arquivo, Usuario usuario) {
        validarUsuario(usuario);
        validarExistenciaOportunidade(oportunidadeId);

        String extensao = validarArquivoAnexo(arquivo);

        Anexo salvo = salvarArquivoEVinculo(arquivo, extensao, TipoAnexo.ANEXO_OPORTUNIDADE, null, oportunidadeId, usuario);
        registradorLog.registrar("UPLOAD_ANEXO_OPORTUNIDADE",
                "Responsavel=" + usuario.getEmail() + " | OportunidadeId=" + oportunidadeId + " | AnexoId=" + salvo.getId());
        return toResponse(salvo);
    }

    public List<AnexoResponseDTO> listarAnexosLead(Long leadId) {
        validarExistenciaLead(leadId);
        return anexoRepository.listarPorLeadIdETipo(leadId, TipoAnexo.ANEXO_LEAD).stream()
                .map(AnexoUseCase::toResponse)
                .toList();
    }

    public List<AnexoResponseDTO> listarAnexosOportunidade(Long oportunidadeId) {
        validarExistenciaOportunidade(oportunidadeId);
        return anexoRepository.listarPorOportunidadeId(oportunidadeId).stream()
                .map(AnexoUseCase::toResponse)
                .toList();
    }

    public ArquivoDownloadDTO buscarFotoLead(Long leadId) {
        validarId(leadId, "ID do lead inválido.");
        List<Anexo> fotos = anexoRepository.listarPorLeadIdETipo(leadId, TipoAnexo.FOTO_LEAD);
        if (fotos.isEmpty()) {
            throw new ResourceNotFoundException("Foto do lead não encontrada.");
        }
        Anexo foto = fotos.get(0);
        return new ArquivoDownloadDTO(foto, armazenamento.carregar(foto.getNomeInterno()));
    }

    public ArquivoDownloadDTO buscarParaDownload(Long anexoId) {
        Anexo anexo = buscarAnexoOuFalhar(anexoId);
        return new ArquivoDownloadDTO(anexo, armazenamento.carregar(anexo.getNomeInterno()));
    }

    public void remover(Long anexoId, Usuario usuario) {
        validarUsuario(usuario);
        Anexo anexo = buscarAnexoOuFalhar(anexoId);

        anexoRepository.remover(anexoId);
        armazenamento.removerSilenciosamente(anexo.getNomeInterno());

        registradorLog.registrar("REMOCAO_ANEXO",
                "Responsavel=" + usuario.getEmail() + " | AnexoId=" + anexoId + " | Tipo=" + anexo.getTipo());
    }

    private Anexo salvarArquivoEVinculo(
            ArquivoUploadDTO arquivo,
            String extensao,
            TipoAnexo tipo,
            Long leadId,
            Long oportunidadeId,
            Usuario usuario
    ) {
        String nomeInterno = armazenamento.salvar(arquivo.conteudo(), extensao);
        try {
            String nomeOriginal = arquivo.nomeOriginal() != null && !arquivo.nomeOriginal().isBlank()
                    ? arquivo.nomeOriginal()
                    : "arquivo" + extensao;

            Anexo anexo = new Anexo(
                    nomeOriginal,
                    nomeInterno,
                    arquivo.contentType(),
                    arquivo.tamanhoBytes(),
                    tipo,
                    leadId,
                    oportunidadeId,
                    usuario.getId(),
                    LocalDateTime.now()
            );
            return anexoRepository.salvar(anexo);
        } catch (RuntimeException ex) {
            // Evita deixar arquivo órfão no disco caso a persistência no banco falhe.
            armazenamento.removerSilenciosamente(nomeInterno);
            throw ex;
        }
    }

    private static String validarArquivoAnexo(ArquivoUploadDTO arquivo) {
        return validarArquivo(arquivo, TAMANHO_MAXIMO_ANEXO, EXTENSOES_POR_CONTENT_TYPE_ANEXO, EXTENSOES_ANEXO,
                "O anexo deve ser PDF, JPG ou PNG com no máximo 10 MB.");
    }

    // Valida tanto o Content-Type quanto a extensão do nome para evitar arquivos disfarçados.
    private static String validarArquivo(
            ArquivoUploadDTO arquivo,
            long tamanhoMaximo,
            Map<String, String> extensoesPorContentType,
            Set<String> extensoesPermitidas,
            String mensagemErroTipo
    ) {
        if (arquivo == null || arquivo.conteudo() == null || arquivo.tamanhoBytes() <= 0) {
            throw new RegraDeNegocioException("Nenhum arquivo foi enviado.");
        }
        if (arquivo.tamanhoBytes() > tamanhoMaximo) {
            throw new RegraDeNegocioException(mensagemErroTipo);
        }

        String contentType = arquivo.contentType();
        String contentTypeNormalizado = contentType != null ? contentType.toLowerCase() : null;
        if (contentTypeNormalizado == null || !extensoesPorContentType.containsKey(contentTypeNormalizado)) {
            throw new RegraDeNegocioException(mensagemErroTipo);
        }

        String nomeOriginal = arquivo.nomeOriginal();
        if (nomeOriginal != null && nomeOriginal.contains(".")) {
            String ext = nomeOriginal.substring(nomeOriginal.lastIndexOf('.')).toLowerCase();
            if (!extensoesPermitidas.contains(ext)) {
                throw new RegraDeNegocioException(mensagemErroTipo);
            }
        }

        return extensoesPorContentType.get(contentTypeNormalizado);
    }

    private void validarExistenciaLead(Long leadId) {
        validarId(leadId, "ID do lead inválido.");
        leadRepository.buscarPorId(leadId)
                .orElseThrow(() -> new ResourceNotFoundException("Lead não encontrado."));
    }

    private void validarExistenciaOportunidade(Long oportunidadeId) {
        validarId(oportunidadeId, "ID da oportunidade inválido.");
        oportunidadeRepository.buscarPorId(oportunidadeId)
                .orElseThrow(() -> new ResourceNotFoundException("Oportunidade não encontrada."));
    }

    private Anexo buscarAnexoOuFalhar(Long anexoId) {
        validarId(anexoId, "ID do anexo inválido.");
        return anexoRepository.buscarPorId(anexoId)
                .orElseThrow(() -> new ResourceNotFoundException("Anexo não encontrado."));
    }

    private static void validarUsuario(Usuario usuario) {
        if (usuario == null) {
            throw new RegraDeNegocioException("Usuário autenticado é obrigatório.");
        }
    }

    private static void validarId(Long id, String mensagem) {
        if (id == null || id <= 0) {
            throw new RegraDeNegocioException(mensagem);
        }
    }

    private static AnexoResponseDTO toResponse(Anexo anexo) {
        return new AnexoResponseDTO(
                anexo.getId(),
                anexo.getNomeOriginal(),
                anexo.getContentType(),
                anexo.getTamanhoBytes(),
                anexo.getTipo(),
                anexo.getLeadId(),
                anexo.getOportunidadeId(),
                anexo.getDataUpload(),
                "/api/anexos/" + anexo.getId() + "/arquivo"
        );
    }
}
