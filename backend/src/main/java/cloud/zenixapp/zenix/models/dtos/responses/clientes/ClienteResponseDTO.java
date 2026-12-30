package cloud.zenixapp.zenix.models.dtos.responses.clientes;
import cloud.zenixapp.zenix.models.dtos.responses.planos.PlanosResponseDTO;
import cloud.zenixapp.zenix.models.dtos.responses.telefones.TelefoneClienteResponseDTO;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;

public record ClienteResponseDTO(
        String id,
        String nomeCliente,
        String email,
        String cpf,
        TelefoneClienteResponseDTO telefone,
        @JsonFormat(pattern = "dd-MM-yyyy")
        LocalDate dataRenovacao,
        int atendimentosMes,
        int vezesRetorno,
        int status,
        PlanosResponseDTO plano
) {
}
