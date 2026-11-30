package br.com.novaroupa.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class FotoLoteStorageService {
    public static final long MAX_BYTES = 2L * 1024 * 1024;
    private static final int MAX_ARQUIVOS = 3;
    private static final Pattern NOME_GERADO = Pattern.compile(
            "[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}\\.(?:jpg|png|webp)");
    private final Path diretorio;

    public FotoLoteStorageService(@Value("${app.storage.dir:./data/uploads}") String diretorio) {
        this.diretorio = Path.of(diretorio).toAbsolutePath().normalize();
    }

    public List<String> armazenar(MultipartFile[] arquivos) {
        if (arquivos == null || arquivos.length == 0 || arquivos.length > MAX_ARQUIVOS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Envie entre 1 e 3 fotos por lote");
        }
        List<Path> criados = new ArrayList<>();
        try {
            Files.createDirectories(diretorio);
            List<String> urls = new ArrayList<>();
            for (MultipartFile arquivo : arquivos) {
                validar(arquivo);
                String extensao = extensao(arquivo.getContentType());
                String nome = UUID.randomUUID() + extensao;
                Path destino = diretorio.resolve(nome).normalize();
                if (!destino.getParent().equals(diretorio)) throw new IOException("Caminho inválido");
                byte[] conteudo;
                try (InputStream input = arquivo.getInputStream()) {
                    conteudo = input.readNBytes((int) MAX_BYTES + 1);
                }
                if (conteudo.length == 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A foto não pode estar vazia");
                }
                if (conteudo.length > MAX_BYTES) {
                    throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE,
                            "Cada foto deve ter até 2 MB");
                }
                validarAssinatura(arquivo.getContentType(), conteudo);
                Files.createFile(destino);
                criados.add(destino);
                Files.write(destino, conteudo,
                        java.nio.file.StandardOpenOption.TRUNCATE_EXISTING,
                        java.nio.file.StandardOpenOption.WRITE);
                urls.add("/api/uploads/" + nome);
            }
            return urls;
        } catch (ResponseStatusException exception) {
            criados.forEach(path -> { try { Files.deleteIfExists(path); } catch (IOException ignored) { } });
            throw exception;
        } catch (IOException exception) {
            criados.forEach(path -> { try { Files.deleteIfExists(path); } catch (IOException ignored) { } });
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Não foi possível persistir as fotos", exception);
        }
    }

    public Path localizar(String nome) {
        if (!StringUtils.hasText(nome) || !NOME_GERADO.matcher(nome).matches()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Foto não encontrada");
        }
        Path arquivo = diretorio.resolve(nome).normalize();
        if (!arquivo.startsWith(diretorio)
                || !Files.isRegularFile(arquivo, LinkOption.NOFOLLOW_LINKS)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Foto não encontrada");
        }
        return arquivo;
    }

    public void removerUrls(List<String> urls) {
        if (urls == null) return;
        for (String url : urls) {
            if (url == null || !url.startsWith("/api/uploads/")) continue;
            try {
                Files.deleteIfExists(localizar(url.substring("/api/uploads/".length())));
            } catch (IOException ignored) { }
        }
    }

    private void validar(MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A foto não pode estar vazia");
        }
        if (arquivo.getSize() > MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Cada foto deve ter até 2 MB");
        }
        String contentType = arquivo.getContentType();
        if (!StringUtils.hasText(contentType)
                || !List.of("image/jpeg", "image/png", "image/webp").contains(contentType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Apenas JPEG, PNG ou WebP são aceitos");
        }
    }

    private void validarAssinatura(String contentType, byte[] conteudo) {
        boolean valida = switch (contentType) {
            case "image/jpeg" -> conteudo.length >= 3
                    && (conteudo[0] & 0xFF) == 0xFF
                    && (conteudo[1] & 0xFF) == 0xD8
                    && (conteudo[2] & 0xFF) == 0xFF;
            case "image/png" -> conteudo.length >= 8
                    && (conteudo[0] & 0xFF) == 0x89
                    && conteudo[1] == 0x50 && conteudo[2] == 0x4E && conteudo[3] == 0x47
                    && conteudo[4] == 0x0D && conteudo[5] == 0x0A
                    && conteudo[6] == 0x1A && conteudo[7] == 0x0A;
            case "image/webp" -> conteudo.length >= 12
                    && conteudo[0] == 'R' && conteudo[1] == 'I' && conteudo[2] == 'F' && conteudo[3] == 'F'
                    && conteudo[8] == 'W' && conteudo[9] == 'E' && conteudo[10] == 'B' && conteudo[11] == 'P';
            default -> false;
        };
        if (!valida) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "O conteúdo do arquivo não corresponde ao formato de imagem informado");
        }
    }

    private String extensao(String contentType) {
        return switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Formato de foto inválido");
        };
    }
}
