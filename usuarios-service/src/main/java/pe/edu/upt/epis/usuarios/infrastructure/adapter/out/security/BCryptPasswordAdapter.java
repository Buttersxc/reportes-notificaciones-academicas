package pe.edu.upt.epis.usuarios.infrastructure.adapter.out.security;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import pe.edu.upt.epis.usuarios.application.port.out.PasswordHasherPort;

@Component
class BCryptPasswordAdapter implements PasswordHasherPort {

    private final PasswordEncoder encoder;

    BCryptPasswordAdapter(PasswordEncoder encoder) {
        this.encoder = encoder;
    }

    @Override
    public String hash(String passwordPlano) {
        return encoder.encode(passwordPlano);
    }

    @Override
    public boolean coincide(String passwordPlano, String hash) {
        return encoder.matches(passwordPlano, hash);
    }
}
