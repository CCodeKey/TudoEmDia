package ted.com.tudoemdia.service;

import java.util.concurrent.Executor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

@Service
public class EmailService {

	private static final Logger log = LoggerFactory.getLogger(EmailService.class);

	// Até 3 novas tentativas por mensagem (RNF10)
	private static final int NOVAS_TENTATIVAS = 3;
	private static final long ESPERA_ENTRE_TENTATIVAS_MS = 2000;

	private final ObjectProvider<JavaMailSender> mailSender;
	private final Executor executor;
	private final String host;
	private final String remetente;

	public EmailService(ObjectProvider<JavaMailSender> mailSender,
			@Qualifier("applicationTaskExecutor") Executor executor, @Value("${spring.mail.host:}") String host,
			@Value("${app.email.remetente}") String remetente) {
		this.mailSender = mailSender;
		this.executor = executor;
		this.host = host;
		this.remetente = remetente;
	}

	public boolean habilitado() {
		return StringUtils.hasText(host) && mailSender.getIfAvailable() != null;
	}

	// Lança MailException se todas as tentativas falharem
	public void enviar(String para, String assunto, String texto) {
		enviar(para, assunto, texto, false);
	}

	// Sigiloso: o texto leva um link de acesso (ex.: redefinição de senha) e nunca vai para o log
	public void enviar(String para, String assunto, String texto, boolean sigiloso) {
		if (!habilitado()) {
			// Só em desenvolvimento, sem servidor de e-mail configurado
			if (sigiloso) {
				log.warn("E-mail não configurado (MAIL_HOST); a mensagem \"{}\" não foi enviada. O conteúdo tem um "
						+ "link de acesso e não é registrado no log: use o Mailpit (ver .env.example).", assunto);
			} else {
				log.warn("E-mail não configurado (MAIL_HOST); a mensagem não foi enviada.\nAssunto: {}\n{}", assunto,
						texto);
			}
			return;
		}
		SimpleMailMessage mensagem = new SimpleMailMessage();
		mensagem.setFrom(remetente);
		mensagem.setTo(para);
		mensagem.setSubject(assunto);
		mensagem.setText(texto);
		for (int tentativa = 1;; tentativa++) {
			try {
				mailSender.getObject().send(mensagem);
				// Só o assunto: o endereço da pessoa não vai para o log (LGPD)
				log.info("E-mail \"{}\" entregue ao servidor de e-mail", assunto);
				return;
			} catch (MailException e) {
				if (tentativa > NOVAS_TENTATIVAS) {
					log.error("Falha ao enviar o e-mail \"{}\" após {} tentativas", assunto, tentativa, e);
					throw e;
				}
				log.warn("Falha ao enviar o e-mail \"{}\" (tentativa {}); tentando novamente", assunto, tentativa);
				aguardar();
			}
		}
	}

	// Envia só depois que a transação for confirmada, para não avisar algo que foi desfeito
	public void enviarAposCommit(String para, String assunto, String texto) {
		if (!TransactionSynchronizationManager.isSynchronizationActive()) {
			enviar(para, assunto, texto);
			return;
		}
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCommit() {
				try {
					enviar(para, assunto, texto);
				} catch (MailException e) {
					// Já registrado em log; a operação principal foi concluída
				}
			}
		});
	}

	// Envia em segundo plano, depois que a transação for confirmada: as novas tentativas não atrasam a resposta,
	// e o tempo de resposta não revela se houve envio (ex.: se o e-mail tem conta no sistema)
	public void enviarEmSegundoPlano(String para, String assunto, String texto, boolean sigiloso) {
		Runnable envio = () -> executor.execute(() -> {
			try {
				enviar(para, assunto, texto, sigiloso);
			} catch (MailException e) {
				// Já registrado em log
			} catch (RuntimeException e) {
				log.error("Falha inesperada ao enviar o e-mail \"{}\"", assunto, e);
			}
		});
		if (!TransactionSynchronizationManager.isSynchronizationActive()) {
			envio.run();
			return;
		}
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCommit() {
				envio.run();
			}
		});
	}

	private void aguardar() {
		try {
			Thread.sleep(ESPERA_ENTRE_TENTATIVAS_MS);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}
}
