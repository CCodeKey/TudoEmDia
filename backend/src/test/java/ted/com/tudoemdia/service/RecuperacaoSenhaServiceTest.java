package ted.com.tudoemdia.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.security.crypto.password.PasswordEncoder;
import ted.com.tudoemdia.config.EnderecoFrontend;
import ted.com.tudoemdia.dto.auth.RedefinicaoSenhaRequest;
import ted.com.tudoemdia.exception.RegraNegocioException;
import ted.com.tudoemdia.model.RecuperacaoSenha;
import ted.com.tudoemdia.model.Usuario;
import ted.com.tudoemdia.repository.DispositivoConhecidoRepository;
import ted.com.tudoemdia.repository.RecuperacaoSenhaRepository;
import ted.com.tudoemdia.repository.UsuarioRepository;

class RecuperacaoSenhaServiceTest {

	private static final Pattern LINK = Pattern
			.compile("https://app\\.tudoemdia\\.com\\.br/redefinir-senha#token=([A-Za-z0-9_-]+)");

	private final Clock clock = Clock.fixed(Instant.parse("2026-11-12T15:00:00Z"), ZoneId.of("America/Sao_Paulo"));
	private final LocalDateTime agora = LocalDateTime.now(clock);
	private final RecuperacaoSenhaRepository recuperacaoRepository = mock(RecuperacaoSenhaRepository.class);
	private final UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
	private final DispositivoConhecidoRepository dispositivoRepository = mock(DispositivoConhecidoRepository.class);
	private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
	private final EmailService emailService = mock(EmailService.class);
	private final RecuperacaoSenhaService recuperacaoSenhaService = new RecuperacaoSenhaService(recuperacaoRepository,
			usuarioRepository, dispositivoRepository, passwordEncoder, emailService,
			new EnderecoFrontend("https://app.tudoemdia.com.br", true), clock);
	private final Usuario usuario = new Usuario();

	@BeforeEach
	void preparar() {
		usuario.setId("u1");
		usuario.setNome("Ana Souza");
		usuario.setEmail("ana@empresa.com");
		usuario.setSenha("hash-antigo");
		when(usuarioRepository.findByEmailIgnoreCase("ana@empresa.com")).thenReturn(Optional.of(usuario));
		when(usuarioRepository.findById("u1")).thenReturn(Optional.of(usuario));
		when(passwordEncoder.encode("NovaSenha1")).thenReturn("hash-novo");
	}

	@Test
	void enviaLinkComTokenLongoGuardandoSoOHash() {
		recuperacaoSenhaService.solicitar(" Ana@Empresa.com ");

		ArgumentCaptor<RecuperacaoSenha> salvo = ArgumentCaptor.forClass(RecuperacaoSenha.class);
		ArgumentCaptor<String> texto = ArgumentCaptor.forClass(String.class);
		InOrder ordem = inOrder(recuperacaoRepository);
		// O link anterior é invalidado antes de o novo ser criado (RN98)
		ordem.verify(recuperacaoRepository).excluirDoUsuario("u1");
		ordem.verify(recuperacaoRepository).save(salvo.capture());
		verify(emailService).enviarEmSegundoPlano(eq("ana@empresa.com"), eq(RecuperacaoSenhaService.ASSUNTO),
				texto.capture(), eq(true));

		// Link só com o domínio configurado, token no fragmento
		Matcher link = LINK.matcher(texto.getValue());
		assertThat(link.find()).isTrue();
		String token = link.group(1);
		assertThat(token).hasSize(43);
		assertThat(salvo.getValue().getTokenHash()).isEqualTo(TokenSeguro.hash(token)).doesNotContain(token);
		assertThat(salvo.getValue().getDataExpiracao()).isEqualTo(agora.plusMinutes(9));
		assertThat(texto.getValue()).contains("Olá, Ana.", "9 minutos", "uma vez");
	}

	@Test
	void emailSemContaNaoGeraLinkNemErro() {
		recuperacaoSenhaService.solicitar("ninguem@empresa.com");

		verify(recuperacaoRepository, never()).save(any());
		verify(emailService, never()).enviarEmSegundoPlano(anyString(), anyString(), anyString(), anyBoolean());
	}

	@Test
	void pedidosRepetidosEmMenosDeUmMinutoSaoIgnorados() {
		when(recuperacaoRepository.existsByUsuarioIdAndDataCriacaoAfter("u1", agora.minusMinutes(1))).thenReturn(true);

		recuperacaoSenhaService.solicitar("ana@empresa.com");

		verify(recuperacaoRepository, never()).save(any());
		verify(emailService, never()).enviarEmSegundoPlano(anyString(), anyString(), anyString(), anyBoolean());
	}

	@Test
	void redefineASenhaConsomeOTokenEDesbloqueiaOLogin() {
		RecuperacaoSenha recuperacao = recuperacao(agora.plusMinutes(10));
		when(recuperacaoRepository.consumir("r1", agora)).thenReturn(1);
		usuario.setTentativasLoginFalhas(4);
		usuario.setBloqueadoAte(agora.plusMinutes(5));

		recuperacaoSenhaService.redefinir(new RedefinicaoSenhaRequest("token-valido", "NovaSenha1"));

		verify(recuperacaoRepository).consumir(recuperacao.getId(), agora);
		assertThat(usuario.getSenha()).isEqualTo("hash-novo");
		assertThat(usuario.getTentativasLoginFalhas()).isZero();
		assertThat(usuario.getBloqueadoAte()).isNull();
		// Todas as sessões abertas são encerradas (RN99)
		verify(dispositivoRepository).excluirDoUsuario("u1");
		verify(emailService).enviarEmSegundoPlano(eq("ana@empresa.com"),
				eq(RecuperacaoSenhaService.ASSUNTO_SENHA_ALTERADA), anyString(), eq(false));
	}

	@Test
	void tokenExpiradoNaoRedefine() {
		recuperacao(agora);

		assertThatThrownBy(() -> recuperacaoSenhaService
				.redefinir(new RedefinicaoSenhaRequest("token-valido", "NovaSenha1")))
				.isInstanceOf(RegraNegocioException.class).hasMessage(RecuperacaoSenhaService.LINK_INVALIDO);
		assertThatThrownBy(() -> recuperacaoSenhaService.validar("token-valido"))
				.isInstanceOf(RegraNegocioException.class);
		verify(recuperacaoRepository, never()).consumir(any(), any());
		assertThat(usuario.getSenha()).isEqualTo("hash-antigo");
	}

	@Test
	void tokenUsadoPorOutraRequisicaoAoMesmoTempoNaoRedefine() {
		recuperacao(agora.plusMinutes(10));
		when(recuperacaoRepository.consumir("r1", agora)).thenReturn(0);

		assertThatThrownBy(() -> recuperacaoSenhaService
				.redefinir(new RedefinicaoSenhaRequest("token-valido", "NovaSenha1")))
				.isInstanceOf(RegraNegocioException.class);
		assertThat(usuario.getSenha()).isEqualTo("hash-antigo");
		verify(dispositivoRepository, never()).excluirDoUsuario(any());
	}

	@Test
	void tokenDesconhecidoNaoRedefine() {
		assertThatThrownBy(() -> recuperacaoSenhaService
				.redefinir(new RedefinicaoSenhaRequest("inventado", "NovaSenha1")))
				.isInstanceOf(RegraNegocioException.class);
		assertThat(usuario.getSenha()).isEqualTo("hash-antigo");
	}

	private RecuperacaoSenha recuperacao(LocalDateTime expiracao) {
		RecuperacaoSenha recuperacao = new RecuperacaoSenha();
		recuperacao.setId("r1");
		recuperacao.setUsuario(usuario);
		recuperacao.setDataExpiracao(expiracao);
		when(recuperacaoRepository.findByTokenHash(TokenSeguro.hash("token-valido")))
				.thenReturn(Optional.of(recuperacao));
		return recuperacao;
	}
}
