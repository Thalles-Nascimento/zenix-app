package cloud.zenixapp.zenix.models.dtos.responses.clientes;

import cloud.zenixapp.zenix.models.dtos.responses.planos.PlanosClienteResumoResponseDTO;
import cloud.zenixapp.zenix.models.dtos.responses.telefones.TelefoneClienteResponseDTO;

public record ClienteSimplesPlanosResponseDTO(
        String id,
        String nomeCliente,
        String email,
        String cpf,
        TelefoneClienteResponseDTO telefone,
        int status,
        PlanosClienteResumoResponseDTO plano
) {
}
