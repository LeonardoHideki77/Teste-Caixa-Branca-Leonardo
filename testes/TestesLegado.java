/** Demonstra a falha de conexão do legado neste ambiente sem driver MySQL. */
public final class TestesLegado {
    public static void main(String[] args) {
        AutenticacaoLegada legado = new AutenticacaoLegada();
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            throw new IllegalStateException("Driver MySQL presente; revise a pré-condição deste teste.");
        } catch (ClassNotFoundException esperadoNesteAmbiente) { /* pré-condição satisfeita */ }
        java.sql.Connection conexao = legado.abrirConexao();
        if (conexao != null) throw new AssertionError("esperava null sem driver MySQL");
        System.out.println("PASS - legacy: connection failure was hidden and abrirConexao returned null");
        System.out.println("OBSERVED - without connection, autenticar hides exception and returns "
                + legado.autenticar("ana", "qualquer") + ".");
    }
}
