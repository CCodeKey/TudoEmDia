package ted.com.tudoemdia.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class EnderecoFrontendTest {

	@Test
	void montaLinksSoComODominioConfigurado() {
		EnderecoFrontend endereco = new EnderecoFrontend(" https://app.tudoemdia.com.br/ ", true);

		assertThat(endereco.link("/recuperar-senha")).isEqualTo("https://app.tudoemdia.com.br/recuperar-senha");
	}

	@Test
	void recusaEnderecosQuePoderiamDesviarOLink() {
		assertThatThrownBy(() -> EnderecoFrontend.validar("http://app.tudoemdia.com.br", true))
				.isInstanceOf(IllegalStateException.class);
		assertThatThrownBy(() -> EnderecoFrontend.validar("app.tudoemdia.com.br", false))
				.isInstanceOf(IllegalStateException.class);
		assertThatThrownBy(() -> EnderecoFrontend.validar("https://alguem@outro.com", false))
				.isInstanceOf(IllegalStateException.class);
		assertThatThrownBy(() -> EnderecoFrontend.validar("https://app.tudoemdia.com.br?x=1", false))
				.isInstanceOf(IllegalStateException.class);
		assertThatThrownBy(() -> EnderecoFrontend.validar("javascript:alert(1)", false))
				.isInstanceOf(IllegalStateException.class);
		assertThat(EnderecoFrontend.validar("http://localhost:5173", false)).isEqualTo("http://localhost:5173");
	}
}
