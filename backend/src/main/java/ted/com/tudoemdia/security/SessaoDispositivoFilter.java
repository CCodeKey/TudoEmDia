package ted.com.tudoemdia.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import ted.com.tudoemdia.repository.DispositivoConhecidoRepository;
import ted.com.tudoemdia.service.DispositivoService;

// Encerra a sessão cujo dispositivo foi desconectado em "Minha conta" (RN100).
// A conferência é feita no banco a cada requisição, para a desconexão valer na hora,
// mesmo com as sessões guardadas na memória do servidor.
// Não é um @Component: só deve rodar dentro da cadeia do Spring Security
public class SessaoDispositivoFilter extends OncePerRequestFilter {

	private final DispositivoConhecidoRepository dispositivoRepository;

	public SessaoDispositivoFilter(DispositivoConhecidoRepository dispositivoRepository) {
		this.dispositivoRepository = dispositivoRepository;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		HttpSession sessao = request.getSession(false);
		if (sessao != null
				&& sessao.getAttribute(DispositivoService.ATRIBUTO_SESSAO) instanceof String idDispositivo
				&& !dispositivoRepository.existsById(idDispositivo)) {
			sessao.invalidate();
			// A requisição segue como anônima: as rotas protegidas respondem 401
			SecurityContextHolder.clearContext();
		}
		chain.doFilter(request, response);
	}
}
