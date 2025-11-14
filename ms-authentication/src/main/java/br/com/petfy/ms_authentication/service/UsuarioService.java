package br.com.petfy.ms_authentication.service;

import br.com.petfy.ms_authentication.client.ClinicaClient;
import br.com.petfy.ms_authentication.client.TutorClint;
import br.com.petfy.ms_authentication.client.ValidacaoClient;
import br.com.petfy.ms_authentication.dto.ApiResponseDTO;
import br.com.petfy.ms_authentication.dto.TutorCadastroRequest;
import br.com.petfy.ms_authentication.dto.VeterinarioCadastroRequest;
import br.com.petfy.ms_authentication.dto.VeterinarioResponseDTO;
import br.com.petfy.ms_authentication.mailing.AccountVerificationEmailContext;
import br.com.petfy.ms_authentication.mailing.EmailService;
import br.com.petfy.ms_authentication.model.SecureToken;
import br.com.petfy.ms_authentication.model.Usuario;
import br.com.petfy.ms_authentication.repository.UserRepository;
import ch.qos.logback.classic.Logger;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.mail.MessagingException;
import jakarta.transaction.Transactional;
import org.apache.commons.lang.BooleanUtils;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.thymeleaf.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class UsuarioService {

    private static final Logger log = (Logger) LoggerFactory.getLogger(UsuarioService.class);

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ValidacaoClient validacaoClient;

    @Autowired
    private ClinicaClient clinicaClient;

    @Autowired
    private TutorClint tutorClint;

    @Autowired
    private SecureTokenService tokenService;

    @Autowired
    private EmailService emailService;

    @Value("${app.base-url}")
    private String baseUrl;


    @Transactional
    public void cadastrarVeterinario(VeterinarioCadastroRequest dados) throws Exception {


        System.out.println("Etapa 1: Validando CRMV...");

        String encryptedPassword = new BCryptPasswordEncoder().encode(dados.password());

        var requestValidacao = new ValidacaoClient.CrmvRequest(dados.crmv(), dados.uf(), dados.tipoInscricao());
        ResponseEntity<String> responseValidacao;

        try {
            responseValidacao = validacaoClient.validarCrmv(requestValidacao);
            System.out.println(responseValidacao);

        } catch (Exception e) {
            // Se a chamada falhar (ex: ms-validacao fora do ar), lança um erro.
            throw new RuntimeException("Falha na comunicação com o serviço de validação: " + e.getMessage());
        }

        ObjectMapper objectMapper = new ObjectMapper();

        String jsonResponse = responseValidacao.getBody();

        List<ApiResponseDTO> apiResponse = objectMapper.readValue(
                jsonResponse,
                new TypeReference<List<ApiResponseDTO>>() {
                }
        );

        if (apiResponse.isEmpty() || apiResponse.get(0).resultados().isEmpty()) {
            throw new RuntimeException("CRMV não encontrado na consulta externa.");
        }

        VeterinarioResponseDTO dadosCrus = apiResponse.get(0).resultados().get(0);

        if (!"ativo".equalsIgnoreCase(dadosCrus.situacao())) {
            throw new RuntimeException("O CRMV informado não está ativo. Cadastro não permitido." + dadosCrus.crmv());

        }

        Usuario novoUsuario = new Usuario(dados.login(), encryptedPassword, dados.role());

        Usuario usuarioSalvo = userRepository.save(novoUsuario);
        sendVerificationEmail(usuarioSalvo);
        System.out.println("Conta de acesso criada com ID: " + usuarioSalvo.getId());

        // --- ETAPA 3: CRIAR O PERFIL PROFISSIONAL CHAMANDO O MS-CLINICA ---
        System.out.println("Etapa 3: Solicitando criação do perfil profissional no ms-clinica...");
        var requestPerfil = new ClinicaClient.VeterinarioProfileRequest(
                dados.nome(),      // Usa o nome oficial validado
                dados.crmv(),      // Usa o CRMV validado
                dados.uf(),        // Usa a UF validada
                usuarioSalvo.getId()        // Envia o ID da conta de acesso recém-criada
        );

        try {
            clinicaClient.criarPerfilVeterinario(requestPerfil);
        } catch (Exception e) {
            // IMPORTANTE: Aqui temos um desafio de sistemas distribuídos.
            // O usuário foi salvo, mas a criação do perfil falhou.
            // Em um sistema real, usaríamos um padrão chamado "Saga" para desfazer a criação do usuário.
            // Por enquanto, lançamos uma exceção clara para indicar o estado inconsistente.
            throw new RuntimeException("ERRO CRÍTICO: A conta de acesso foi criada, mas falhou ao criar o perfil no ms-clinica. Causa: " + e.getMessage());
        }

        System.out.println("Perfil profissional solicitado com sucesso.");

    }

    @Transactional
    public Usuario cadastrarTutor(TutorCadastroRequest dados, boolean comErro) throws Exception {

        if (!comErro && userRepository.findByLogin(dados.login()) != null) {
            throw new IllegalArgumentException("Email já cadastrado.");
        }


        if (comErro) {
            log.warn("FALLBACK TUTOR ATIVADO: O cadastro do usuário {} será salvo, mas o perfil no ms-pet NÃO será criado.", dados.login());

            Usuario usuarioSalvo = userRepository.findByLogin(dados.login());
            if (usuarioSalvo == null) {
                String encryptedPassword = passwordEncoder.encode(dados.password());
                usuarioSalvo = new Usuario(dados.login(), encryptedPassword, dados.role());

            }

            usuarioSalvo.setProfilePending(true);
            userRepository.save(usuarioSalvo);
            sendVerificationEmail(usuarioSalvo);
            return usuarioSalvo;

            // 3. Lógica de Caminho Feliz
        } else {
            String encryptedPassword = passwordEncoder.encode(dados.password());
            Usuario novoUsuario = new Usuario(dados.login(), encryptedPassword, dados.role());
            Usuario usuarioSalvo = userRepository.save(novoUsuario);

            // Tenta chamar o ms-pet (a chamada de rede que pode falhar)
            var requestPerfil = new TutorClint.TutorRequest(
                    dados.nome(),
                    usuarioSalvo.getId()
            );

            try {
                tutorClint.criarPerfilTutor(requestPerfil);
            } catch (Exception e) {
                log.error("Falha ao chamar ms-pet. O Circuit Breaker será ativado.", e);
                throw new RuntimeException("ERRO CRÍTICO: Falha ao criar o perfil no ms-pet. Causa: " + e.getMessage());
            }

            // Envia e-mail
            try {
                sendVerificationEmail(usuarioSalvo);
                log.info("E-mail de verificação enviado para {}", usuarioSalvo.getLogin());
            } catch (MessagingException e) {
                log.error("Falha ao enviar e-mail de verificação para {}: {}", usuarioSalvo.getLogin(), e.getMessage());
            }

            System.out.println("Fluxo de cadastro de Tutor concluído com sucesso.");
            return usuarioSalvo;
        }


    }



    private void sendVerificationEmail(Usuario user) throws MessagingException {
        // 1. Criar e salvar o token
        SecureToken secureToken = tokenService.createSecureToken();
        secureToken.setUsuario(user);
        tokenService.saveSecureToken(secureToken);

        // 2. Criar o contexto do e-mail (usando a versão modificada)
        AccountVerificationEmailContext emailContext = new AccountVerificationEmailContext();
        emailContext.init(user); // Define o template, assunto, destinatário, etc.
        emailContext.setToken(secureToken.getToken());
        emailContext.buildVerificationUrl(baseUrl, secureToken.getToken());

        // 3. Enviar o e-mail
        emailService.sendMail(emailContext);
    }

    public boolean verifyUser(String token) throws BadCredentialsException {
        SecureToken secureToken = tokenService.findByToken(token);

        if (Objects.isNull(secureToken) || !token.equals(secureToken.getToken()) || secureToken.isRevoked()) {
            throw new BadCredentialsException("Token não encontrado ou inválido");
        }

        if (secureToken.getExperidAt().isBefore(LocalDateTime.now())) {
            throw new BadCredentialsException("Token expirou");
        }

        Usuario user = userRepository.findById(secureToken.getUsuario().getId()).orElse(null);
        if (Objects.isNull(user)) {
            throw new BadCredentialsException("Usuário associado ao token não encontrado");
        }

        if (BooleanUtils.isTrue(user.isAccountVerified())) {
            return true;
        }

        user.setAccountVerified(true);
        userRepository.save(user);
        tokenService.removeToken(secureToken);

        return true;
    }

}



