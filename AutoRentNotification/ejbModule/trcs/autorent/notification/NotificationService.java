package trcs.autorent.notification;

import java.time.format.DateTimeFormatter;
import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.ejb.Stateless;
import jakarta.json.bind.Jsonb;
import jakarta.json.bind.JsonbBuilder;
import jakarta.json.bind.JsonbException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import trcs.autorent.event.RentalOverdueMessage;
import trcs.autorent.event.VehicleAvailableMessage;
import trcs.autorent.notification.model.NotificationHistory;

/**
 * Processa as notificações recebidas da fila: registra no histórico e simula o envio ao usuário
 * (log no console do servidor).
 */
@Stateless
public class NotificationService {

	private static final Logger LOG = Logger.getLogger(NotificationService.class.getName());
	private static final Jsonb JSONB = JsonbBuilder.create();
	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	@PersistenceContext(unitName = "autorent-notification")
	private EntityManager em;

	/**
	 * Processa uma mensagem. Mensagens já registradas (reentrega) e mensagens inválidas são
	 * descartadas com log, para não ficarem sendo reentregues indefinidamente.
	 *
	 * @param messageId ID da mensagem JMS
	 * @param eventType Tipo do evento (propriedade JMS eventType)
	 * @param json Corpo da mensagem
	 */
	public void process(String messageId, String eventType, String json) {
		if (alreadyProcessed(messageId)) {
			LOG.info(() -> "[NOTIFICATION] Message " + messageId + " already processed; ignored");
			return;
		}

		Long userId;
		String name, email, content;
		try {
			if (VehicleAvailableMessage.TYPE.equals(eventType)) {
				VehicleAvailableMessage msg = JSONB.fromJson(json, VehicleAvailableMessage.class);
				userId = msg.usuarioId();
				name = msg.nomeUsuario();
				email = msg.emailUsuario();
				content = availableText(msg);
			} else if (RentalOverdueMessage.TYPE.equals(eventType)) {
				RentalOverdueMessage msg = JSONB.fromJson(json, RentalOverdueMessage.class);
				userId = msg.usuarioId();
				name = msg.nomeUsuario();
				email = msg.emailUsuario();
				content = overdueText(msg);
			} else {
				LOG.warning(() -> "[NOTIFICATION] Unknown event type (" + eventType + "); message ignored: " + json);
				return;
			}
		} catch (JsonbException e) {
			LOG.log(Level.WARNING, "[NOTIFICATION] Invalid content; message ignored: " + json, e);
			return;
		}

		// Simula o envio ao usuário.
		LOG.info(String.format("[NOTIFICATION] %s → %s <%s>: %s", eventType, name, email, content));

		em.persist(new NotificationHistory(messageId, eventType, userId, content, json));
	}

	private boolean alreadyProcessed(String messageId) {
		return em.createQuery("SELECT COUNT(h) FROM NotificationHistory h WHERE h.messageId = :id", Long.class)
				.setParameter("id", messageId)
				.getSingleResult() > 0;
	}

	private static String availableText(VehicleAvailableMessage msg) {
		return String.format("Olá, %s! Um veículo da categoria %s ficou disponível na agência %s: %s %s (placa %s). "
				+ "Esta notificação não garante a reserva; faça a locação pelo AutoRent.",
				msg.nomeUsuario(), msg.categoria(), msg.nomeAgencia(), msg.marca(), msg.modelo(), msg.placa());
	}

	private static String overdueText(RentalOverdueMessage msg) {
		return String.format("Olá, %s! A locação #%d do veículo de placa %s deveria ter sido devolvida em %s "
				+ "e está com %d dia(s) de atraso. Por favor, providencie a devolução.",
				msg.nomeUsuario(), msg.locacaoId(), msg.placa(), msg.dataPrevDevolucao().format(DATE), msg.diasEmAtraso());
	}
}
