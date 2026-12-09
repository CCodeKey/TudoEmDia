package ted.com.tudoemdia.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

// Tokens enviados por link ou cookie: só o hash vai para o banco, o token em si fica com a pessoa
public final class TokenSeguro {

	// 32 bytes = 256 bits de entropia; 43 caracteres em Base64 sem preenchimento
	private static final int BYTES = 32;
	private static final SecureRandom ALEATORIO = new SecureRandom();

	private TokenSeguro() {
	}

	public static String gerar() {
		byte[] bytes = new byte[BYTES];
		ALEATORIO.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	// SHA-256 em hexadecimal (64 caracteres)
	public static String hash(String token) {
		try {
			byte[] resumo = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(resumo);
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("SHA-256 indisponível", e);
		}
	}
}
