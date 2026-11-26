package testes;

import revisado.Autenticador;
import revisado.RepositorioUsuarios;
import revisado.UsuarioAutenticado;

import java.util.Optional;

/** Testes repetíveis sem servidor JDBC; executados com asserções próprias. */
public final class TestesAutenticacao {
    private static int aprovados;

    public static void main(String[] args) {
        FakeRepositorio repo = new FakeRepositorio();
        Autenticador autenticador = new Autenticador(repo);

        verificar("valid credentials", () -> {
            Optional<UsuarioAutenticado> r = autenticador.autenticar("ana", "segredo");
            exigir(r.isPresent() && r.get().nome().equals("Ana"), "deveria autenticar Ana");
        });
        verificar("wrong password", () -> {
            exigir(autenticador.autenticar("ana", "errada").isEmpty(), "não deveria autenticar");
        });
        verificar("unknown user", () -> {
            exigir(autenticador.autenticar("inexistente", "x").isEmpty(), "deveria retornar vazio");
        });
        verificar("null input", () -> {
            exigir(autenticador.autenticar(null, "x").isEmpty(), "nulo deveria ser recusado");
        });
        verificar("blank input", () -> {
            exigir(autenticador.autenticar("  ", "x").isEmpty(), "branco deveria ser recusado");
        });
        verificar("injection string treated as data", () -> {
            exigir(autenticador.autenticar("' OR '1'='1", "x").isEmpty(), "entrada não deve autenticar");
        });
        verificar("repository failure propagated", () -> {
            repo.falhar = true;
            try {
                autenticador.autenticar("ana", "segredo");
                throw new AssertionError("falha de acesso deveria ser propagada");
            } catch (IllegalStateException esperada) {
                exigir(esperada.getMessage().contains("indisponível"), "mensagem técnica ausente");
            } finally {
                repo.falhar = false;
            }
        });
        System.out.println("Resultado: " + aprovados + "/7 tests passed.");
    }

    private static void verificar(String nome, Runnable teste) {
        try {
            teste.run();
            aprovados++;
            System.out.println("PASS - " + nome);
        } catch (Throwable e) {
            System.out.println("FAIL - " + nome + ": " + e.getMessage());
            throw e;
        }
    }

    private static void exigir(boolean condicao, String mensagem) {
        if (!condicao) throw new AssertionError(mensagem);
    }

    private static final class FakeRepositorio implements RepositorioUsuarios {
        boolean falhar;
        @Override public Optional<UsuarioAutenticado> autenticar(String usuario, String senha) {
            if (falhar) throw new IllegalStateException("Banco de teste indisponível");
            if ("ana".equals(usuario) && "segredo".equals(senha)) {
                return Optional.of(new UsuarioAutenticado("Ana"));
            }
            return Optional.empty();
        }
    }
}
