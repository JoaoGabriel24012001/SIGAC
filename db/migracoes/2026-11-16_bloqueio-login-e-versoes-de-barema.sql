-- ============================================================================
-- Migração 2026-11-16 — bloqueio por tentativas de login e versões de barema
--
-- Execute ANTES de publicar a versão da aplicação que traz estas mudanças:
-- com ddl-auto: validate, a aplicação não sobe se as tabelas e colunas
-- abaixo não existirem.
--
--   psql "$SPRING_DATASOURCE_URL_PSQL" -v ON_ERROR_STOP=1 -f db/migracoes/2026-11-16_bloqueio-login-e-versoes-de-barema.sql
--
-- (no Neon, também pode ser colado no SQL Editor do projeto).
--
-- O script só cria estruturas: não altera nem apaga dados existentes, e pode
-- ser executado mais de uma vez sem efeito colateral.
-- ============================================================================

BEGIN;

-- ── RF03: bloqueio temporário após tentativas de login sem sucesso ──────────
-- Uma linha por e-mail digitado em cada tela de login (equipe ou discente).
CREATE TABLE IF NOT EXISTS tentativa_login (
    id                uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    tipo_conta        varchar(20)  NOT NULL,
    identificador     varchar(150) NOT NULL,
    falhas            integer      NOT NULL DEFAULT 0,
    primeira_falha_em timestamp without time zone,
    ultima_falha_em   timestamp without time zone,
    bloqueado_ate     timestamp without time zone,
    criado_em         timestamp without time zone NOT NULL DEFAULT now(),
    atualizado_em     timestamp without time zone NOT NULL DEFAULT now(),
    CONSTRAINT uq_tentativa_login UNIQUE (tipo_conta, identificador),
    CONSTRAINT ck_tentativa_login_tipo CHECK (tipo_conta IN ('USUARIO', 'DISCENTE')),
    CONSTRAINT ck_tentativa_login_falhas CHECK (falhas >= 0)
);

CREATE INDEX IF NOT EXISTS idx_tentativa_login_bloqueado_ate
    ON tentativa_login (bloqueado_ate);

-- ── RF13: barema ativo ou inativo ───────────────────────────────────────────
-- Os baremas existentes continuam ativos.
ALTER TABLE barema ADD COLUMN IF NOT EXISTS ativo boolean NOT NULL DEFAULT true;
ALTER TABLE barema ADD COLUMN IF NOT EXISTS inativado_em timestamp without time zone;

-- ── RF12: histórico de versões do barema ────────────────────────────────────
-- Cada linha guarda uma cópia completa das regras (JSON) em um momento.
CREATE TABLE IF NOT EXISTS barema_versao (
    id                uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    barema_id         uuid         NOT NULL REFERENCES barema (id) ON DELETE CASCADE,
    numero            integer      NOT NULL,
    descricao         varchar(200) NOT NULL,
    snapshot          text         NOT NULL,
    registrado_por_id uuid         REFERENCES usuario (id) ON DELETE SET NULL,
    criado_em         timestamp without time zone NOT NULL DEFAULT now(),
    atualizado_em     timestamp without time zone NOT NULL DEFAULT now(),
    CONSTRAINT uq_barema_versao_numero UNIQUE (barema_id, numero),
    CONSTRAINT ck_barema_versao_numero CHECK (numero > 0)
);

COMMIT;
