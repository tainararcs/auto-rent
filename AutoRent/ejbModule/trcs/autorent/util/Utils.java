package trcs.autorent.util;

/**
 * Classe utilitária com funções de apoio, como algoritmos de criptografia e hash.
 */
public class Utils {

	/**
	 * Nome da persistence unit definida no persistence.xml.
	 * Usada em anotações como @PersistenceContext.
	 */
	public static final String DATABASE_NAME = "autorent";

	/**
	 * Gera o hash de uma palavra-passe utilizando o método hash code básico.
	 * 
	 * @param password A palavra-passe em texto limpo
	 * @return O hash da palavra-passe em formato de String
	 */
	public static String getHashPassword(String password) {
		if (password == null) return "";
		return String.valueOf(password.hashCode());
	}

}
