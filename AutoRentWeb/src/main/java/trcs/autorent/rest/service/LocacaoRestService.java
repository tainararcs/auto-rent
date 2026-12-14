package trcs.autorent.rest.service;

import java.util.List;

import jakarta.ejb.EJB;
import jakarta.enterprise.context.ApplicationScoped;
import trcs.autorent.dto.RentalDTO;
import trcs.autorent.dto.RentalRequestDTO;
import trcs.autorent.exception.BusinessException;
import trcs.autorent.exception.BusinessException.Type;
import trcs.autorent.model.Rental;
import trcs.autorent.mapper.RentalMapper;
import trcs.autorent.sessionbean.IRental;

/**
 * Camada de serviço REST para locações: delega ao EJB {@link IRental}, onde estão as regras
 * de negócio (disponibilidade, retirada/devolução únicas, transferência de agência) e
 * converte o resultado em DTO.
 */
@ApplicationScoped
public class LocacaoRestService {

	@EJB
	private IRental iRental;

	public RentalDTO registrar(RentalRequestDTO dto) throws BusinessException {
		return RentalMapper.toDTO(iRental.create(RentalMapper.toEntity(dto)));
	}

	public RentalDTO buscar(Long id) throws BusinessException {
		Rental rental = iRental.findById(id);
		if (rental == null) throw new BusinessException(Type.NOT_FOUND, "Locação " + id + " não encontrada");

		return RentalMapper.toDTO(rental);
	}

	public List<RentalDTO> listarPorCliente(Long clienteId) throws BusinessException {
		return iRental.getRentalsByUser(clienteId).stream().map(RentalMapper::toDTO).toList();
	}

	public RentalDTO registrarRetirada(Long id) throws BusinessException {
		return RentalMapper.toDTO(iRental.registerPickup(id));
	}

	/**
	 * Registra a devolução. Sem agência informada, usa a agência de devolução prevista na locação.
	 */
	public RentalDTO registrarDevolucao(Long id, Long agenciaDevolucaoId) throws BusinessException {
		return RentalMapper.toDTO(iRental.registerReturn(id, agenciaDevolucaoId));
	}

	/**
	 * Dispara a verificação de atrasos no EJB, que publica as notificações na fila.
	 *
	 * @return Quantidade de notificações de atraso publicadas
	 */
	public int verificarAtrasos() {
		return iRental.checkOverdueRentals();
	}
}
