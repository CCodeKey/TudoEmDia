package ted.com.tudoemdia.config;

import java.net.URI;
import java.net.URISyntaxException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

// Endereço público do front-end, usado nos links enviados por e-mail.
// Vem só da configuração (FRONTEND_URL no .env), nunca de dados da requisição como Host ou Referer,
// que poderiam ser forjados para desviar um link com token para outro domínio
@Component
public class EnderecoFrontend {

	private final String base;

	public EnderecoFrontend(@Value("${app.frontend-url}") String frontendUrl,
			@Value("${app.seguranca.exigir-https}") boolean exigirHttps) {
		this.base = validar(frontendUrl, exigirHttps);
	}

	// Ex.: link("/recuperar-senha") -> https://app.tudoemdia.com.br/recuperar-senha
	public String link(String caminho) {
		return base + caminho;
	}

	// Falha na inicialização: um endereço errado não pode virar link em e-mail
	static String validar(String frontendUrl, boolean exigirHttps) {
		URI uri;
		try {
			uri = new URI(frontendUrl.trim());
		} catch (URISyntaxException e) {
			throw new IllegalStateException("FRONTEND_URL inválida.", e);
		}
		String esquema = uri.getScheme();
		boolean esquemaValido = "https".equals(esquema) || (!exigirHttps && "http".equals(esquema));
		if (!esquemaValido || uri.getHost() == null || uri.getUserInfo() != null || uri.getQuery() != null
				|| uri.getFragment() != null) {
			throw new IllegalStateException("FRONTEND_URL deve ser um endereço absoluto "
					+ (exigirHttps ? "https" : "http(s)") + ", sem usuário, parâmetros ou fragmento.");
		}
		String texto = uri.toString();
		return texto.endsWith("/") ? texto.substring(0, texto.length() - 1) : texto;
	}
}
