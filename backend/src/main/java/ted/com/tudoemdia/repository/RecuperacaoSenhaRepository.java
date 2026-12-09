package ted.com.tudoemdia.repository;

import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ted.com.tudoemdia.model.RecuperacaoSenha;

public interface RecuperacaoSenhaRepository extends JpaRepository<RecuperacaoSenha, String> {

	Optional<RecuperacaoSenha> findByTokenHash(String tokenHash);

	// Limita a frequência de envios para o mesmo e-mail (RN97)
	boolean existsByUsuarioIdAndDataCriacaoAfter(String usuarioId, LocalDateTime limite);

	@Modifying
	@Query("delete from RecuperacaoSenha r where r.usuario.id = :usuarioId")
	int excluirDoUsuario(@Param("usuarioId") String usuarioId);

	// Uso único (RN98): só uma requisição consegue apagar o registro, mesmo com dois envios simultâneos
	@Modifying
	@Query("delete from RecuperacaoSenha r where r.id = :id and r.dataExpiracao > :agora")
	int consumir(@Param("id") String id, @Param("agora") LocalDateTime agora);

	@Modifying
	@Query("delete from RecuperacaoSenha r where r.dataExpiracao <= :agora")
	int excluirExpiradas(@Param("agora") LocalDateTime agora);
}
