package trcs.autorent.managedbean;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import trcs.autorent.enums.VehicleCategory;
import trcs.autorent.exception.BusinessException;
import trcs.autorent.model.Agency;
import trcs.autorent.model.AvailabilityInterest;
import trcs.autorent.model.User;
import trcs.autorent.sessionbean.IAgency;
import trcs.autorent.sessionbean.IInterest;

/**
 * Managed Bean da tela "Avise-me": o usuário logado cadastra o interesse por disponibilidade
 * (agência, categoria e período) e consulta os interesses já cadastrados.
 *
 * <p>As regras (veículo já disponível, interesse duplicado, período inválido) ficam no EJB
 * {@code InterestSB}; aqui as {@link BusinessException} viram a mensagem de erro exibida na tela. O aviso em si é
 * gerado depois, pela mensageria, quando um veículo da categoria fica disponível na agência.</p>
 */
@RequestScoped
@Named("interestMB")
public class InterestMB implements Serializable {

	private static final long serialVersionUID = 1L;

	@EJB
	private IInterest iInterest;

	@EJB
	private IAgency iAgency;

	@Inject
	private UserMB userMB;

	/** Campos do formulário (agência e categoria podem vir pré-preenchidos pela listagem de veículos). */
	private Long agencyId;
	private VehicleCategory category;
	private LocalDate pickupDate;
	private LocalDate returnDate;

	private List<Agency> agenciesList;
	private List<AvailabilityInterest> myInterests;

	/** Mensagens exibidas após o cadastro (sucesso ou erro de regra de negócio). */
	private String successMessage;
	private String errorMessage;

	@PostConstruct
	public void init() {
		agenciesList = iAgency.listAll();
		if (agenciesList == null) agenciesList = new ArrayList<>();
		loadMyInterests();
	}

	/**
	 * Cadastra o interesse do usuário logado.
	 *
	 * @return Redireciona ao login se a sessão expirou; senão permanece na página
	 */
	public String subscribe() {
		User user = userMB.getLoggedUser();
		if (user == null) return "login?faces-redirect=true";

		Agency agency = new Agency();
		agency.setId(agencyId);

		try {
			AvailabilityInterest saved = iInterest.create(new AvailabilityInterest(user, agency, category, pickupDate, returnDate));
			successMessage = String.format("Pronto! Você será avisado quando um(a) %s ficar disponível na agência %s.",
					saved.getCategory().getCategory(), saved.getAgency().getName());
			agencyId = null;
			category = null;
			pickupDate = null;
			returnDate = null;
			loadMyInterests();
		} catch (BusinessException e) {
			errorMessage = e.getMessage();
		}
		return null;
	}

	private void loadMyInterests() {
		myInterests = new ArrayList<>();
		User user = userMB.getLoggedUser();
		if (user == null) return;
		try {
			myInterests = iInterest.listByUser(user.getId());
		} catch (BusinessException e) {
			myInterests = new ArrayList<>();
		}
	}

	/** Data de hoje (yyyy-MM-dd), usada como mínimo nos campos de data. */
	public String getToday() {
		return LocalDate.now().toString();
	}

	public VehicleCategory[] getCategories() {
		return VehicleCategory.values();
	}

	public Long getAgencyId() {
		return agencyId;
	}

	public void setAgencyId(Long agencyId) {
		this.agencyId = agencyId;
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

	public LocalDate getReturnDate() {
		return returnDate;
	}

	public void setReturnDate(LocalDate returnDate) {
		this.returnDate = returnDate;
	}

	public List<Agency> getAgenciesList() {
		return agenciesList;
	}

	public List<AvailabilityInterest> getMyInterests() {
		return myInterests;
	}

	public String getSuccessMessage() {
		return successMessage;
	}

	public String getErrorMessage() {
		return errorMessage;
	}
}
