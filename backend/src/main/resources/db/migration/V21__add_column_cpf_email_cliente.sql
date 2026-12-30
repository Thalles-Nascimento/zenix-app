
-- Adicionando duas colunas na tabela clientes
ALTER TABLE `clientes`
    ADD COLUMN cliente_email VARCHAR(100) DEFAULT NULL UNIQUE,
    ADD COLUMN cliente_cpf VARCHAR(11) DEFAULT NULL UNIQUE;

