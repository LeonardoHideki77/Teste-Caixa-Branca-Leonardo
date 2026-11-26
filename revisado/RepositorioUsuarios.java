package revisado;

import java.util.Optional;

/** Porta de acesso a usuários; permite trocar JDBC por um repositório de teste. */
public interface RepositorioUsuarios {
    Optional<UsuarioAutenticado> autenticar(String usuario, String senha);
}
