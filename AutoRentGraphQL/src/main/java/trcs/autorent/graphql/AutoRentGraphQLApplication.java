package trcs.autorent.graphql;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * API GraphQL do AutoRent: camada de consulta agregada que consome os EJBs
 * remotos implantados no WildFly (AutoRentEAR), sem acesso direto ao banco.
 */
@SpringBootApplication
public class AutoRentGraphQLApplication {

	public static void main(String[] args) {
		SpringApplication.run(AutoRentGraphQLApplication.class, args);
	}
}
