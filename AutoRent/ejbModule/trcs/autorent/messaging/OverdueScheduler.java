package trcs.autorent.messaging;

import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.ejb.EJB;
import jakarta.ejb.Schedule;
import jakarta.ejb.Singleton;
import trcs.autorent.sessionbean.IRental;

/**
 * Dispara periodicamente a verificação de locações em atraso (EJB Timer).
 * A mesma verificação também pode ser feita sob demanda por
 * {@code POST /api/locacoes/atrasos/verificacao}.
 */
@Singleton
public class OverdueScheduler {

	private static final Logger LOG = Logger.getLogger(OverdueScheduler.class.getName());

	@EJB
	private IRental iRental;

	/** Executa a cada hora, no minuto zero. Não persistente: não acumula execuções perdidas. */
	@Schedule(hour = "*", minute = "0", persistent = false)
	public void checkOverdueRentals() {
		try {
			int published = iRental.checkOverdueRentals();
			if (published > 0) LOG.info(() -> "[MESSAGING] Scheduled check: " + published + " overdue rental(s) notified");
		} catch (RuntimeException e) {
			LOG.log(Level.WARNING, "[MESSAGING] Scheduled overdue check failed", e);
		}
	}
}
