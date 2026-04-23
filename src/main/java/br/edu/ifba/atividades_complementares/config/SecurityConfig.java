package br.edu.ifba.atividades_complementares.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import br.edu.ifba.atividades_complementares.security.DiscenteUserDetailsService;
import br.edu.ifba.atividades_complementares.security.UsuarioUserDetailsService;
import lombok.RequiredArgsConstructor;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final DiscenteUserDetailsService discenteUserDetailsService;
    private final UsuarioUserDetailsService usuarioUserDetailsService;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public AuthenticationManager authenticationManager() {
        DaoAuthenticationProvider usuarioProvider = new DaoAuthenticationProvider(usuarioUserDetailsService);
        usuarioProvider.setPasswordEncoder(passwordEncoder());

        DaoAuthenticationProvider discenteProvider = new DaoAuthenticationProvider(discenteUserDetailsService);
        discenteProvider.setPasswordEncoder(passwordEncoder());

        return new ProviderManager(usuarioProvider, discenteProvider);
    }

    // -------------------------------------------------------
    // Cadeia 1: Funcionários — rotas /funcionario/** e /login/funcionario
    // -------------------------------------------------------
    @Bean
    @Order(1)
    public SecurityFilterChain funcionarioFilterChain(HttpSecurity http) throws Exception {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(usuarioUserDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        AuthenticationManager authManager = new ProviderManager(provider);

        http
            .securityMatcher("/funcionario/**", "/login/funcionario")
            .authenticationManager(authManager)
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/login/funcionario").permitAll()
                .requestMatchers("/funcionario/**").hasAnyRole("COORDENADOR", "AVALIADOR", "CONFERENTE")
            )
            .formLogin(form -> form
                .loginPage("/login/funcionario")
                .loginProcessingUrl("/login/funcionario")
                .defaultSuccessUrl("/funcionario/dashboard", true)
                .failureUrl("/login/funcionario?erro=true")
                .usernameParameter("email")
                .passwordParameter("senha")
            )
            .logout(logout -> logout
                .logoutUrl("/funcionario/logout")
                .logoutSuccessUrl("/login/funcionario?saiu=true")
            );

        return http.build();
    }

    // -------------------------------------------------------
    // Cadeia 2: Discentes — rotas /discente/**, /login/discente e /cadastro
    // -------------------------------------------------------
    @Bean
    @Order(2)
    public SecurityFilterChain discenteFilterChain(HttpSecurity http) throws Exception {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(discenteUserDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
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
                .failureUrl("/login/discente?erro=true")
                .usernameParameter("email")
                .passwordParameter("senha")
            )
            .logout(logout -> logout
                .logoutUrl("/discente/logout")
                .logoutSuccessUrl("/login/discente?saiu=true")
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
                .requestMatchers("/css/**", "/js/**", "/images/**").permitAll()
                .requestMatchers("/", "/error").permitAll()
                .anyRequest().authenticated()
            );

        return http.build();
    }
}
