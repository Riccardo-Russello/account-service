package it.russello.contocorrente.adapter.client;

import it.russello.contocorrente.adapter.model.TransactionResponse;
import it.russello.contocorrente.domain.port.out.AccountTransactionChecker;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;

import java.util.List;

@Component
@RequiredArgsConstructor
public class TransactionClient implements AccountTransactionChecker {
    private final JwtAuthenticatedHttpClient remoteHttpClient;

    @Value("${clients.transaction.base-url}")
    private String transactionBaseUrl;

    @Override
    public boolean hasTransactions(Long id) {
        try {
            List<TransactionResponse> transaction = remoteHttpClient.getRemoteBody(
                    transactionBaseUrl + "/api/account/{id}/transaction", new ParameterizedTypeReference<List<TransactionResponse>>() {
                    }, id);
            return !transaction.isEmpty();
        } catch (HttpClientErrorException.NotFound ex) {
            throw remoteHttpClient.upstreamUnavailable();
        }
    }
}
