package cloud.zenixapp.zenix.services;

import cloud.zenixapp.zenix.configs.TenantContext;
import cloud.zenixapp.zenix.configs.exceptions.NotFoundException;
import cloud.zenixapp.zenix.configs.mappers.AtendimentoMapper;
import cloud.zenixapp.zenix.models.dtos.requests.AtendimentoRequestDTO;
import cloud.zenixapp.zenix.models.dtos.responses.SuccessResponseDTO;
import cloud.zenixapp.zenix.models.dtos.responses.atendimentos.AtendimentoResponseDTO;
import cloud.zenixapp.zenix.models.entities.Atendimento;
import cloud.zenixapp.zenix.models.entities.Usuarios;
import cloud.zenixapp.zenix.models.enums.UsuariosRoleEnum;
import cloud.zenixapp.zenix.repositories.AtendimentoRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import static cloud.zenixapp.zenix.configs.utils.HelpersVar.TIME_ZONE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AtendimentoServiceTest {

    @InjectMocks
    private AtendimentoService atendimentoService;

    @Mock
    private AtendimentoRepository atendimentoRepository;

    @Mock
    private AtendimentoMapper atendimentoMapper;

    @Mock
    private ClienteService clienteService;

    private AtendimentoRequestDTO atendimento1;
    private AtendimentoResponseDTO atendimentoResponseDTO;
    private Usuarios barbeiro;
    private final DateTimeFormatter currentDate = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @BeforeEach
    void setUp() {
        TenantContext.setTenantId("tenant-1");
        barbeiro = new Usuarios();
        barbeiro.setId("barbeiro-1");
        barbeiro.setTenant("tenant-1");
        barbeiro.setNome("Barbeiro Teste");
        barbeiro.setEmail("barbeiro@teste.com");
        barbeiro.setGrupo(UsuariosRoleEnum.ADMIN);

        atendimento1 = new AtendimentoRequestDTO("Cliente Teste",
                new ArrayList<>(List.of("Corte", "Barba")),
                "Pix",
                null,
                35.0
                );

        atendimentoResponseDTO = new AtendimentoResponseDTO(
                "atendimento-1",
                "Cliente teste",
                new ArrayList<>(List.of("Corte, Barba")),
                35.0,
                "Pix",
                "2026/12/30",
                null,
                1
        );


    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
        SecurityContextHolder.clearContext();

    }

    @Test
    @DisplayName("Inserir Atendimento - Salvar normalmente")
    void deve_salvar_atendimento() {
        var authentication = new UsernamePasswordAuthenticationToken(barbeiro, null, barbeiro.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authentication);

        Atendimento atendimento = new Atendimento(
                atendimento1.descricao(),
                atendimento1.servico(),
                atendimento1.valor(),
                atendimento1.formaPagamento(),
                atendimento1.observacao(),
                barbeiro
        );

        when(atendimentoMapper.inserirAtendimento(atendimento1))
                .thenReturn(atendimento);

        assertThat(atendimentoService.inserirAtendimento(atendimento1))
                .isEqualTo(new SuccessResponseDTO(
                        HttpStatus.CREATED.value(),
                        "Atendimento inserido com sucesso!"
                ));

        assertEquals(atendimentoMapper.inserirAtendimento(atendimento1), atendimento);

    }

    @Test
    @DisplayName("Inserir Atendimento - Lançar Exceção")
    void nao_deve_salvar_atendimento_user_null() {
        var exception = assertThrows(NotFoundException.class, () ->
            atendimentoService.inserirAtendimento(atendimento1)
        );

        assertEquals("Não foi possível inserir atendimento!", exception.getMessage());
        verify(atendimentoRepository, never()).save(any());

    }

    @Test
    @DisplayName("Listar Atendimento do Dia - Retorna um atendimento")
    void deve_retornar_pelo_menos_um_atendimento_do_dia() {
        var authentication = new UsernamePasswordAuthenticationToken(barbeiro, null, barbeiro.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authentication);
        String tenant = TenantContext.getTenantId();

        when(atendimentoRepository.findByUsuariosAndDateAndTenant(
                barbeiro,
                LocalDateTime.now(TIME_ZONE).format(currentDate),
                tenant)
        ).thenReturn(List.of(atendimentoResponseDTO));

        assertThat(atendimentoService.listarAtendimentosHojeByUsuario())
                .isEqualTo(List.of(atendimentoResponseDTO));


    }

    @Test
    @DisplayName("Listar Atendimento do Dia - Lança exceção para lista vazia")
    void deve_lancar_excecao_quando_lista_do_dia_for_vazia() {
        var authentication = new UsernamePasswordAuthenticationToken(barbeiro, null, barbeiro.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authentication);
        String tenant = TenantContext.getTenantId();

        when(atendimentoRepository.findByUsuariosAndDateAndTenant(
                barbeiro,
                LocalDateTime.now(TIME_ZONE).format(currentDate),
                tenant)
        ).thenReturn(List.of());

        var exception = assertThrows(NotFoundException.class, () ->
                atendimentoService.listarAtendimentosHojeByUsuario()
        );

        assertEquals("Não encontrado!", exception.getMessage());

    }

    @Test
    @DisplayName("Listar Atendimento do Dia - Lança exceção de usuário nulo")
    void deve_lancar_excecao_quando_usuario_for_null() {
        var exception = assertThrows(NotFoundException.class, () ->
                atendimentoService.listarAtendimentosHojeByUsuario()
        );

        assertEquals("Não foi possível listar os atendimentos!", exception.getMessage());

    }

    @Test
    @DisplayName("Listar Todos Atendimentos - Retorna um atendimento")
    void deve_retornar_pelo_menos_um_atendimento() {
        String tenant = TenantContext.getTenantId();

        when(atendimentoRepository.findAllByTenant(tenant))
                .thenReturn(List.of(atendimentoResponseDTO));

        assertThat(atendimentoService.listarTodosAtendimentos())
                .isEqualTo(List.of(atendimentoResponseDTO));


    }

    @Test
    @DisplayName("Listar Todos Atendimentos - Lança exceção para lista vazia")
    void deve_lancar_excecao_quando_lista_for_vazia() {
        String tenant = TenantContext.getTenantId();

        when(atendimentoRepository.findAllByTenant(tenant))
                .thenReturn(List.of());

        var exception = assertThrows(NotFoundException.class, () ->
                atendimentoService.listarTodosAtendimentos()
        );

        assertEquals("Não encontrado!", exception.getMessage());

    }

//    @Test
//    void deve_retornar_verdadeiro_para_clientes_presente_na_fila() {
//        String tenant = TenantContext.getTenantId();
//        when(filaRepository.verificarExistenciaCliente(clienteFila.nomeCliente(), tenant))
//                .thenReturn(Optional.of(new FilaResponseSimplesDTO(
//                        clienteFila.nomeCliente(),
//                        StatusFilaEnum.EM_ATENDIMENTO
//                )));
//
//        assertTrue(filaService.verificarClienteNaFila(clienteFila.nomeCliente(), tenant));
//
//    }
//
//    @Test
//    void deve_retornar_falso_para_clientes_presente_na_fila() {
//        String tenant = TenantContext.getTenantId();
//        when(filaRepository.verificarExistenciaCliente(clienteFila2.nomeCliente(), tenant))
//                .thenReturn(Optional.empty());
//
//        assertFalse(filaService.verificarClienteNaFila(clienteFila2.nomeCliente(), tenant));
//
//    }
}