package trcs.autorent.event;

/**
 * Nomes compartilhados entre o produtor (módulo AutoRent) e o consumidor (módulo AutoRentNotification).
 * É o único ponto de contato entre eles além do conteúdo das mensagens.
 */
public final class MessagingConstants {

	private MessagingConstants() {}

	/** JNDI da fila de notificações (declarada no módulo consumidor com @JMSDestinationDefinition). */
	public static final String NOTIFICATION_QUEUE = "java:/jms/queue/AutoRentNotifications";

	/** Nome físico da fila no broker (ActiveMQ Artemis embutido no WildFly). */
	public static final String NOTIFICATION_QUEUE_NAME = "AutoRentNotifications";

	/** Propriedade JMS com o tipo do evento (permite seletores e roteamento sem abrir o corpo). */
	public static final String PROPERTY_EVENT_TYPE = "eventType";
}
