package br.edu.ifba.atividades_complementares.service.impl;

import static br.edu.ifba.atividades_complementares.Fabrica.barema;
import static br.edu.ifba.atividades_complementares.Fabrica.discente;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import br.edu.ifba.atividades_complementares.Fabrica;
import br.edu.ifba.atividades_complementares.dto.request.DiscidenteCadastroRequest;
import br.edu.ifba.atividades_complementares.exception.NegocioException;
import br.edu.ifba.atividades_complementares.model.Barema;
import br.edu.ifba.atividades_complementares.model.Discente;
import br.edu.ifba.atividades_complementares.repository.BaremaRepository;
import br.edu.ifba.atividades_complementares.repository.DiscenteRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("DiscenteService — conclusão do cadastro e vínculo com o barema")
class DiscenteServiceImplTest {

    @Mock private DiscenteRepository discenteRepository;
    @Mock private BaremaRepository baremaRepository;
    @Mock private PasswordEncoder passwordEncoder;

    @InjectMocks
    private DiscenteServiceImpl servico;

    private Barema barema;
    private Discente preCadastrado;

    @BeforeEach
    void preparar() {
        barema = barema(200, 3);
        preCadastrado = discente(barema);
        preCadastrado.setSenhaHash(null);
        preCadastrado.setEmail(null);
    }

    private DiscidenteCadastroRequest pedido(String senha, String confirmacao) {
        return new DiscidenteCadastroRequest("Ana Teixeira", "ana@teste.invalid", senha, confirmacao,
                preCadastrado.getMatricula(), "(77) 99999-0000");
    }

    @Nested
    @DisplayName("Conclusão do cadastro (RF01)")
    class Cadastro {

        @Test
        @DisplayName("senha e confirmação precisam coincidir")
        void senhasDiferentes() {
            var ex = assertThrows(NegocioException.class, () -> servico.cadastrar(pedido("Senha#2026", "outra")));
            assertEquals("As senhas não conferem.", ex.getMessage());
        }

        @Test
        @DisplayName("a matrícula precisa ter sido importada pela coordenação")
        void matriculaNaoImportada() {
            when(discenteRepository.findByMatricula(preCadastrado.getMatricula())).thenReturn(Optional.empty());

            var ex = assertThrows(NegocioException.class, () -> servico.cadastrar(pedido("Senha#2026", "Senha#2026")));
            assertTrue(ex.getMessage().startsWith("Matrícula não encontrada"));
        }

        @Test
        @DisplayName("cadastro já concluído não é refeito")
        void jaConcluido() {
            preCadastrado.setSenhaHash("resumo");
            when(discenteRepository.findByMatricula(preCadastrado.getMatricula())).thenReturn(Optional.of(preCadastrado));

            var ex = assertThrows(NegocioException.class, () -> servico.cadastrar(pedido("Senha#2026", "Senha#2026")));
            assertTrue(ex.getMessage().contains("cadastro concluído"));
        }

        @Test
        @DisplayName("e-mail em uso por outro discente é recusado")
        void emailEmUso() {
            Discente outro = discente(barema);
            when(discenteRepository.findByMatricula(preCadastrado.getMatricula())).thenReturn(Optional.of(preCadastrado));
            when(discenteRepository.findByEmail("ana@teste.invalid")).thenReturn(Optional.of(outro));

            var ex = assertThrows(NegocioException.class, () -> servico.cadastrar(pedido("Senha#2026", "Senha#2026")));
            assertEquals("Já existe um cadastro com este e-mail.", ex.getMessage());
            verify(discenteRepository, never()).save(any());
        }

        @Test
        @DisplayName("conclui o cadastro guardando só o resumo da senha e preservando o barema")
        void conclui() {
            when(discenteRepository.findByMatricula(preCadastrado.getMatricula())).thenReturn(Optional.of(preCadastrado));
            when(discenteRepository.findByEmail("ana@teste.invalid")).thenReturn(Optional.empty());
            when(passwordEncoder.encode("Senha#2026")).thenReturn("resumo-bcrypt");
            when(discenteRepository.save(preCadastrado)).thenReturn(preCadastrado);

            servico.cadastrar(pedido("Senha#2026", "Senha#2026"));

            assertEquals("resumo-bcrypt", preCadastrado.getSenhaHash());
            assertEquals("ana@teste.invalid", preCadastrado.getEmail());
            assertSame(barema, preCadastrado.getBarema());
        }
    }

    @Nested
    @DisplayName("Vínculo com barema (RF13)")
    class Vinculo {

        @Test
        @DisplayName("barema inativo não é atribuído a quem ainda não o tem")
        void inativoParaNovo() {
            Discente semBarema = discente(null);
            Barema inativo = Fabrica.barema(200, 3);
            inativo.inativar(LocalDateTime.now());
            when(discenteRepository.findById(semBarema.getId())).thenReturn(Optional.of(semBarema));
            when(baremaRepository.findById(inativo.getId())).thenReturn(Optional.of(inativo));

            var ex = assertThrows(NegocioException.class, () -> servico.alterarBarema(semBarema.getId(), inativo.getId()));
            assertTrue(ex.getMessage().contains("está inativo"));
            assertNull(semBarema.getBarema());
            verify(discenteRepository, never()).save(any());
        }

        @Test
        @DisplayName("quem já tem o barema inativo o mantém")
        void inativoParaQuemJaTem() {
            Discente d = discente(barema);
            barema.inativar(LocalDateTime.now());
            when(discenteRepository.findById(d.getId())).thenReturn(Optional.of(d));
            when(baremaRepository.findById(barema.getId())).thenReturn(Optional.of(barema));

            servico.alterarBarema(d.getId(), barema.getId());

            assertSame(barema, d.getBarema());
            verify(discenteRepository).save(d);
        }

        @Test
        @DisplayName("barema ativo é atribuído; campo vazio remove o vínculo")
        void atribuiERemove() {
            Discente d = discente(null);
            when(discenteRepository.findById(d.getId())).thenReturn(Optional.of(d));
            when(baremaRepository.findById(barema.getId())).thenReturn(Optional.of(barema));

            servico.alterarBarema(d.getId(), barema.getId());
            assertSame(barema, d.getBarema());

            servico.alterarBarema(d.getId(), null);
            assertNull(d.getBarema());
        }
    }
}
