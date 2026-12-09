package ted.com.tudoemdia.config;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import ted.com.tudoemdia.repository.DispositivoConhecidoRepository;
import ted.com.tudoemdia.security.SessaoDispositivoFilter;

@Configuration
public class SegurancaConfig {

	@Bean
	public SecurityFilterChain filtroSeguranca(HttpSecurity http, SecurityContextRepository contextoRepository,
			DispositivoConhecidoRepository dispositivoRepository,
			@Value("${app.seguranca.exigir-https}") boolean exigirHttps,
			@Value("${app.seguranca.csrf-habilitado}") boolean csrfHabilitado) throws Exception {
		if (exigirHttps) {
			// Acessos por HTTP são redirecionados para HTTPS (RNF13)
			http.redirectToHttps(Customizer.withDefaults());
		}
		if (csrfHabilitado) {
			// Token CSRF no cookie XSRF-TOKEN, devolvido pelo front no cabeçalho X-XSRF-TOKEN
			http.csrf(csrf -> csrf.spa());
		} else {
			// Desligado temporariamente para facilitar os testes manuais; religar antes de produção
			http.csrf(AbstractHttpConfigurer::disable);
		}
		http
				.cors(cors -> {
				})
				.securityContext(contexto -> contexto.securityContextRepository(contextoRepository))
				// Sessão de um dispositivo desconectado pelo titular deixa de valer (RN100)
				.addFilterAfter(new SessaoDispositivoFilter(dispositivoRepository), SecurityContextHolderFilter.class)
				.authorizeHttpRequests(rotas -> rotas
						.requestMatchers(HttpMethod.GET, "/api/auth/csrf", "/api/convites/*").permitAll()
						.requestMatchers(HttpMethod.POST, "/api/auth/cadastro", "/api/auth/login",
								"/api/auth/recuperacao-senha", "/api/auth/recuperacao-senha/*").permitAll()
						.requestMatchers("/error", "/actuator/health", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
						// Toda rota com dados da empresa exige login (RNF01)
						.anyRequest().authenticated())
				.exceptionHandling(erros -> erros.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
				.formLogin(AbstractHttpConfigurer::disable)
				.httpBasic(AbstractHttpConfigurer::disable)
				.logout(logout -> logout
						.logoutUrl("/api/auth/logout")
						.logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)));
		return http.build();
	}

	@Bean
	public SecurityContextRepository securityContextRepository() {
		return new HttpSessionSecurityContextRepository();
	}

	// O login é feito pelo AuthService; isto impede o Spring de criar um usuário padrão com senha no log
	@Bean
	public UserDetailsService userDetailsService() {
		return username -> {
			throw new UsernameNotFoundException(username);
		};
	}

	// BCrypt com custo 10 (RNF02)
	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder(10);
	}

	@Bean
	public CorsConfigurationSource corsConfigurationSource(@Value("${app.frontend-url}") String frontendUrl) {
		CorsConfiguration cors = new CorsConfiguration();
		cors.setAllowedOrigins(List.of(frontendUrl));
		cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		cors.setAllowedHeaders(List.of("Content-Type", "X-XSRF-TOKEN"));
		cors.setExposedHeaders(List.of("Content-Disposition"));
		cors.setAllowCredentials(true);
		UrlBasedCorsConfigurationSource fonte = new UrlBasedCorsConfigurationSource();
		fonte.registerCorsConfiguration("/api/**", cors);
		return fonte;
	}
}
