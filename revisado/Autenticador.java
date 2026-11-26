package revisado;

import java.util.Objects;
import java.util.Optional;

/** Serviço sem estado compartilhado: cada chamada devolve seu próprio resultado. */
public final class Autenticador {
    private final RepositorioUsuarios repositorio;

    public Autenticador(RepositorioUsuarios repositorio) {
        this.repositorio = Objects.requireNonNull(repositorio, "repositorio");
    }

    public Optional<UsuarioAutenticado> autenticar(String usuario, String senha) {
        if (usuario == null || usuario.isBlank() || senha == null || senha.isBlank()) {
            return Optional.empty();
        }
        return repositorio.autenticar(usuario, senha);
    }
}
