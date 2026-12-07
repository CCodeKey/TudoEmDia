package ted.com.tudoemdia.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Link de redefinição de senha: uso único e prazo curto (RN98)
@Entity
@Table(name = "recuperacao_senha")
@Getter
@Setter
@NoArgsConstructor
public class RecuperacaoSenha {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	@Column(name = "id_recuperacao", length = 36)
	private String id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_usuario", nullable = false)
	private Usuario usuario;

	// SHA-256 do token do link; o token em si nunca vai para o banco
	@Column(name = "token_hash", nullable = false, unique = true, length = 64)
	private String tokenHash;

	@Column(name = "data_criacao", nullable = false)
	private LocalDateTime dataCriacao;

	@Column(name = "data_expiracao", nullable = false)
	private LocalDateTime dataExpiracao;
}
