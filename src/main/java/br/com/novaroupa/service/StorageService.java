package br.com.novaroupa.service;

import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.util.List;

/** Contrato modular de armazenamento de mídias (disco local, S3 ou Cloudinary). */
public interface StorageService {
    List<String> armazenar(MultipartFile[] arquivos);
    Path localizar(String nome);
    void removerUrls(List<String> urls);
}
