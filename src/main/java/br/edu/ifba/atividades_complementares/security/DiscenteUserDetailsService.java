package br.edu.ifba.atividades_complementares.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import br.edu.ifba.atividades_complementares.repository.DiscenteRepository;
import lombok.RequiredArgsConstructor;

@Service("discenteUserDetailsService")
@RequiredArgsConstructor
public class DiscenteUserDetailsService implements UserDetailsService {

    private final DiscenteRepository discenteRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return discenteRepository.findByEmail(email)
                .map(DiscenteDetails::new)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Discente não encontrado com o email: " + email
                ));
    }
}
