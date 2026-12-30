package cloud.zenixapp.zenix.services;

import cloud.zenixapp.zenix.configs.TenantContext;
import cloud.zenixapp.zenix.configs.exceptions.ConflictException;
import cloud.zenixapp.zenix.models.dtos.requests.FilaRequestDTO;
import cloud.zenixapp.zenix.models.dtos.responses.SuccessResponseDTO;
import cloud.zenixapp.zenix.models.dtos.responses.filas.FilaResponseSimplesDTO;
import cloud.zenixapp.zenix.models.entities.Usuarios;
import cloud.zenixapp.zenix.models.enums.StatusFilaEnum;
import cloud.zenixapp.zenix.models.enums.UsuariosRoleEnum;
import cloud.zenixapp.zenix.repositories.FilaAtendimentoRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AtendimentoServiceTest {

    @InjectMocks
    private FilaService filaService;

    @Mock
    private FilaAtendimentoRepository filaRepository;

    @Mock
    private UsuarioService usuarioService;

    private FilaRequestDTO clienteFila;
    private FilaRequestDTO clienteFila2;
    private Usuarios barbeiro;

    @BeforeEach
    void setUp() {
        TenantContext.setTenantId("tenant-1");

        barbeiro = new Usuarios();
        barbeiro.setId("barbeiro-1");
        barbeiro.setTenant("tenant-1");
        barbeiro.setNome("Barbeiro Teste");
        barbeiro.setEmail("barbeiro@teste.com");
        barbeiro.setGrupo(UsuariosRoleEnum.ADMIN);

        clienteFila = new FilaRequestDTO("Cliente Teste",
                new ArrayList<>(List.of("Corte")),
                "21999999999",
                "Pix",
                barbeiro.getId(),
                "unidade-1",
                false);

        clienteFila2 = new FilaRequestDTO("Cliente Teste 2",
                new ArrayList<>(List.of("Barba e Corte")),
                "21989995944",
                "Débito",
                "",
                "unidade-1",
                true);


    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void deve_lancar_excecao_do_cliente_presente_na_fila() {
        String tenant = TenantContext.getTenantId();
        when(filaRepository.verificarExistenciaCliente("Cliente Teste", tenant))
                .thenReturn(Optional.of(new FilaResponseSimplesDTO(
                        "Cliente Teste",
                        StatusFilaEnum.EM_ATENDIMENTO
                )));

        var exception = assertThrows(ConflictException.class, () ->
                filaService.inserirAtendimentoFila(clienteFila)
        );

        assertEquals("Cliente já está na fila", exception.getMessage());
        verify(filaRepository, never()).save(any());


    }

    @Test
    void deve_cadastrar_um_cliente_na_fila_sem_preferencia() {
        String tenant = TenantContext.getTenantId();
        when(filaRepository.verificarExistenciaCliente("Cliente Teste 2", tenant))
                .thenReturn(Optional.empty());

        assertThat(filaService.inserirAtendimentoFila(clienteFila2))
                .isEqualTo(new SuccessResponseDTO(
                        HttpStatus.OK.value(),
                        "Cliente inserido na fila com sucesso!"
                ));

        verify(usuarioService, never()).getUsuarioById(any());
        verifyNoInteractions(usuarioService);
        verify(filaRepository).save(any());


    }
    @Test
    void deve_cadastrar_um_cliente_na_fila_com_preferencia_por_barbeiro() {
        String tenant = TenantContext.getTenantId();
        when(filaRepository.verificarExistenciaCliente("Cliente Teste", tenant))
                .thenReturn(Optional.empty());

        when(usuarioService.getUsuarioById("barbeiro-1"))
                .thenReturn(barbeiro);

        assertThat(filaService.inserirAtendimentoFila(clienteFila))
                .isEqualTo(new SuccessResponseDTO(
                        HttpStatus.OK.value(),
                        "Cliente inserido na fila com sucesso!"
                ));

        verify(filaRepository).save(any());


    }

    @Test
    void deve_retornar_verdadeiro_para_clientes_presente_na_fila() {
        String tenant = TenantContext.getTenantId();
        when(filaRepository.verificarExistenciaCliente(clienteFila.nomeCliente(), tenant))
                .thenReturn(Optional.of(new FilaResponseSimplesDTO(
                        clienteFila.nomeCliente(),
                        StatusFilaEnum.EM_ATENDIMENTO
                )));

        assertTrue(filaService.verificarClienteNaFila(clienteFila.nomeCliente(), tenant));

    }

    @Test
    void deve_retornar_falso_para_clientes_presente_na_fila() {
        String tenant = TenantContext.getTenantId();
        when(filaRepository.verificarExistenciaCliente(clienteFila2.nomeCliente(), tenant))
                .thenReturn(Optional.empty());

        assertFalse(filaService.verificarClienteNaFila(clienteFila2.nomeCliente(), tenant));

    }
}