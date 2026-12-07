package ted.com.tudoemdia.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class EmailServiceTest {

	@SuppressWarnings("unchecked")
	private final EmailService emailService = new EmailService(mock(ObjectProvider.class), Runnable::run, "",
			"nao-responda@tudoemdia.com.br");

	// Sem servidor de e-mail, a mensagem vai para o log, exceto quando leva um link de acesso
	@Test
	void conteudoSigilosoNaoVaiParaOLog(CapturedOutput saida) {
		emailService.enviar("ana@empresa.com", "Redefinição de senha", "link com token-secreto-123", true);
		emailService.enviarEmSegundoPlano("ana@empresa.com", "Outra redefinição", "token-secreto-456", true);

		assertThat(saida.getAll()).contains("Redefinição de senha", "Outra redefinição")
				.doesNotContain("token-secreto-123", "token-secreto-456", "ana@empresa.com");
	}

	@Test
	void conteudoComumContinuaNoLogEmDesenvolvimento(CapturedOutput saida) {
		emailService.enviar("ana@empresa.com", "Boas-vindas", "texto de boas-vindas");

		assertThat(saida.getAll()).contains("texto de boas-vindas");
	}
}
