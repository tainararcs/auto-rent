package trcs.autorent.event;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Mensagem {@code LOCACAO_EM_ATRASO}: contrato entre o produtor e o consumidor de notificações.
 *
 * <p>Contém os campos pedidos no enunciado (tipoEvento, usuarioId, locacaoId, veiculoId, placa,
 * dataPrevDevolucao, diasEmAtraso) mais os dados de contato do cliente e a data/hora do evento.
 * Os nomes dos campos seguem o enunciado, pois formam o JSON publicado na fila.</p>
 */
public record RentalOverdueMessage(
		String tipoEvento,
		Long usuarioId,
		Long locacaoId,
		Long veiculoId,
		String placa,
		LocalDate dataPrevDevolucao,
		Long diasEmAtraso,
		String nomeUsuario,
		String emailUsuario,
		LocalDateTime dataHora) implements Serializable {

	public static final String TYPE = "LOCACAO_EM_ATRASO";
}
