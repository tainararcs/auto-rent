package trcs.autorent.notification;

import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.ejb.ActivationConfigProperty;
import jakarta.ejb.EJB;
import jakarta.ejb.MessageDriven;
import jakarta.jms.JMSDestinationDefinition;
import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.jms.MessageListener;
import jakarta.jms.TextMessage;
import trcs.autorent.event.MessagingConstants;

/**
 * Serviço consumidor de notificações (Message-Driven Bean).
 *
 * <p>Escuta a fila {@value MessagingConstants#NOTIFICATION_QUEUE}, que também é declarada aqui com {@link JMSDestinationDefinition}: 
 * o broker (ActiveMQ Artemis do WildFly) cria a fila no deploy, sem configuração manual no servidor. 
 * Cada mensagem recebida é repassada ao {@link NotificationService}, que registra o histórico e simula o envio ao usuário.</p>
 *
 * <p>Este módulo não altera veículos nem locações e não conhece os produtores: a comunicação
 * ocorre exclusivamente pelas mensagens.</p>
 */
@JMSDestinationDefinition(
		name = MessagingConstants.NOTIFICATION_QUEUE,
		interfaceName = "jakarta.jms.Queue",
		destinationName = MessagingConstants.NOTIFICATION_QUEUE_NAME)
@MessageDriven(name = "NotificationMDB", activationConfig = {
		@ActivationConfigProperty(propertyName = "destinationLookup", propertyValue = MessagingConstants.NOTIFICATION_QUEUE),
		@ActivationConfigProperty(propertyName = "destinationType", propertyValue = "jakarta.jms.Queue"),
		@ActivationConfigProperty(propertyName = "acknowledgeMode", propertyValue = "Auto-acknowledge")
})
public class NotificationMDB implements MessageListener {

	private static final Logger LOG = Logger.getLogger(NotificationMDB.class.getName());

	@EJB
	private NotificationService notificationService;

	@Override
	public void onMessage(Message message) {
		try {
			if (!(message instanceof TextMessage textMessage)) {
				LOG.warning(() -> "[NOTIFICATION] Ignored message (unsupported format): " + message);
				return;
			}

			String eventType = message.getStringProperty(MessagingConstants.PROPERTY_EVENT_TYPE);
			notificationService.process(message.getJMSMessageID(), eventType, textMessage.getText());
		} catch (JMSException e) {
			LOG.log(Level.SEVERE, "[NOTIFICATION] Error reading the received message", e);
		}
	}
}
