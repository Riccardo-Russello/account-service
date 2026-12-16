package it.russello.contocorrente.adapter.client;

import it.russello.contocorrente.adapter.model.PersonResponse;
import it.russello.contocorrente.domain.port.out.PersonExistenceChecker;
import it.russello.contocorrente.adapter.security.JwtAccountAccessProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;


@Component
@RequiredArgsConstructor
public class UserClient implements PersonExistenceChecker {
    private final JwtAuthenticatedHttpClient remoteHttpClient;
    private final JwtAccountAccessProvider accountSecurity;

    @Value("${clients.user.base-url}")
    private String userBaseUrl;

    @Override
    public boolean personExists(Long id) {
        try {
            PersonResponse person = accountSecurity.isAdmin()
                    ? remoteHttpClient.getRemoteBody(userBaseUrl + "/api/person/{id}", PersonResponse.class, id)
                    : remoteHttpClient.getRemoteBody(userBaseUrl + "/api/person/my_profile", PersonResponse.class);
            if (person.id() == null) {
                throw remoteHttpClient.upstreamUnavailable();
            }
            return id.equals(person.id());
        } catch (HttpClientErrorException.NotFound ex) {
            return false;
        }
    }
}
