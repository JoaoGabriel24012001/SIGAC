package br.edu.ifba.atividades_complementares.service.impl;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import br.edu.ifba.atividades_complementares.exception.NegocioException;
import br.edu.ifba.atividades_complementares.service.ArmazenamentoArquivoService;
import jakarta.annotation.PostConstruct;

@Service
public class ArmazenamentoArquivoServiceImpl implements ArmazenamentoArquivoService {

    private final Path diretorioBase;
    private final long tamanhoMaximoBytes;

    /** Extensões aceitas como comprovante. */
    private static final List<String> EXTENSOES_PERMITIDAS =
            List.of("pdf", "png", "jpg", "jpeg");

    /** Tipos MIME correspondentes. Checar os dois evita renomear .exe para .pdf. */
    private static final List<String> TIPOS_PERMITIDOS =
            List.of("application/pdf", "image/png", "image/jpeg");

    public ArmazenamentoArquivoServiceImpl(
            @Value("${app.armazenamento.diretorio:./uploads/comprovantes}") String diretorio,
            @Value("${app.armazenamento.tamanho-maximo-mb:5}") long tamanhoMaximoMb
    ) {
        this.diretorioBase = Paths.get(diretorio).toAbsolutePath().normalize();
        this.tamanhoMaximoBytes = tamanhoMaximoMb * 1024 * 1024;
    }

    @PostConstruct
    void prepararDiretorio() {
        try {
            Files.createDirectories(diretorioBase);
        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Não foi possível criar o diretório de comprovantes: " + diretorioBase, ex);
        }
    }

    @Override
    public String armazenar(MultipartFile arquivo) {
        validar(arquivo);

        String extensao = extensaoDe(arquivo.getOriginalFilename());
        // O nome em disco é gerado pelo sistema. O nome enviado pelo usuário
        // nunca compõe o caminho — é o que impede path traversal.
        String nomeArmazenado = UUID.randomUUID() + "." + extensao;
        Path destino = diretorioBase.resolve(nomeArmazenado).normalize();

        // Defesa extra: o destino tem que continuar dentro do diretório base.
        if (!destino.startsWith(diretorioBase)) {
            throw new NegocioException("Caminho de destino inválido para o arquivo.");
        }

        try (InputStream in = arquivo.getInputStream()) {
            Files.copy(in, destino, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new NegocioException("Falha ao gravar o comprovante: " + ex.getMessage(), ex);
        }

        return nomeArmazenado;
    }

    @Override
    public Resource carregar(String nomeArmazenado) {
        if (nomeArmazenado == null || nomeArmazenado.isBlank()) {
            throw new NegocioException("Comprovante inválido.");
        }
        // Só aceita o nome puro do arquivo: barra, contrabarra ou ".." saem fora.
        if (nomeArmazenado.contains("/") || nomeArmazenado.contains("\\")
                || nomeArmazenado.contains("..")) {
            throw new NegocioException("Comprovante inválido.");
        }

        Path caminho = diretorioBase.resolve(nomeArmazenado).normalize();
        if (!caminho.startsWith(diretorioBase)) {
            throw new NegocioException("Comprovante inválido.");
        }

        try {
            Resource recurso = new UrlResource(caminho.toUri());
            if (!recurso.exists() || !recurso.isReadable()) {
                throw new NegocioException("Comprovante não encontrado no servidor.");
            }
            return recurso;
        } catch (java.net.MalformedURLException ex) {
            throw new NegocioException("Comprovante não encontrado no servidor.", ex);
        }
    }

    @Override
    public void excluir(String nomeArmazenado) {
        if (nomeArmazenado == null || nomeArmazenado.isBlank()) return;
        if (nomeArmazenado.contains("/") || nomeArmazenado.contains("\\")
                || nomeArmazenado.contains("..")) {
            return;
        }
        try {
            Path caminho = diretorioBase.resolve(nomeArmazenado).normalize();
            if (caminho.startsWith(diretorioBase)) {
                Files.deleteIfExists(caminho);
            }
        } catch (IOException ex) {
            // Falha ao apagar o arquivo físico não deve derrubar a operação
            // de negócio; o registro no banco já foi removido.
        }
    }

    // ────────────────────────────────────────────────────────────────────────

    private void validar(MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new NegocioException("Envie um arquivo de comprovante.");
        }
        if (arquivo.getSize() > tamanhoMaximoBytes) {
            throw new NegocioException(
                    "O arquivo \"" + nomeSeguro(arquivo.getOriginalFilename())
                    + "\" excede o tamanho máximo de " + (tamanhoMaximoBytes / (1024 * 1024)) + " MB.");
        }

        String extensao = extensaoDe(arquivo.getOriginalFilename());
        if (!EXTENSOES_PERMITIDAS.contains(extensao)) {
            throw new NegocioException(
                    "Formato não aceito em \"" + nomeSeguro(arquivo.getOriginalFilename())
                    + "\". Envie PDF, PNG ou JPG.");
        }

        String tipo = arquivo.getContentType();
        if (tipo == null || !TIPOS_PERMITIDOS.contains(tipo.toLowerCase(Locale.ROOT))) {
            throw new NegocioException(
                    "O conteúdo de \"" + nomeSeguro(arquivo.getOriginalFilename())
                    + "\" não corresponde a um PDF, PNG ou JPG.");
        }
    }

    private String extensaoDe(String nomeArquivo) {
        if (nomeArquivo == null) return "";
        int ponto = nomeArquivo.lastIndexOf('.');
        if (ponto < 0 || ponto == nomeArquivo.length() - 1) return "";
        return nomeArquivo.substring(ponto + 1).toLowerCase(Locale.ROOT);
    }

    /** Nome do arquivo sem diretórios, para exibir em mensagens com segurança. */
    static String nomeSeguro(String nomeOriginal) {
        if (nomeOriginal == null || nomeOriginal.isBlank()) return "arquivo";
        String limpo = Paths.get(nomeOriginal).getFileName().toString();
        return limpo.length() > 255 ? limpo.substring(0, 255) : limpo;
    }
}
