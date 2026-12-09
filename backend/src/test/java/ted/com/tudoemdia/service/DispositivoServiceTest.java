package ted.com.tudoemdia.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import ted.com.tudoemdia.config.EnderecoFrontend;
import ted.com.tudoemdia.model.DispositivoConhecido;
import ted.com.tudoemdia.model.Usuario;
import ted.com.tudoemdia.repository.DispositivoConhecidoRepository;
import ted.com.tudoemdia.repository.UsuarioRepository;
import ted.com.tudoemdia.security.UsuarioAutenticado;

class DispositivoServiceTest {

	private static final String CHROME_WINDOWS = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
			+ "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";

	private final Clock clock = Clock.fixed(Instant.parse("2026-11-12T15:00:00Z"), ZoneId.of("America/Sao_Paulo"));
	private final DispositivoConhecidoRepository dispositivoRepository = mock(DispositivoConhecidoRepository.class);
	private final UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
	private final EmailService emailService = mock(EmailService.class);
	private final DispositivoService dispositivoService = new DispositivoService(dispositivoRepository,
			usuarioRepository, emailService, new EnderecoFrontend("https://app.tudoemdia.com.br/", true), clock);
	private final UsuarioAutenticado ana = new UsuarioAutenticado("u1", "Ana", "ana@empresa.com");

	@Test
	void primeiroDispositivoDaContaERegistradoSemAviso() {
		when(usuarioRepository.getReferenceById("u1")).thenReturn(new Usuario());

		String token = dispositivoService.registrarAcesso(ana, null, CHROME_WINDOWS, "200.1.2.3").token();

		assertThat(token).hasSize(43);
		ArgumentCaptor<DispositivoConhecido> salvo = ArgumentCaptor.forClass(DispositivoConhecido.class);
		verify(dispositivoRepository).save(salvo.capture());
		assertThat(salvo.getValue().getHashToken()).isEqualTo(TokenSeguro.hash(token)).isNotEqualTo(token);
		assertThat(salvo.getValue().getDescricao()).isEqualTo("Chrome no Windows");
		verify(emailService, never()).enviarEmSegundoPlano(anyString(), anyString(), anyString(), anyBoolean());
	}

	@Test
	void dispositivoNovoGeraAvisoPorEmail() {
		when(dispositivoRepository.existsByUsuarioId("u1")).thenReturn(true);
		when(usuarioRepository.getReferenceById("u1")).thenReturn(new Usuario());

		String token = dispositivoService.registrarAcesso(ana, "token-inventado", CHROME_WINDOWS, "200.1.2.3").token();

		// Valor que o sistema nunca emitiu não é reaproveitado
		assertThat(token).isNotEqualTo("token-inventado").hasSize(43);
		ArgumentCaptor<String> texto = ArgumentCaptor.forClass(String.class);
		verify(emailService).enviarEmSegundoPlano(eq("ana@empresa.com"), eq(DispositivoService.ASSUNTO), texto.capture(),
				eq(false));
		assertThat(texto.getValue()).contains("Olá, Ana.", "12/11/2026 às 12:00", "Chrome no Windows", "200.1.2.3",
				"https://app.tudoemdia.com.br/recuperar-senha");
	}

	@Test
	void navegadorCompartilhadoMantemOTokenERegistraAContaUmaVez() {
		// O navegador já é conhecido por outra pessoa, mas é a primeira vez da Ana nele
		when(dispositivoRepository.existsByUsuarioId("u1")).thenReturn(true);
		when(dispositivoRepository.existsByHashToken(TokenSeguro.hash("token-do-navegador"))).thenReturn(true);
		when(usuarioRepository.getReferenceById("u1")).thenReturn(new Usuario());

		String token = dispositivoService.registrarAcesso(ana, "token-do-navegador", CHROME_WINDOWS, "200.1.2.3").token();

		assertThat(token).isEqualTo("token-do-navegador");
		ArgumentCaptor<DispositivoConhecido> salvo = ArgumentCaptor.forClass(DispositivoConhecido.class);
		verify(dispositivoRepository).save(salvo.capture());
		assertThat(salvo.getValue().getHashToken()).isEqualTo(TokenSeguro.hash("token-do-navegador"));
		verify(emailService).enviarEmSegundoPlano(eq("ana@empresa.com"), eq(DispositivoService.ASSUNTO), anyString(),
				eq(false));
	}

	@Test
	void dispositivoConhecidoSoAtualizaOUltimoAcesso() {
		DispositivoConhecido conhecido = new DispositivoConhecido();
		when(dispositivoRepository.findByUsuarioIdAndHashToken("u1", TokenSeguro.hash("token-valido")))
				.thenReturn(Optional.of(conhecido));

		String token = dispositivoService.registrarAcesso(ana, "token-valido", CHROME_WINDOWS, "200.1.2.3").token();

		assertThat(token).isEqualTo("token-valido");
		assertThat(conhecido.getUltimoAcesso()).isEqualTo(LocalDateTime.now(clock));
		verify(dispositivoRepository, never()).save(any());
		verify(emailService, never()).enviarEmSegundoPlano(anyString(), anyString(), anyString(), anyBoolean());
	}

	@Test
	void descreveNavegadorESistema() {
		assertThat(DispositivoService.descrever(CHROME_WINDOWS)).isEqualTo("Chrome no Windows");
		assertThat(DispositivoService.descrever("Mozilla/5.0 (iPhone; CPU iPhone OS 18_0 like Mac OS X) "
				+ "AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Mobile/15E148 Safari/604.1"))
				.isEqualTo("Safari no iOS");
		assertThat(DispositivoService.descrever("Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 "
				+ "(KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36")).isEqualTo("Chrome no Android");
		assertThat(DispositivoService.descrever(CHROME_WINDOWS + " Edg/131.0.0.0")).isEqualTo("Edge no Windows");
		assertThat(DispositivoService.descrever("Mozilla/5.0 (Macintosh; Intel Mac OS X 14.5; rv:133.0) "
				+ "Gecko/20100101 Firefox/133.0")).isEqualTo("Firefox no macOS");
		assertThat(DispositivoService.descrever(null)).isEqualTo("Dispositivo não identificado");
	}
}
