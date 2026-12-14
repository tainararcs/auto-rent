package trcs.autorent.messaging;

import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.annotation.Resource;
import jakarta.ejb.Asynchronous;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.event.TransactionPhase;
import jakarta.inject.Inject;
import jakarta.jms.JMSContext;
import jakarta.jms.Queue;
import jakarta.json.bind.Jsonb;
import jakarta.json.bind.JsonbBuilder;
import trcs.autorent.event.MessagingConstants;
import trcs.autorent.event.RentalOverdueMessage;
import trcs.autorent.event.VehicleAvailableMessage;

/**
 * Produtor de mensagens: observa os eventos de notificação disparados pelos EJBs de negócio e os
 * publica na fila {@value MessagingConstants#NOTIFICATION_QUEUE} usando Jakarta Messaging (JMS).
 *
 * <ul>
 *   <li>{@link TransactionPhase#AFTER_SUCCESS}: a mensagem só é publicada se a transação da operação
 *       principal (devolução, mudança de status, verificação de atrasos) for confirmada. Se ela for
 *       desfeita, nenhuma notificação é enviada.</li>
 *   <li>{@link Asynchronous}: como o observador é um método de negócio do EJB, o container o executa
 *       em outra thread; a operação principal não espera pelo broker.</li>
 *   <li>Falhas de envio são apenas registradas em log, sem afetar o fluxo principal.</li>
 * </ul>
 *
 * <p>Cada mensagem é um {@code TextMessage} com o evento em JSON e a propriedade JMS
 * {@value MessagingConstants#PROPERTY_EVENT_TYPE}. O produtor não conhece os consumidores.</p>
 */
@Stateless
@Asynchronous
@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
public class NotificationPublisher {

	private static final Logger LOG = Logger.getLogger(NotificationPublisher.class.getName());

	/** Jsonb é thread-safe e pode ser compartilhado. */
	private static final Jsonb JSONB = JsonbBuilder.create();

	@Inject
	private JMSContext context;

	@Resource(lookup = MessagingConstants.NOTIFICATION_QUEUE)
	private Queue queue;

	public void onVehicleAvailable(@Observes(during = TransactionPhase.AFTER_SUCCESS) VehicleAvailableMessage message) {
		publish(VehicleAvailableMessage.TYPE, message);
	}

	public void onRentalOverdue(@Observes(during = TransactionPhase.AFTER_SUCCESS) RentalOverdueMessage message) {
		publish(RentalOverdueMessage.TYPE, message);
	}

	private void publish(String eventType, Object message) {
		try {
			String json = JSONB.toJson(message);
			context.createProducer().setProperty(MessagingConstants.PROPERTY_EVENT_TYPE, eventType).send(queue, json);
			LOG.info(() -> "[MESSAGING] Published " + eventType + ": " + json);
		} catch (RuntimeException e) {
			// A mensageria não pode interferir na lógica principal, apenas registra a falha.
			LOG.log(Level.WARNING, "[MESSAGING] Failed to publish " + eventType, e);
		}
	}
}
