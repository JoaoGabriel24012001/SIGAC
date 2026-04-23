package br.edu.ifba.atividades_complementares.security;

import br.edu.ifba.atividades_complementares.model.Discente;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class DiscenteDetails implements UserDetails {

    private final Discente discente;

    public DiscenteDetails(Discente discente) {
        this.discente = discente;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_DISCENTE"));
    }

    @Override
    public String getPassword() {
        return discente.getSenhaHash();
    }

    @Override
    public String getUsername() {
        return discente.getEmail();
    }

    public Discente getDiscente() {
        return discente;
    }
}
