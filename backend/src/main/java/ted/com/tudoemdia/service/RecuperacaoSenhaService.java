package ted.com.tudoemdia.service;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ted.com.tudoemdia.config.EnderecoFrontend;
import ted.com.tudoemdia.dto.auth.RedefinicaoSenhaRequest;
import ted.com.tudoemdia.exception.RegraNegocioException;
import ted.com.tudoemdia.model.RecuperacaoSenha;
import ted.com.tudoemdia.model.Usuario;
import ted.com.tudoemdia.repository.DispositivoConhecidoRepository;
import ted.com.tudoemdia.repository.RecuperacaoSenhaRepository;
import ted.com.tudoemdia.repository.UsuarioRepository;

// Recuperação de senha por link enviado ao e-mail da conta (RN97 a RN99)
@Service
public class RecuperacaoSenhaService {

	// RN98
	static final Duration VALIDADE = Duration.ofMinutes(9);
	// RN97: evita encher a caixa de alguém com pedidos repetidos
	static final Duration INTERVALO_ENTRE_ENVIOS = Duration.ofMinutes(1);

	static final String ASSUNTO = "Redefinição de senha do TudoEmDia";
	static final String ASSUNTO_SENHA_ALTERADA = "Sua senha do TudoEmDia foi alterada";
	static final String LINK_INVALIDO = "Este link de redefinição é inválido ou expirou. Peça um novo.";

	private final RecuperacaoSenhaRepository recuperacaoRepository;
	private final UsuarioRepository usuarioRepository;
	private final DispositivoConhecidoRepository dispositivoRepository;
	private final PasswordEncoder passwordEncoder;
	private final EmailService emailService;
	private final EnderecoFrontend enderecoFrontend;
	private final Clock clock;

	public RecuperacaoSenhaService(RecuperacaoSenhaRepository recuperacaoRepository,
			UsuarioRepository usuarioRepository, DispositivoConhecidoRepository dispositivoRepository,
			PasswordEncoder passwordEncoder, EmailService emailService, EnderecoFrontend enderecoFrontend,
			Clock clock) {
		this.recuperacaoRepository = recuperacaoRepository;
		this.usuarioRepository = usuarioRepository;
		this.dispositivoRepository = dispositivoRepository;
		this.passwordEncoder = passwordEncoder;
		this.emailService = emailService;
		this.enderecoFrontend = enderecoFrontend;
		this.clock = clock;
	}

	// Sem retorno nem erro: a resposta é a mesma exista ou não uma conta com o e-mail (RN97, como a RN08)
	@Transactional
	public void solicitar(String email) {
		LocalDateTime agora = LocalDateTime.now(clock);
		Optional<Usuario> encontrado = usuarioRepository.findByEmailIgnoreCase(UsuarioService.normalizarEmail(email));
		if (encontrado.isEmpty()) {
			return;
		}
		Usuario usuario = encontrado.get();
		if (recuperacaoRepository.existsByUsuarioIdAndDataCriacaoAfter(usuario.getId(),
				agora.minus(INTERVALO_ENTRE_ENVIOS))) {
			return;
		}

		// Só o link mais recente vale: os anteriores são invalidados (RN98)
		recuperacaoRepository.excluirDoUsuario(usuario.getId());
		String token = TokenSeguro.gerar();
		RecuperacaoSenha recuperacao = new RecuperacaoSenha();
		recuperacao.setUsuario(usuario);
		recuperacao.setTokenHash(TokenSeguro.hash(token));
		recuperacao.setDataCriacao(agora);
		recuperacao.setDataExpiracao(agora.plus(VALIDADE));
		recuperacaoRepository.save(recuperacao);

		// Sigiloso: o link dá acesso à conta e não pode ir para o log
		emailService.enviarEmSegundoPlano(usuario.getEmail(), ASSUNTO, textoLink(usuario.getNome(), token), true);
	}

	// Para a tela avisar logo que o link não serve, antes de a pessoa digitar a nova senha
	@Transactional(readOnly = true)
	public void validar(String token) {
		buscarValido(token, LocalDateTime.now(clock));
	}

	@Transactional
	public void redefinir(RedefinicaoSenhaRequest dados) {
		LocalDateTime agora = LocalDateTime.now(clock);
		RecuperacaoSenha recuperacao = buscarValido(dados.token(), agora);
		String usuarioId = recuperacao.getUsuario().getId();
		if (recuperacaoRepository.consumir(recuperacao.getId(), agora) == 0) {
			throw new RegraNegocioException(LINK_INVALIDO);
		}

		Usuario usuario = usuarioRepository.findById(usuarioId)
				.orElseThrow(() -> new RegraNegocioException(LINK_INVALIDO));
		usuario.setSenha(passwordEncoder.encode(dados.senha()));
		// Quem provou ter acesso ao e-mail sai do bloqueio por tentativas erradas (RN06)
		usuario.setTentativasLoginFalhas(0);
		usuario.setBloqueadoAte(null);
		// Encerra todas as sessões abertas: quem entrou com a senha antiga perde o acesso na hora (RN99, RN100).
		// Sem dispositivos, o próximo login é o primeiro da conta e não gera aviso (RN95)
		dispositivoRepository.excluirDoUsuario(usuarioId);

		emailService.enviarEmSegundoPlano(usuario.getEmail(), ASSUNTO_SENHA_ALTERADA,
				textoSenhaAlterada(usuario.getNome()), false);
	}

	// A expiração vale mesmo antes de a rotina diária apagar o registro
	private RecuperacaoSenha buscarValido(String token, LocalDateTime agora) {
		return recuperacaoRepository.findByTokenHash(TokenSeguro.hash(token))
				.filter(recuperacao -> recuperacao.getDataExpiracao().isAfter(agora))
				.orElseThrow(() -> new RegraNegocioException(LINK_INVALIDO));
	}

	private String textoLink(String nome, String token) {
		// O token vai no fragmento (#): o navegador não o envia ao servidor nem no Referer,
		// então ele não aparece em logs de acesso
		return """
				Olá, %s.

				Recebemos um pedido para redefinir a senha da sua conta no TudoEmDia.

				Para criar uma nova senha, acesse o link abaixo. Ele vale por %d minutos e só pode ser usado uma vez:
				%s

				Se você não pediu a redefinição, ignore este e-mail: sua senha continua a mesma.
				""".formatted(primeiroNome(nome), VALIDADE.toMinutes(),
				enderecoFrontend.link("/redefinir-senha#token=" + token));
	}

	private String textoSenhaAlterada(String nome) {
		return """
				Olá, %s.

				A senha da sua conta no TudoEmDia acabou de ser alterada, e todas as sessões abertas \
				foram encerradas. Entre de novo com a nova senha nos seus dispositivos.

				Se foi você, não precisa fazer nada.

				Se você não alterou a senha, peça uma nova redefinição agora mesmo e troque também a senha do seu e-mail:
				%s
				""".formatted(primeiroNome(nome), enderecoFrontend.link("/recuperar-senha"));
	}

	private static String primeiroNome(String nome) {
		return nome.trim().split("\\s+")[0];
	}
}
