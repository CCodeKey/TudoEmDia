package ted.com.tudoemdia.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.concurrent.Executor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import ted.com.tudoemdia.model.DispositivoConhecido;
import ted.com.tudoemdia.repository.DispositivoConhecidoRepository;
import ted.com.tudoemdia.repository.UsuarioRepository;
import ted.com.tudoemdia.security.UsuarioAutenticado;

// Avisa o usuário por e-mail quando a conta é acessada em um dispositivo novo (RN95, RN96)
@Service
public class DispositivoService {

	private static final Logger log = LoggerFactory.getLogger(DispositivoService.class);

	public static final String COOKIE = "TED_DISPOSITIVO";
	// Um dispositivo sem login por mais de um ano volta a ser tratado como novo (RN96)
	public static final Duration VALIDADE = Duration.ofDays(365);

	static final String ASSUNTO = "Novo acesso à sua conta no TudoEmDia";
	private static final int TAMANHO_MAXIMO_TOKEN = 64;
	private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

	private final SecureRandom aleatorio = new SecureRandom();
	private final DispositivoConhecidoRepository dispositivoRepository;
	private final UsuarioRepository usuarioRepository;
	private final EmailService emailService;
	private final Executor executor;
	private final Clock clock;

	public DispositivoService(DispositivoConhecidoRepository dispositivoRepository,
			UsuarioRepository usuarioRepository, EmailService emailService,
			@Qualifier("applicationTaskExecutor") Executor executor, Clock clock) {
		this.dispositivoRepository = dispositivoRepository;
		this.usuarioRepository = usuarioRepository;
		this.emailService = emailService;
		this.executor = executor;
		this.clock = clock;
	}

	// Registra o login e devolve o token do navegador, a gravar no cookie.
	// O token identifica o navegador, não a pessoa: cada conta que entra nele tem o seu próprio registro,
	// então qualquer número de pessoas pode revezar o mesmo navegador sem avisos repetidos.
	// O primeiro dispositivo da conta é registrado sem aviso: ainda não há com o que comparar
	@Transactional
	public String registrarAcesso(UsuarioAutenticado usuario, String tokenCookie, String userAgent, String ip) {
		LocalDateTime agora = LocalDateTime.now(clock);
		String token = null;
		if (StringUtils.hasText(tokenCookie) && tokenCookie.length() <= TAMANHO_MAXIMO_TOKEN) {
			String hashCookie = hash(tokenCookie);
			Optional<DispositivoConhecido> conhecido = dispositivoRepository
					.findByUsuarioIdAndHashToken(usuario.id(), hashCookie);
			if (conhecido.isPresent()) {
				conhecido.get().setUltimoAcesso(agora);
				return tokenCookie;
			}
			// Só reaproveita um token emitido pelo sistema; um valor inventado é trocado por um novo
			if (dispositivoRepository.existsByHashToken(hashCookie)) {
				token = tokenCookie;
			}
		}
		if (token == null) {
			token = novoToken();
		}

		boolean primeiroDispositivo = !dispositivoRepository.existsByUsuarioId(usuario.id());
		DispositivoConhecido dispositivo = new DispositivoConhecido();
		dispositivo.setUsuario(usuarioRepository.getReferenceById(usuario.id()));
		dispositivo.setHashToken(hash(token));
		dispositivo.setDescricao(descrever(userAgent));
		dispositivo.setUltimoAcesso(agora);
		dispositivoRepository.save(dispositivo);

		if (!primeiroDispositivo) {
			avisarAposCommit(usuario.email(), texto(usuario.nome(), dispositivo.getDescricao(), ip, agora));
		}
		return token;
	}

	// Em segundo plano: as novas tentativas do EmailService não podem atrasar o login
	private void avisarAposCommit(String email, String texto) {
		Runnable envio = () -> executor.execute(() -> {
			try {
				emailService.enviar(email, ASSUNTO, texto);
			} catch (MailException e) {
				// Já registrado em log pelo EmailService
			} catch (RuntimeException e) {
				log.error("Falha ao avisar sobre acesso em novo dispositivo", e);
			}
		});
		if (!TransactionSynchronizationManager.isSynchronizationActive()) {
			envio.run();
			return;
		}
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCommit() {
				envio.run();
			}
		});
	}

	static String texto(String nome, String dispositivo, String ip, LocalDateTime quando) {
		return """
				Olá, %s.

				Detectamos um novo login na sua conta do TudoEmDia.

				Quando: %s (horário de Brasília)
				Navegador: %s
				Endereço IP: %s

				Se foi você, não precisa fazer nada.

				Se você não reconhece este acesso, alguém pode ter descoberto a sua senha. \
				Entre em contato com o suporte do TudoEmDia o quanto antes.
				""".formatted(nome, quando.format(DATA_HORA), dispositivo,
				StringUtils.hasText(ip) ? ip : "não identificado");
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

	private String novoToken() {
		byte[] bytes = new byte[32];
		aleatorio.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	static String hash(String token) {
		try {
			byte[] resumo = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(resumo);
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("SHA-256 indisponível", e);
		}
	}
}
