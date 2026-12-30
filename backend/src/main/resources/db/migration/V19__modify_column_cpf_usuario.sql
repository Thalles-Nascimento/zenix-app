
-- Modificando a coluna CPF da tabela usuarios
ALTER TABLE `usuarios`
    MODIFY COLUMN usuario_cpf varchar(11) DEFAULT NULL;