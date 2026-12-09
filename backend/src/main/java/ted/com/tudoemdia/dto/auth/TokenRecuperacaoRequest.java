package ted.com.tudoemdia.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// O token vai no corpo, nunca na URL da API, para não aparecer em logs de acesso
public record TokenRecuperacaoRequest(
		@NotBlank(message = "Link inválido.") @Size(max = 100, message = "Link inválido.") String token) {
}
