package com.lendledger.service.fastapi;

import com.lendledger.dto.fastapi.DashboardRequest;
import com.lendledger.dto.fastapi.SettleUpRequest;
import com.lendledger.dto.group.SettleUpResponse;
import com.lendledger.dto.stats.DashboardResponse;
import com.lendledger.exception.BusinessRuleException;
import com.lendledger.exception.ExternalServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Talks to the small Python (FastAPI + pandas) service.
 * <p>
 * Only the Java backend calls it - the browser never does. The Java side keeps all the
 * security (login, "is this your group?") and sends the Python side just the numbers.
 * Each request carries the shared secret in the {@code X-Internal-Key} header.
 * <p>
 * If the Python service is not running we throw {@link ExternalServiceException} (503)
 * with a clear message; everything else in LendLedger keeps working.
 */
@Component
public class FastApiClient {

    private static final Logger log = LoggerFactory.getLogger(FastApiClient.class);
    static final String KEY_HEADER = "X-Internal-Key";

    private final RestClient restClient;

    public FastApiClient(RestClient.Builder builder,
                         @Value("${app.fastapi.base-url}") String baseUrl,
                         @Value("${app.fastapi.api-key}") String apiKey,
                         @Value("${app.fastapi.timeout-ms:5000}") int timeoutMs) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(timeoutMs);
        requestFactory.setReadTimeout(timeoutMs);

        this.restClient = builder
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .defaultHeader(KEY_HEADER, apiKey)
                .build();
    }

    /** Group balances + the fewest payments that settle everybody. */
    public SettleUpResponse settleUp(SettleUpRequest request) {
        return post("/settle-up", request, SettleUpResponse.class);
    }

    /** Statistics for the dashboard charts. */
    public DashboardResponse dashboard(DashboardRequest request) {
        return post("/stats/dashboard", request, DashboardResponse.class);
    }

    private <T> T post(String path, Object body, Class<T> responseType) {
        try {
            T result = restClient.post()
                    .uri(path)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(responseType);
            if (result == null) {
                throw new ExternalServiceException("The statistics service sent an empty answer");
            }
            return result;
        } catch (ResourceAccessException e) {
            // connection refused / timeout -> the service is not running
            log.warn("FastAPI service not reachable at {}: {}", path, e.getMessage());
            throw new ExternalServiceException(
                    "The statistics service is not running. Start lendledger-fastapi and try again.");
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().isSameCodeAs(HttpStatus.UNPROCESSABLE_ENTITY)) {
                // the data did not pass the Python checks
                log.warn("FastAPI rejected {}: {}", path, e.getResponseBodyAsString());
                throw new BusinessRuleException("The statistics service could not process this data");
            }
            log.warn("FastAPI error {} at {}: {}", e.getStatusCode(), path, e.getResponseBodyAsString());
            throw new ExternalServiceException("The statistics service answered with an error ("
                    + e.getStatusCode().value() + ")");
        } catch (RestClientException e) {
            log.warn("FastAPI call {} failed: {}", path, e.getMessage());
            throw new ExternalServiceException("The statistics service could not be used: " + e.getMessage());
        }
    }
}
