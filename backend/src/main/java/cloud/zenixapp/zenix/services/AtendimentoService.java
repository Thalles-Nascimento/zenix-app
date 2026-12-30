package cloud.zenixapp.zenix.services;

import cloud.zenixapp.zenix.configs.TenantContext;
import cloud.zenixapp.zenix.configs.exceptions.ConflictException;
import cloud.zenixapp.zenix.configs.exceptions.NotFoundException;
import cloud.zenixapp.zenix.configs.mappers.AtendimentoMapper;
import cloud.zenixapp.zenix.configs.utils.HelpersLogs;
import cloud.zenixapp.zenix.models.dtos.requests.AtendimentoRequestDTO;
import cloud.zenixapp.zenix.models.dtos.responses.SuccessResponseDTO;
import cloud.zenixapp.zenix.models.dtos.responses.atendimentos.AtendimentoResponseDTO;
import cloud.zenixapp.zenix.models.entities.Atendimento;
import cloud.zenixapp.zenix.models.entities.Tenants;
import cloud.zenixapp.zenix.models.entities.Usuarios;
import cloud.zenixapp.zenix.repositories.AtendimentoRepository;
import lombok.extern.log4j.Log4j2;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

import static cloud.zenixapp.zenix.configs.utils.HelpersVar.*;


/**
 * <h2>
 *     Serviço que estabelece as regras de negócio do Domínio Atendimento.
 * </h2>
 * Métodos suportados:
 * {@link AtendimentoService#inserirAtendimento(AtendimentoRequestDTO) Inserir Atendimento}
 * {@link AtendimentoService#listarAtendimentosHojeByUsuario() Listar Atendimentos do Dia de um Usuário}
 * {@link AtendimentoService#listarTodosAtendimentos() Listar Atendimentos}
 * {@link AtendimentoService#listarHistorico() Listar Histórico de Atendimentos de um Usuário}
 * {@link AtendimentoService#deletarAtendimento(String) Deletar Atendimento}
 * {@link AtendimentoService#atualizarAtendimento(String, AtendimentoRequestDTO) Atualizar Atendimento}
 * {@link AtendimentoService#ativarAtendimento(String) Ativar Atendimento}
 *
 * @version 1.0
 * @author Thalles Nascimento
 */
@Log4j2
@Service
public class AtendimentoService {

    // Resposta padrão para 'log' de atendimentos encontrados
    private static final String ATENDIMENTO_FOUND = "Atendimentos encontrados";

    // Package padrão para 'log'
    private static final String LOGGER = "cloud.zenixapp.zenix.services.AtendimentoService";

    // Entidade padrão para 'log'
    private static final String ENTITY_NAME = "Atendimento";

    // Classe padrão para 'log'
    private static final String CLASS_NAME = "AtendimentoService";

    // Formatador de data para o padrão brasileiro.
    private final DateTimeFormatter currentDate = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final AtendimentoRepository atendimentoRepository;
    private final AtendimentoMapper atendimentoMapper;
    private final ClienteService clienteService;

    /**
     * <h2>
     *     Construtor padrão da classe AtendimentoService para automatizar a injeção de dependência gerenciada pelo Spring.
     * </h2>
     *
     * @param atendimentoRepository Repositório do domínio atendimento utilizado para realizar consultas no banco de dados.
     * @param atendimentoMapper Mapeia uma entidade para um DTO e vice-versa.
     * @param clienteService Classe responsável pelas regras de negócio do domínio cliente.
     * @see AtendimentoRepository
     * @see AtendimentoMapper
     * @see ClienteService
     * @see Tenants
     */
    public AtendimentoService(AtendimentoRepository atendimentoRepository, AtendimentoMapper atendimentoMapper, ClienteService clienteService) {
        this.atendimentoRepository = atendimentoRepository;
        this.atendimentoMapper = atendimentoMapper;
        this.clienteService = clienteService;
    }

    /**
     * <h2>
     *     Método para inserir um atendimento.
     * </h2>
     * <p>
     *     Este método é utilizado para inserção de um novo atendimento no sistema. Ele utiliza o método
     *     {@link ClienteService#atualizarRetornoDoCliente(String, String) Atualizar Retorno Cliente} para atualizar o retorno do cliente naquela barbearia.
     * </p>
     * @param atendimentoDTO DTO responsável pela exposição dos dados necessários para inserção do atendimento.
     * @return {@link SuccessResponseDTO}
     *
     * @throws NotFoundException Para usuários nulos
     * @see Transactional
     * @see SuccessResponseDTO
     */
    @Transactional(propagation = Propagation.REQUIRED)
    public SuccessResponseDTO inserirAtendimento(@NonNull AtendimentoRequestDTO atendimentoDTO){
        long inicio = System.currentTimeMillis();
        HelpersLogs.logInfoServices("Inserir atendimento", CLASS_NAME, "inserirAtendimento");

        Authentication userAuth = SecurityContextHolder.getContext().getAuthentication();
        if (userAuth == null) {
            HelpersLogs.logException(LOGGER, "inserirAtendimento");
            throw new NotFoundException("Não foi possível inserir atendimento!");
        }

        String tenantId = TenantContext.getTenantId();

        // Atualiza o atendimento usado como referência para o Plano e o retorno do cliente
        clienteService.atualizarRetornoDoCliente(atendimentoDTO.descricao(), tenantId);

        Atendimento atendimento = atendimentoMapper.inserirAtendimento(atendimentoDTO);

        atendimento.setDate(LocalDateTime.now(TIME_ZONE).format(currentDate));
        atendimento.setUsuarios((Usuarios) userAuth.getPrincipal());
        atendimento.setTenant(tenantId);


        atendimentoRepository.save(atendimento);

        SuccessResponseDTO successResponseDTO = new SuccessResponseDTO(
                HttpStatus.CREATED.value(),
                "Atendimento inserido com sucesso!"
        );

        long fim = System.currentTimeMillis();
        HelpersLogs.logResponse(CAMADA_SERVICE, ENTITY_NAME, HttpStatus.CREATED, successResponseDTO.message(), inicio, fim);

        return successResponseDTO;
    }

    /**
     * <h2>
     *     Método para listar os atendimentos do dia de um usuário.
     * </h2>
     * <p>
     *     Os atendimentos do dia são mostrados para o usuário que realizou a requisição, ou seja, o que está no contexto de segurança do sistema.
     * </p>
     * @return List<{@link AtendimentoResponseDTO}> - Pode retornar uma lista vazia.
     * @see AtendimentoResponseDTO
     */
    public List<AtendimentoResponseDTO> listarAtendimentosHojeByUsuario(){
        long inicio = System.currentTimeMillis();
        HelpersLogs.logInfoServices("Listar atendimento de hoje", CLASS_NAME, "listarAtendimentosHoje");

        Authentication userAuth = SecurityContextHolder.getContext().getAuthentication();
        if (userAuth == null) {
            HelpersLogs.logException(LOGGER, "listarAtendimentosHojeByUsuario");
            throw new NotFoundException("Não foi possível listar os atendimentos!");
        }

        List<AtendimentoResponseDTO> atendimentoResponseDTOList =
                atendimentoRepository.findByUsuariosAndDateAndTenant(
                        (Usuarios) userAuth.getPrincipal(),
                        LocalDateTime.now(TIME_ZONE).format(currentDate),
                        TenantContext.getTenantId()
                );

        if(atendimentoResponseDTOList.isEmpty()){
            HelpersLogs.logException(LOGGER, "listarAtendimentosHojeByUsuario");
            throw new NotFoundException(MESSAGE_EXCEPTION_NOT_FOUND);

        }

        long fim = System.currentTimeMillis();
        HelpersLogs.logResponse(CAMADA_SERVICE, ENTITY_NAME, HttpStatus.OK, ATENDIMENTO_FOUND, inicio, fim);

        return atendimentoResponseDTOList;
    }

    /**
     * <h2>
     *     Método para listar todos os atendimentos.
     * </h2>
     * <p>
     *     Este método é requisitado pelo administrador para listar todos os atendimentos da sua barbearia.
     * </p>
     * @return List<{@link AtendimentoResponseDTO}>
     *
     * @throws  NotFoundException Para lista vazia
     * @see AtendimentoResponseDTO
     */
    public List<AtendimentoResponseDTO> listarTodosAtendimentos(){
        long inicio = System.currentTimeMillis();
        HelpersLogs.logInfoServices("Listar todos os atendimentos", CLASS_NAME, "listarTodosAtendimentos");

        List<AtendimentoResponseDTO> atendimentoResponseDTOList = atendimentoRepository.findAllByTenant(TenantContext.getTenantId());

        if(atendimentoResponseDTOList.isEmpty()){
            HelpersLogs.logException(LOGGER, "listarTodosAtendimentos");
            throw new NotFoundException(MESSAGE_EXCEPTION_NOT_FOUND);

        }

        long fim = System.currentTimeMillis();
        HelpersLogs.logResponse(CAMADA_SERVICE, ENTITY_NAME, HttpStatus.OK, ATENDIMENTO_FOUND, inicio, fim);

        return atendimentoResponseDTOList;
    }

    /**
     * <h2>
     *     Método para listar todos os atendimentos de um usuário.
     * </h2>
     * <p>
     *     Este método lista o histórico de atendimentos de um usuário.
     * </p>
     * @return List<{@link AtendimentoResponseDTO}> - Pode retornar uma lista vazia.
     * @see AtendimentoResponseDTO
     */
    public List<AtendimentoResponseDTO> listarHistorico(){
        long inicio = System.currentTimeMillis();
        HelpersLogs.logInfoServices("Listar histórico", CLASS_NAME, "listarHistorico");

        Usuarios user = (Usuarios) Objects.requireNonNull(SecurityContextHolder.getContext().getAuthentication()).getPrincipal();
        List<AtendimentoResponseDTO> atendimentoResponseDTOList = atendimentoRepository.findByUsuariosAndTenant(user, TenantContext.getTenantId());

        if(atendimentoResponseDTOList.isEmpty()){
            HelpersLogs.logException(LOGGER, "listarHistorico");
            throw new NotFoundException(MESSAGE_EXCEPTION_NOT_FOUND);

        }

        long fim = System.currentTimeMillis();
        HelpersLogs.logResponse(CAMADA_SERVICE, ENTITY_NAME, HttpStatus.OK, ATENDIMENTO_FOUND, inicio, fim);
        return atendimentoResponseDTOList;
    }

    /**
     * <h2>
     *     Método para deletar um atendimento.
     * </h2>
     * <h6>Apenas o administrador pode deletar um atendimento</h6>
     * <p>
     *     Este método é utilizado para deletar um atendimento dado o 'ID'. Ele realizará um delete lógico, sem excluir fisicamente do banco de dados.
     *     Assim como inserir um atendimento atualiza o retorno de um cliente existente, o deletar atualiza o retorno também retirando o retorno do mesmo via
     *     {@link ClienteService#retiraRetornoCliente(String, String) ClienteService}
     * </p>
     * @param id ID do atendimento que será excluído.
     * @return {@link SuccessResponseDTO} e Status Code {@link HttpStatus#OK 200}.
     * @throws cloud.zenixapp.zenix.configs.exceptions.ConflictException Caso o atendimento já esteja excluído - {@link HttpStatus#CONFLICT 409}.
     * @throws cloud.zenixapp.zenix.configs.exceptions.NotFoundException Caso o atendimento não seja encontrado - {@link HttpStatus#NOT_FOUND 404}.
     * @see Transactional
     * @see SuccessResponseDTO
     * @see ConflictException
     * @see NotFoundException
     */
    @Transactional(propagation = Propagation.REQUIRED)
    public SuccessResponseDTO deletarAtendimento(String id) {
        long inicio = System.currentTimeMillis();
        HelpersLogs.logInfoServices("Deletar um atendimento", CLASS_NAME, "deletarAtendimento");

        String tenantId = TenantContext.getTenantId();
        return atendimentoRepository.findByIdAndTenant(id, tenantId)
                .map(atendimento -> {
                    if (atendimento.status() == -1) {
                        HelpersLogs.logException(LOGGER, "deletarAtendimento");
                        throw new ConflictException(MESSAGE_EXCEPTION_EXCLUIDO);

                    }
                    clienteService.retiraRetornoCliente(atendimento.descricao(), tenantId);

                    atendimentoRepository.deleteLogico(atendimento.id(), LocalDateTime.now(TIME_ZONE), tenantId);

                    SuccessResponseDTO successResponseDTO = new SuccessResponseDTO(
                            HttpStatus.OK.value(),
                            "Atendimento deletado com sucesso!"
                    );

                    long fim = System.currentTimeMillis();
                    HelpersLogs.logResponse(CAMADA_SERVICE, ENTITY_NAME, HttpStatus.OK, successResponseDTO.message(), inicio, fim);

                    return successResponseDTO;

                })
                .orElseThrow(() -> new NotFoundException(MESSAGE_EXCEPTION_NOT_FOUND));
    }

    /**
     * <h2>
     *     Método para atualizar um atendimento.
     * </h2>
     * <h6>Apenas o administrador pode atualizar um atendimento.</h6>
     * <p>
     *     Este método é utilizado para atualizar um atendimento dado um 'ID'. Ele receberá o 'ID' e também os campos, via DTO, que serão atualizados.
     *     Esses campos são mapeados para entidade via {@link AtendimentoMapper#atualizarAtendimento(Atendimento, AtendimentoRequestDTO) Atendimento Mapper}.
     * </p>
     * @param id 'ID' do atendimento que será atualizado
     * @param atendimentoRequestDTO DTO que expõe os campos que poderão ser atualizados
     * @return {@link SuccessResponseDTO} e Status Code {@link HttpStatus#OK 200}.
     * @throws cloud.zenixapp.zenix.configs.exceptions.ConflictException Caso o atendimento esteja excluído - {@link HttpStatus#CONFLICT 409}.
     * @throws cloud.zenixapp.zenix.configs.exceptions.NotFoundException Caso o atendimento não seja encontrado - {@link HttpStatus#NOT_FOUND 404}.
     * @see Transactional
     * @see SuccessResponseDTO
     * @see ConflictException
     * @see NotFoundException
     */
    @Transactional(propagation = Propagation.REQUIRED)
    public SuccessResponseDTO atualizarAtendimento(String id, AtendimentoRequestDTO atendimentoRequestDTO){
        long inicio = System.currentTimeMillis();
        HelpersLogs.logInfoServices("Atualizar um atendimento", CLASS_NAME, "atualizarAtendimento");

        return atendimentoRepository.findById(id, TenantContext.getTenantId())
                .map(atendimento -> {
                    if(atendimento.getStatus() == -1){
                        HelpersLogs.logException(LOGGER, "atualizarAtendimento");
                        throw new ConflictException(MESSAGE_EXCEPTION_EXCLUIDO);

                    }
                    atendimentoMapper.atualizarAtendimento(atendimento, atendimentoRequestDTO);

                    atendimentoRepository.save(atendimento);

                    SuccessResponseDTO successResponseDTO = new SuccessResponseDTO(
                            HttpStatus.OK.value(),
                            "Atendimento atualizado com sucesso!"
                    );

                    long fim = System.currentTimeMillis();
                    HelpersLogs.logResponse(CAMADA_SERVICE, ENTITY_NAME, HttpStatus.OK, successResponseDTO.message(), inicio, fim);

                    return successResponseDTO;

                })
                .orElseThrow(() -> new NotFoundException(MESSAGE_EXCEPTION_NOT_FOUND));
    }

    /**
     * <h2>
     *     Método para ativar um atendimento.
     * </h2>
     * <h6>Apenas o administrador pode ativar um atendimento.</h6>
     * <p>
     *     Este método é utilizado para ativar um atendimento excluído. Assim como inserir um atendimento atualiza o retorno de um cliente existente e o deletar retira o retorno do mesmo, este método atualiza o retorno do cliente
     *     também.
     *     {@link ClienteService#atualizarRetornoDoCliente(String, String) ClienteService}
     * </p>
     * @param id 'ID' do atendimento que será ativado
     * @return {@link SuccessResponseDTO} e Status Code {@link HttpStatus#OK 200}.
     * @throws cloud.zenixapp.zenix.configs.exceptions.ConflictException Caso o atendimento já esteja ativado - {@link HttpStatus#CONFLICT 409}.
     * @throws cloud.zenixapp.zenix.configs.exceptions.NotFoundException Caso o atendimento não seja encontrado - {@link HttpStatus#NOT_FOUND 404}.
     * @see Transactional
     * @see SuccessResponseDTO
     * @see ConflictException
     * @see NotFoundException
     */
    @Transactional
    public SuccessResponseDTO ativarAtendimento(String id){
        long inicio = System.currentTimeMillis();
        HelpersLogs.logInfoServices("Ativar um atendimento", CLASS_NAME, "ativarAtendimento");

        String tenantId = TenantContext.getTenantId();
        return atendimentoRepository.findByIdAndTenant(id, tenantId)
                .map(atendimento -> {
                    if(atendimento.status() == 1){
                        HelpersLogs.logException(LOGGER, "ativarAtendimento");
                        throw new ConflictException("Atendimento já está ativo!");

                    }

                    clienteService.atualizarRetornoDoCliente(atendimento.descricao(), tenantId);

                    atendimentoRepository.ativarAtendimento(atendimento.id(), tenantId);

                    SuccessResponseDTO successResponseDTO = new SuccessResponseDTO(
                            HttpStatus.OK.value(),
                            "Atendimento ativado com sucesso!"
                    );

                    long fim = System.currentTimeMillis();
                    HelpersLogs.logResponse(CAMADA_SERVICE, ENTITY_NAME, HttpStatus.OK, successResponseDTO.message(), inicio, fim);

                    return successResponseDTO;

                })
                .orElseThrow(() -> new NotFoundException(MESSAGE_EXCEPTION_NOT_FOUND));
    }

}
