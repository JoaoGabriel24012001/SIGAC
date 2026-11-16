package br.edu.ifba.atividades_complementares.config;

import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.ExceptionMappingAuthenticationFailureHandler;

import br.edu.ifba.atividades_complementares.model.enums.TipoConta;
import br.edu.ifba.atividades_complementares.security.DiscenteUserDetailsService;
import br.edu.ifba.atividades_complementares.security.ProvedorAutenticacaoComBloqueio;
import br.edu.ifba.atividades_complementares.security.UsuarioUserDetailsService;
import br.edu.ifba.atividades_complementares.service.BloqueioLoginService;
import lombok.RequiredArgsConstructor;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final DiscenteUserDetailsService discenteUserDetailsService;
    private final UsuarioUserDetailsService usuarioUserDetailsService;
    private final BloqueioLoginService bloqueioLoginService;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    // -------------------------------------------------------
    // Cadeia 1: Funcionários — rotas /usuario/** e /login/usuario
    // -------------------------------------------------------
    @Bean
    @Order(1)
    public SecurityFilterChain usuarioFilterChain(HttpSecurity http) throws Exception {
        AuthenticationProvider provider = comBloqueio(usuarioUserDetailsService, TipoConta.USUARIO);
        AuthenticationManager authManager = new ProviderManager(provider);

        http
            .securityMatcher("/usuario/**", "/login/usuario")
            .authenticationProvider(provider)
            .authenticationManager(authManager)
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/login/usuario").permitAll()
                .requestMatchers("/usuario/**").hasAnyRole("SUPER_ADMIN","COORDENADOR", "AVALIADOR", "CONFERENTE")
            )
            .formLogin(form -> form
                .loginPage("/login/usuario")
                .loginProcessingUrl("/login/usuario")
                .defaultSuccessUrl("/usuario/dashboard", true)
                .failureHandler(falhaDeLogin("/login/usuario"))
                .usernameParameter("email")
                .passwordParameter("senha")
            )
            .logout(logout -> logout
                .logoutUrl("/usuario/logout")
                .logoutSuccessUrl("/login/usuario?saiu=true")
            )
            .exceptionHandling(ex -> ex
                .accessDeniedPage("/erro/acesso-negado")
            );

        return http.build();
    }

    // -------------------------------------------------------
    // Cadeia 2: Discentes — rotas /discente/**, /login/discente e /cadastro
    // -------------------------------------------------------
    @Bean
    @Order(2)
    public SecurityFilterChain discenteFilterChain(HttpSecurity http) throws Exception {
        AuthenticationProvider provider = comBloqueio(discenteUserDetailsService, TipoConta.DISCENTE);
        AuthenticationManager authManager = new ProviderManager(provider);

        http
            .securityMatcher("/discente/**", "/login/discente", "/cadastro/**")
            .authenticationManager(authManager)
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/login/discente", "/cadastro/**").permitAll()
                .requestMatchers("/discente/**").hasRole("DISCENTE")
            )
            .formLogin(form -> form
                .loginPage("/login/discente")
                .loginProcessingUrl("/login/discente")
                .defaultSuccessUrl("/discente/dashboard", true)
                .failureHandler(falhaDeLogin("/login/discente"))
                .usernameParameter("email")
                .passwordParameter("senha")
            )
            .logout(logout -> logout
                .logoutUrl("/discente/logout")
                .logoutSuccessUrl("/login/discente?saiu=true")
            )
            .exceptionHandling(ex -> ex
                .accessDeniedPage("/erro/acesso-negado")
            );

        return http.build();
    }

    // -------------------------------------------------------
    // Cadeia 3: Recursos estáticos e rotas públicas gerais
    // -------------------------------------------------------
    @Bean
    @Order(3)
    public SecurityFilterChain publicFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/css/**", "/js/**", "/images/**", "/recuperar-senha", "/redefinir-senha").permitAll()
                .requestMatchers("/", "/error", "/erro/**").permitAll()
                .requestMatchers("/verificar-parecer", "/verificar-parecer/**").permitAll()
                .anyRequest().authenticated()
            );

        return http.build();
    }

    // -------------------------------------------------------
    // Bloqueio temporário por tentativas malsucedidas (RF03)
    // -------------------------------------------------------

    /**
     * Provedor de autenticação por e-mail e senha, envolvido pela contagem
     * de tentativas: cada tela de login conta as suas separadamente.
     */
    private AuthenticationProvider comBloqueio(UserDetailsService userDetailsService, TipoConta tipoConta) {
        DaoAuthenticationProvider dao = new DaoAuthenticationProvider(userDetailsService);
        dao.setPasswordEncoder(passwordEncoder());
        return new ProvedorAutenticacaoComBloqueio(dao, bloqueioLoginService, tipoConta);
    }

    /**
     * Falha comum volta à tela com a mensagem genérica, que não revela se o
     * e-mail existe; conta bloqueada volta com a mensagem específica.
     */
    private AuthenticationFailureHandler falhaDeLogin(String paginaLogin) {
        ExceptionMappingAuthenticationFailureHandler handler =
                new ExceptionMappingAuthenticationFailureHandler();
        handler.setDefaultFailureUrl(paginaLogin + "?erro=true");
        handler.setExceptionMappings(
                Map.of(LockedException.class.getName(), paginaLogin + "?bloqueado=true"));
        return handler;
    }

}
