package cl.duoc.backend.service;

import cl.duoc.backend.exception.ApiError;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.*;

/** Resuelve la mascota mediante la sesión del dueño, nunca por datos del formulario. */
@Service
public class OwnedPetClient {
    private final RestClient client;

    public OwnedPetClient(@Value("${hp.clinic-url}") String url) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(4000);
        client = RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }

    public Map<String, Object> find(int id, int owner, String authorization) {
        try {
            var pet = client.get().uri("/api/v1/clinica/mascotas/{id}", id)
                .header("Authorization", authorization).retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {});
            if (pet == null || !(pet.get("id") instanceof Number petId) || petId.intValue() != id
                || !(pet.get("duenoId") instanceof Number ownerId) || ownerId.intValue() != owner) {
                throw ApiError.missing("Mascota no encontrada");
            }
            return pet;
        } catch (RestClientResponseException e) {
            int status = e.getStatusCode().value();
            if (status == 404) throw ApiError.missing("Mascota no encontrada");
            if (status == 401) throw new ApiError(401, "Sesión inválida");
            if (status == 403) throw ApiError.forbidden("No puedes reservar para esta mascota");
            throw new ApiError(503, "No se pudo comprobar tu mascota. Intenta nuevamente.");
        } catch (RestClientException e) {
            throw new ApiError(503, "No se pudo comprobar tu mascota. Intenta nuevamente.");
        }
    }
}
