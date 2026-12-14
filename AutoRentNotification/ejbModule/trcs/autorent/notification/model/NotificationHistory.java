package trcs.autorent.notification.model;

import java.io.Serializable;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Registro de uma notificação processada pelo serviço consumidor (tabela de histórico).
 * Pertence apenas ao serviço de notificações: não referencia as entidades do núcleo do sistema.
 * Os demais dados do evento (destinatário, veículo, locação) ficam na mensagem original ({@code payload}).
 */
@Entity
@Table(name = "notification_history")
public class NotificationHistory implements Serializable {

	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** ID da mensagem JMS: garante que uma mensagem reentregue não seja registrada duas vezes. */
	@Column(nullable = false, unique = true, length = 100)
	private String messageId;

	/** VEICULO_DISPONIVEL ou LOCACAO_EM_ATRASO. */
	@Column(nullable = false, length = 30)
	private String eventType;

	/** Usuário notificado. */
	private Long userId;

	/** Texto da notificação apresentado ao usuário. */
	@Column(nullable = false, length = 500)
	private String content;

	/** Mensagem original recebida (JSON). */
	@Column(nullable = false, columnDefinition = "text")
	private String payload;

	@Column(nullable = false)
	private LocalDateTime receivedAt = LocalDateTime.now();

	protected NotificationHistory() {}

	public NotificationHistory(String messageId, String eventType, Long userId, String content, String payload) {
		this.messageId = messageId;
		this.eventType = eventType;
		this.userId = userId;
		this.content = content;
		this.payload = payload;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getMessageId() {
		return messageId;
	}

	public void setMessageId(String messageId) {
		this.messageId = messageId;
	}

	public String getEventType() {
		return eventType;
	}

	public void setEventType(String eventType) {
		this.eventType = eventType;
	}

	public Long getUserId() {
		return userId;
	}

	public void setUserId(Long userId) {
		this.userId = userId;
	}

	public String getContent() {
		return content;
	}

	public void setContent(String content) {
		this.content = content;
	}

	public String getPayload() {
		return payload;
	}

	public void setPayload(String payload) {
		this.payload = payload;
	}

	public LocalDateTime getReceivedAt() {
		return receivedAt;
	}

	public void setReceivedAt(LocalDateTime receivedAt) {
		this.receivedAt = receivedAt;
	}
	
	
}
