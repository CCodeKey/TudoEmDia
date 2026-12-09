-- Pedidos de redefinição de senha (RN97 a RN99).
-- Guarda só o hash do token; o token em si vai apenas no link do e-mail.
-- O registro é apagado ao ser usado, ao vencer (rotina diária) e quando a pessoa pede um novo link.
CREATE TABLE recuperacao_senha (
    id_recuperacao VARCHAR(36) PRIMARY KEY,
    id_usuario     VARCHAR(36) NOT NULL REFERENCES usuario (id_usuario) ON DELETE CASCADE,
    token_hash     VARCHAR(64) NOT NULL UNIQUE,
    data_criacao   TIMESTAMP   NOT NULL,
    data_expiracao TIMESTAMP   NOT NULL
);

CREATE INDEX idx_recuperacao_senha_usuario ON recuperacao_senha (id_usuario);
CREATE INDEX idx_recuperacao_senha_expiracao ON recuperacao_senha (data_expiracao);
