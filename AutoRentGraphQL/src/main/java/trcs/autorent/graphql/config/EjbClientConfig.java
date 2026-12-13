package trcs.autorent.graphql.config;

import java.util.Properties;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import trcs.autorent.sessionbean.IAgency;
import trcs.autorent.sessionbean.IFleet;
import trcs.autorent.sessionbean.IRental;
import trcs.autorent.sessionbean.IVehicle;

/**
 * Exposes the remote AutoRent EJBs as Spring beans, using the same JNDI lookup
 * as AutoRentDesktop ({@code ejb:<app>/<module>/<bean>!<interface>}).
 *
 * <p>The {@code ejb:} proxies are created without connecting to the server, so
 * this application starts even if WildFly is still down; the connection is made
 * on the first invocation.</p>
 */
@Configuration
public class EjbClientConfig {

	@Value("${autorent.ejb.provider-url}")
	private String providerUrl;

	@Value("${autorent.ejb.app-name}")
	private String appName;

	@Value("${autorent.ejb.module-name}")
	private String moduleName;

	@Bean
	public InitialContext ejbInitialContext() throws NamingException {
		Properties properties = new Properties();
		properties.put(Context.INITIAL_CONTEXT_FACTORY, "org.wildfly.naming.client.WildFlyInitialContextFactory");
		properties.put(Context.PROVIDER_URL, providerUrl);
		return new InitialContext(properties);
	}

	@Bean
	public IVehicle vehicleBean(InitialContext context) throws NamingException {
		return lookup(context, "VehicleSB", IVehicle.class);
	}

	@Bean
	public IAgency agencyBean(InitialContext context) throws NamingException {
		return lookup(context, "AgencySB", IAgency.class);
	}

	@Bean
	public IRental rentalBean(InitialContext context) throws NamingException {
		return lookup(context, "RentalSB", IRental.class);
	}

	@Bean
	public IFleet fleetBean(InitialContext context) throws NamingException {
		return lookup(context, "FleetSB", IFleet.class);
	}

	private <T> T lookup(InitialContext context, String beanName, Class<T> remoteInterface) throws NamingException {
		String jndiName = String.format("ejb:%s/%s/%s!%s", appName, moduleName, beanName, remoteInterface.getName());
		return remoteInterface.cast(context.lookup(jndiName));
	}
}
