package ted.com.tudoemdia.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ted.com.tudoemdia.model.DispositivoConhecido;

public interface DispositivoConhecidoRepository extends JpaRepository<DispositivoConhecido, String> {

	Optional<DispositivoConhecido> findByUsuarioIdAndHashToken(String usuarioId, String hashToken);

	boolean existsByUsuarioId(String usuarioId);

	// O navegador já foi identificado em um login, desta ou de outra conta
	boolean existsByHashToken(String hashToken);

	List<DispositivoConhecido> findByUsuarioIdOrderByUltimoAcessoDesc(String usuarioId);

	@Modifying
	@Query("delete from DispositivoConhecido d where d.usuario.id = :usuarioId")
	int excluirDoUsuario(@Param("usuarioId") String usuarioId);

	// Desconexão pelo titular: só apaga se o dispositivo for da conta (RN100)
	@Modifying
	@Query("delete from DispositivoConhecido d where d.id = :id and d.usuario.id = :usuarioId")
	int excluirDaConta(@Param("id") String id, @Param("usuarioId") String usuarioId);

	// Dispositivo sem uso há muito tempo deixa de ser conhecido (RN96)
	@Modifying
	@Query("delete from DispositivoConhecido d where d.ultimoAcesso < :limite")
	int excluirSemUsoDesde(@Param("limite") LocalDateTime limite);
}
