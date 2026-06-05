package br.edu.ifba.atividades_complementares.dto.response;

public record LinhaErroImportacao(
        int numeroLinha,
        String matricula,
        String motivo
) {}
