package cloud.zenixapp.zenix.models.dtos.responses.filas;

import cloud.zenixapp.zenix.models.enums.StatusFilaEnum;

import java.time.LocalTime;
import java.util.List;

public record FilaResponseSimplesDTO(
        String nomeCliente,
        StatusFilaEnum status

) {
}
