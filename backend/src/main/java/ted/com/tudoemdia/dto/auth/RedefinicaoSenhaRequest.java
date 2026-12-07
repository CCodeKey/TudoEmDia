package ted.com.tudoemdia.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// RN99: a nova senha segue as mesmas regras do cadastro (RN03)
public record RedefinicaoSenhaRequest(
		@NotBlank(message = "Link inválido.") @Size(max = 100, message = "Link inválido.") String token,
		@NotBlank(message = "Informe a senha.")
		@Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres.")
		@Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "A senha deve ter pelo menos uma letra e um número.")
		String senha) {
}
