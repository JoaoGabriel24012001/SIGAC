# SIGAC — Sistema Integrado de Gestão de Atividades Complementares

Plataforma web para o registro, a validação e o acompanhamento das atividades
complementares do Bacharelado em Sistemas de Informação do IFBA, Campus Vitória
da Conquista. Substitui o processo baseado em planilhas e documentos avulsos:
o discente registra as atividades e anexa os comprovantes, a comissão avalia
cada uma conforme o barema do curso e o sistema emite o parecer com código de
verificação de autenticidade.

Desenvolvido como Trabalho de Conclusão de Curso por João Gabriel Santos Meira,
com orientação do Prof. Alexandro dos Santos Silva e coorientação do
Prof. Crescencio Lima.

## Funcionalidades

- **Discente:** conclusão do cadastro a partir da matrícula importada, registro
  de atividades com comprovantes, painel de progresso por categoria do barema,
  envio para análise e consulta do parecer.
- **Comissão:** pré-análise e conferência dos comprovantes, análise colegiada
  (aprovar, rejeitar, devolver ou corrigir o enquadramento) e emissão do
  parecer.
- **Coordenação:** baremas por versão do PPC, com histórico de versões e
  inativação; catálogo de categorias, tipos de atividade e unidades;
  importação de discentes a partir da planilha do SUAP; gestão de usuários;
  relatórios exportáveis em planilha.
- **Público:** verificação da autenticidade de um parecer pelo código e pela
  data de emissão.
- **Segurança:** perfis de acesso (Super Administrador, Coordenador, Avaliador,
  Conferente e Discente), bloqueio temporário após tentativas de login sem
  sucesso e recuperação de senha por e-mail.

## Tecnologias

Java 25, Spring Boot 4 (Spring MVC, Spring Security, Spring Data JPA),
Thymeleaf, PostgreSQL, Apache POI, JUnit e Mockito. Publicação em contêiner
Docker (Render) com banco no Neon.

## Documentação

A pasta [`docs`](docs) reúne os artefatos de engenharia produzidos no TCC:

- [Documento de Especificação de Requisitos](docs/documento-de-requisitos.pdf):
  requisitos funcionais e não funcionais, com prioridades e regras de negócio.
- [Documento de Arquitetura](docs/documento-de-arquitetura.pdf): visão da
  arquitetura e registros de decisão arquitetural (ADR).
- [Quadro do Trello](docs/quadro-trello.xlsx): backlog do produto organizado
  em épicos, com a prioridade e a situação de cada item e o histórico do
  quadro.

## Executar localmente

1. Crie um banco PostgreSQL. A aplicação **valida** o esquema ao iniciar
   (`ddl-auto: validate`) e não o cria: as alterações de esquema ficam em
   [`db/migracoes`](db/migracoes) e precisam estar aplicadas.
2. Defina as variáveis de ambiente (os valores padrão servem para
   desenvolvimento):

   | Variável | Uso |
   |---|---|
   | `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` | Conexão com o banco |
   | `APP_URL_BASE` | Endereço público, usado nos links dos e-mails e no parecer |
   | `APP_UPLOADS_DIR` | Pasta dos comprovantes enviados |
   | `APP_EMAIL_HABILITADO`, `MAIL_USERNAME`, `MAIL_PASSWORD` | Envio de e-mails; desabilitado, a mensagem vai para o log |
   | `APP_LOGIN_MAX_TENTATIVAS`, `APP_LOGIN_JANELA_MINUTOS`, `APP_LOGIN_BLOQUEIO_MINUTOS` | Bloqueio por tentativas de login (padrão: 5 tentativas em 15 min, 15 min de bloqueio) |

   Credenciais nunca vão para o repositório: use variáveis de ambiente ou o
   arquivo `src/main/resources/application-local.yaml`, que é ignorado pelo Git.
3. Execute `./mvnw spring-boot:run` e acesse `http://localhost:8080`.

## Testes

`./mvnw test` executa os testes unitários da lógica de negócio e grava o
relatório de cobertura em `target/site/jacoco/index.html`. O teste de contexto
(`AtividadesComplementaresApplicationTests`) precisa do banco local com as
migrações aplicadas.

## Publicação

O `Dockerfile` gera a imagem e o `render.yaml` descreve o serviço no Render,
publicado a partir do branch `main`. Antes de publicar uma versão que altera o
banco, execute no banco de produção o script correspondente em
[`db/migracoes`](db/migracoes).
