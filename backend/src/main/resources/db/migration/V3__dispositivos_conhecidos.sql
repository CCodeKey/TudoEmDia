-- Navegadores em que cada usuário já entrou, para avisar por e-mail sobre acessos de um dispositivo novo (RN95).
-- O cookie identifica o navegador; cada conta que entra nele ganha o seu próprio registro, sem limite de pessoas.
-- Guarda só o hash do token do cookie e uma descrição genérica (navegador e sistema); o IP não é gravado (RNF14).
CREATE TABLE dispositivo_conhecido (
    id_dispositivo VARCHAR(36)  PRIMARY KEY,
    id_usuario     VARCHAR(36)  NOT NULL REFERENCES usuario (id_usuario) ON DELETE CASCADE,
    hash_token     VARCHAR(64)  NOT NULL,
    descricao      VARCHAR(100) NOT NULL,
    ultimo_acesso  TIMESTAMP    NOT NULL,
    data_criacao   TIMESTAMP    NOT NULL,
    -- Um único registro por navegador e conta (RN95)
    UNIQUE (id_usuario, hash_token)
);

CREATE INDEX idx_dispositivo_conhecido_hash_token ON dispositivo_conhecido (hash_token);
CREATE INDEX idx_dispositivo_conhecido_ultimo_acesso ON dispositivo_conhecido (ultimo_acesso);
