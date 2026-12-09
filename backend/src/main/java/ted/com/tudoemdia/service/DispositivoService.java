package ted.com.tudoemdia.service;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import ted.com.tudoemdia.config.EnderecoFrontend;
import ted.com.tudoemdia.model.DispositivoConhecido;
import ted.com.tudoemdia.repository.DispositivoConhecidoRepository;
import ted.com.tudoemdia.repository.UsuarioRepository;
import ted.com.tudoemdia.security.UsuarioAutenticado;

// Avisa o usuário por e-mail quando a conta é acessada em um dispositivo novo (RN95, RN96)
@Service
public class DispositivoService {

	public static final String COOKIE = "TED_DISPOSITIVO";
	// Id do dispositivo do login, guardado na sessão: desconectar o dispositivo encerra a sessão (RN100)
	public static final String ATRIBUTO_SESSAO = "TED_DISPOSITIVO_ID";
	// Um dispositivo sem login por mais de um mês (30 dias) volta a ser tratado como novo (RN96)
	public static final Duration VALIDADE = Duration.ofDays(30);

	static final String ASSUNTO = "Novo acesso à sua conta no TudoEmDia";
	private static final int TAMANHO_MAXIMO_TOKEN = 64;
	private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

	private final DispositivoConhecidoRepository dispositivoRepository;
	private final UsuarioRepository usuarioRepository;
	private final EmailService emailService;
	private final EnderecoFrontend enderecoFrontend;
	private final Clock clock;

	public DispositivoService(DispositivoConhecidoRepository dispositivoRepository,
			UsuarioRepository usuarioRepository, EmailService emailService, EnderecoFrontend enderecoFrontend,
			Clock clock) {
		this.dispositivoRepository = dispositivoRepository;
		this.usuarioRepository = usuarioRepository;
		this.emailService = emailService;
		this.enderecoFrontend = enderecoFrontend;
		this.clock = clock;
	}

	// Token a gravar no cookie do navegador e id do registro, a guardar na sessão
	public record AcessoRegistrado(String token, String idDispositivo) {
	}

	// Registra o login e devolve o token do navegador, a gravar no cookie.
	// O token identifica o navegador, não a pessoa: cada conta que entra nele tem o seu próprio registro,
	// então qualquer número de pessoas pode revezar o mesmo navegador sem avisos repetidos.
	// O primeiro dispositivo da conta é registrado sem aviso: ainda não há com o que comparar
	@Transactional
	public AcessoRegistrado registrarAcesso(UsuarioAutenticado usuario, String tokenCookie, String userAgent, String ip) {
		LocalDateTime agora = LocalDateTime.now(clock);
		String token = null;
		if (StringUtils.hasText(tokenCookie) && tokenCookie.length() <= TAMANHO_MAXIMO_TOKEN) {
			String hashCookie = TokenSeguro.hash(tokenCookie);
			Optional<DispositivoConhecido> conhecido = dispositivoRepository
					.findByUsuarioIdAndHashToken(usuario.id(), hashCookie);
			if (conhecido.isPresent()) {
				conhecido.get().setUltimoAcesso(agora);
				return new AcessoRegistrado(tokenCookie, conhecido.get().getId());
			}
			// Só reaproveita um token emitido pelo sistema; um valor inventado é trocado por um novo
			if (dispositivoRepository.existsByHashToken(hashCookie)) {
				token = tokenCookie;
			}
		}
		if (token == null) {
			token = TokenSeguro.gerar();
		}

		boolean primeiroDispositivo = !dispositivoRepository.existsByUsuarioId(usuario.id());
		DispositivoConhecido dispositivo = new DispositivoConhecido();
		dispositivo.setUsuario(usuarioRepository.getReferenceById(usuario.id()));
		dispositivo.setHashToken(TokenSeguro.hash(token));
		dispositivo.setDescricao(descrever(userAgent));
		dispositivo.setUltimoAcesso(agora);
		dispositivoRepository.save(dispositivo);

		if (!primeiroDispositivo) {
			// Em segundo plano: as novas tentativas do EmailService não podem atrasar o login
			emailService.enviarEmSegundoPlano(usuario.email(), ASSUNTO, texto(usuario.nome(),
					dispositivo.getDescricao(), ip, agora, enderecoFrontend.link("/recuperar-senha")), false);
		}
		// O id é gerado no persist, no próprio objeto salvo
		return new AcessoRegistrado(token, dispositivo.getId());
	}

	static String texto(String nome, String dispositivo, String ip, LocalDateTime quando, String linkRecuperacao) {
		return """
				Olá, %s.

				Detectamos um novo login na sua conta do TudoEmDia.

				Quando: %s (horário de Brasília)
				Navegador: %s
				Endereço IP: %s

				Se foi você, não precisa fazer nada.

				Se você não reconhece este acesso, alguém pode ter descoberto a sua senha. \
				Troque a senha agora mesmo pelo link abaixo:
				%s
				""".formatted(nome, quando.format(DATA_HORA), dispositivo,
				StringUtils.hasText(ip) ? ip : "não identificado", linkRecuperacao);
	}

	// Descrição genérica, a partir do User-Agent, para a pessoa reconhecer o aparelho
	static String descrever(String userAgent) {
		if (!StringUtils.hasText(userAgent)) {
			return "Dispositivo não identificado";
		}
		String navegador;
		if (userAgent.contains("Edg")) {
			navegador = "Edge";
		} else if (userAgent.contains("OPR/") || userAgent.contains("Opera")) {
			navegador = "Opera";
		} else if (userAgent.contains("SamsungBrowser")) {
			navegador = "Samsung Internet";
		} else if (userAgent.contains("Firefox/") || userAgent.contains("FxiOS")) {
			navegador = "Firefox";
		} else if (userAgent.contains("Chrome/") || userAgent.contains("CriOS")) {
			navegador = "Chrome";
		} else if (userAgent.contains("Safari/")) {
			navegador = "Safari";
		} else {
			navegador = "Navegador não identificado";
		}

		// A ordem importa: o Android também se declara Linux, e o iPhone, Mac OS X
		String sistema;
		if (userAgent.contains("Android")) {
			sistema = "Android";
		} else if (userAgent.contains("iPhone") || userAgent.contains("iPad")) {
			sistema = "iOS";
		} else if (userAgent.contains("Windows")) {
			sistema = "Windows";
		} else if (userAgent.contains("Macintosh") || userAgent.contains("Mac OS X")) {
			sistema = "macOS";
		} else if (userAgent.contains("CrOS")) {
			sistema = "ChromeOS";
		} else if (userAgent.contains("Linux")) {
			sistema = "Linux";
		} else {
			return navegador;
		}
		return navegador + " no " + sistema;
	}
}
