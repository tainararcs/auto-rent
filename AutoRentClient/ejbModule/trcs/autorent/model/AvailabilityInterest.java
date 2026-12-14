package trcs.autorent.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import trcs.autorent.enums.VehicleCategory;

/**
 * Interesse de um usuário em ser avisado quando houver um veículo disponível de determinada
 * categoria em uma agência, para o período informado.
 */
@Entity
@Table(name = "availability_interest")
public class AvailabilityInterest implements Serializable {

	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** Usuário interessado (usuarioId). */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	/** Agência desejada (agenciaId). */
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "agency_id", nullable = false)
	private Agency agency;

	/** Categoria desejada. */
	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private VehicleCategory category;

	/** Data pretendida de retirada (dataRetirada). */
	@Column(nullable = false)
	private LocalDate pickupDate;

	/** Data prevista de devolução (dataPrevDevolucao). */
	@Column(nullable = false)
	private LocalDate expectedReturnDate;

	/** Momento do cadastro do interesse (dataInscricao). */
	@Column(nullable = false)
	private LocalDateTime subscriptionDate;

	public AvailabilityInterest() {}

	public AvailabilityInterest(User user, Agency agency, VehicleCategory category, LocalDate pickupDate, LocalDate expectedReturnDate) {
		this.user = user;
		this.agency = agency;
		this.category = category;
		this.pickupDate = pickupDate;
		this.expectedReturnDate = expectedReturnDate;
		this.subscriptionDate = LocalDateTime.now();
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		this.user = user;
	}

	public Agency getAgency() {
		return agency;
	}

	public void setAgency(Agency agency) {
		this.agency = agency;
	}

	public VehicleCategory getCategory() {
		return category;
	}

	public void setCategory(VehicleCategory category) {
		this.category = category;
	}

	public LocalDate getPickupDate() {
		return pickupDate;
	}

	public void setPickupDate(LocalDate pickupDate) {
		this.pickupDate = pickupDate;
	}

	public LocalDate getExpectedReturnDate() {
		return expectedReturnDate;
	}

	public void setExpectedReturnDate(LocalDate expectedReturnDate) {
		this.expectedReturnDate = expectedReturnDate;
	}

	public LocalDateTime getSubscriptionDate() {
		return subscriptionDate;
	}

	public void setSubscriptionDate(LocalDateTime subscriptionDate) {
		this.subscriptionDate = subscriptionDate;
	}
}
