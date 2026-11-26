package revisado;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/** Implementação JDBC segura quanto à montagem da consulta e ao fechamento de recursos. */
public final class RepositorioUsuariosJdbc implements RepositorioUsuarios {
    private static final String SQL = "SELECT nome FROM usuarios WHERE usuario = ? AND senha = ?";
    private final String url;
    private final String usuarioBanco;
    private final String senhaBanco;

    public RepositorioUsuariosJdbc(String url, String usuarioBanco, String senhaBanco) {
        this.url = exigirConfiguracao(url, "URL do banco");
        this.usuarioBanco = exigirConfiguracao(usuarioBanco, "usuário do banco");
        this.senhaBanco = exigirConfiguracao(senhaBanco, "senha do banco");
    }

    private static String exigirConfiguracao(String valor, String nome) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("Configuração ausente: " + nome);
        }
        return valor;
    }

    @Override
    public Optional<UsuarioAutenticado> autenticar(String usuario, String senha) {
        try (Connection conexao = DriverManager.getConnection(url, usuarioBanco, senhaBanco);
             PreparedStatement comando = conexao.prepareStatement(SQL)) {
            comando.setString(1, usuario);
            comando.setString(2, senha);
            try (ResultSet resultado = comando.executeQuery()) {
                if (resultado.next()) {
                    return Optional.of(new UsuarioAutenticado(resultado.getString("nome")));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new FalhaAcessoDados("Não foi possível autenticar no banco de dados.", e);
        }
    }

    public static final class FalhaAcessoDados extends RuntimeException {
        public FalhaAcessoDados(String mensagem, Throwable causa) { super(mensagem, causa); }
    }
}
