package ted.com.tudoemdia.controller;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.util.Arrays;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ted.com.tudoemdia.dto.auth.CadastroRequest;
import ted.com.tudoemdia.dto.auth.LoginRequest;
import ted.com.tudoemdia.dto.auth.RecuperacaoSenhaRequest;
import ted.com.tudoemdia.dto.auth.RedefinicaoSenhaRequest;
import ted.com.tudoemdia.dto.auth.TokenRecuperacaoRequest;
import ted.com.tudoemdia.dto.auth.UsuarioResponse;
import ted.com.tudoemdia.security.ControleAcesso;
import ted.com.tudoemdia.security.UsuarioAutenticado;
import ted.com.tudoemdia.service.AuthService;
import ted.com.tudoemdia.service.DispositivoService;
import ted.com.tudoemdia.service.RecuperacaoSenhaService;
import ted.com.tudoemdia.service.UsuarioService;

// RF01 e RF02; o logout é tratado pelo Spring Security em POST /api/auth/logout
@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private static final Logger log = LoggerFactory.getLogger(AuthController.class);

	private final UsuarioService usuarioService;
	private final AuthService authService;
	private final DispositivoService dispositivoService;
	private final RecuperacaoSenhaService recuperacaoSenhaService;
	private final ControleAcesso controleAcesso;
	private final SecurityContextRepository securityContextRepository;
	private final boolean cookieSeguro;

	public AuthController(UsuarioService usuarioService, AuthService authService,
			DispositivoService dispositivoService, RecuperacaoSenhaService recuperacaoSenhaService,
			ControleAcesso controleAcesso,
			SecurityContextRepository securityContextRepository,
			@Value("${server.servlet.session.cookie.secure:false}") boolean cookieSeguro) {
		this.usuarioService = usuarioService;
		this.authService = authService;
		this.dispositivoService = dispositivoService;
		this.recuperacaoSenhaService = recuperacaoSenhaService;
		this.controleAcesso = controleAcesso;
		this.securityContextRepository = securityContextRepository;
		this.cookieSeguro = cookieSeguro;
	}

	// Gera o cookie XSRF-TOKEN; o front o reenvia no cabeçalho X-XSRF-TOKEN.
	// Com o CSRF desligado, só responde 204, para o front funcionar nos dois modos
	@GetMapping("/csrf")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void csrf(CsrfToken token) {
		if (token != null) {
			token.getToken();
		}
	}

	@PostMapping("/cadastro")
	@ResponseStatus(HttpStatus.CREATED)
	public UsuarioResponse cadastrar(@Valid @RequestBody CadastroRequest dados) {
		return usuarioService.cadastrar(dados);
	}

	@PostMapping("/login")
	public UsuarioResponse login(@Valid @RequestBody LoginRequest dados, HttpServletRequest request,
			HttpServletResponse response) {
		UsuarioAutenticado usuario = authService.autenticar(dados);

		// Nova sessão a cada login, evitando reaproveitar um identificador anterior
		HttpSession sessaoAnterior = request.getSession(false);
		if (sessaoAnterior != null) {
			sessaoAnterior.invalidate();
		}
		SecurityContext contexto = SecurityContextHolder.createEmptyContext();
		contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(usuario, null, List.of()));
		SecurityContextHolder.setContext(contexto);
		securityContextRepository.saveContext(contexto, request, response);
		registrarDispositivo(usuario, request, response);
		return UsuarioResponse.de(usuario);
	}

	// Aviso por e-mail de acesso em dispositivo novo (RN95). Uma falha aqui não impede o login
	private void registrarDispositivo(UsuarioAutenticado usuario, HttpServletRequest request,
			HttpServletResponse response) {
		String tokenAtual = request.getCookies() == null ? null
				: Arrays.stream(request.getCookies()).filter(c -> c.getName().equals(DispositivoService.COOKIE))
						.map(Cookie::getValue).findFirst().orElse(null);
		try {
			DispositivoService.AcessoRegistrado acesso = dispositivoService.registrarAcesso(usuario, tokenAtual,
					request.getHeader(HttpHeaders.USER_AGENT), request.getRemoteAddr());
			// Liga a sessão ao dispositivo, para poder encerrá-la pela tela "Minha conta" (RN100)
			request.getSession().setAttribute(DispositivoService.ATRIBUTO_SESSAO, acesso.idDispositivo());
			// Renovado a cada login: o prazo conta a partir do último acesso (RN96)
			ResponseCookie cookie = ResponseCookie.from(DispositivoService.COOKIE, acesso.token())
					.httpOnly(true)
					.secure(cookieSeguro)
					.sameSite("Lax")
					.path("/api/auth")
					.maxAge(DispositivoService.VALIDADE)
					.build();
			response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
		} catch (RuntimeException e) {
			log.error("Falha ao registrar o dispositivo do login", e);
		}
	}

	// Recuperação de senha (RN97 a RN99). Sempre 204: a resposta não revela se o e-mail tem conta
	@PostMapping("/recuperacao-senha")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void solicitarRecuperacao(@Valid @RequestBody RecuperacaoSenhaRequest dados) {
		recuperacaoSenhaService.solicitar(dados.email());
	}

	// O token vai sempre no corpo, nunca na URL, para não ficar em logs de acesso
	@PostMapping("/recuperacao-senha/validacao")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void validarRecuperacao(@Valid @RequestBody TokenRecuperacaoRequest dados) {
		recuperacaoSenhaService.validar(dados.token());
	}

	@PostMapping("/recuperacao-senha/redefinicao")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void redefinirSenha(@Valid @RequestBody RedefinicaoSenhaRequest dados) {
		recuperacaoSenhaService.redefinir(dados);
	}

	@GetMapping("/me")
	public UsuarioResponse usuarioLogado() {
		return UsuarioResponse.de(controleAcesso.usuarioAtual());
	}
}
