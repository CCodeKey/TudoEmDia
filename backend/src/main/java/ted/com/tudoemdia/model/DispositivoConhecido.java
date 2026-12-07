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
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

// Navegador em que o usuário já entrou, reconhecido pelo cookie de dispositivo (RN95).
// Várias contas podem usar o mesmo navegador: um registro por navegador e conta
@Entity
@Table(name = "dispositivo_conhecido", uniqueConstraints = @UniqueConstraint(columnNames = { "id_usuario", "hash_token" }))
@Getter
@Setter
@NoArgsConstructor
public class DispositivoConhecido {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	@Column(name = "id_dispositivo", length = 36)
	private String id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_usuario", nullable = false)
	private Usuario usuario;

	// SHA-256 do token do navegador guardado no cookie; o token em si nunca vai para o banco
	@Column(name = "hash_token", nullable = false, length = 64)
	private String hashToken;

	// Ex.: "Chrome no Windows"
	@Column(name = "descricao", nullable = false, length = 100)
	private String descricao;

	@Column(name = "ultimo_acesso", nullable = false)
	private LocalDateTime ultimoAcesso;

	@CreationTimestamp
	@Column(name = "data_criacao", nullable = false, updatable = false)
	private LocalDateTime dataCriacao;
}
