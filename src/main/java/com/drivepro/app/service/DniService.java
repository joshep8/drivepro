package com.drivepro.app.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.http.*;

import java.util.Map;

/**
 * Consulta de DNI peruano usando gerware.one (sin token, acceso libre).
 * URL: https://gerware.one/api/consulta-doc/dni/{dni}
 *
 * Respuesta esperada:
 * {
 *   "success": true,
 *   "data": {
 *     "nombres": "JOSHEP RUBEN",
 *     "apellido_paterno": "PEREZ",
 *     "apellido_materno": "GARCIA",
 *     "numero_documento": "71880327"
 *   }
 * }
 */
@Service
public class DniService {

    private static final Logger log = LoggerFactory.getLogger(DniService.class);
    private static final String API_URL = "https://gerware.one/api/consulta-doc/dni/";

    private final RestTemplate restTemplate = new RestTemplate();

    /**
     * Consulta el DNI y devuelve:
     *   success, nombres, apellidos, apellido_paterno, apellido_materno, dni
     * O en error:
     *   success=false, error=mensaje
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> consultar(String dni) {
        // Validar formato
        if (dni == null || !dni.matches("^\\d{8}$")) {
            return Map.of("success", false, "error", "DNI debe tener 8 dígitos numéricos");
        }

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("Accept", "application/json");
            HttpEntity<Void> entity = new HttpEntity<>(headers);

            ResponseEntity<Map> response = restTemplate.exchange(
                API_URL + dni,
                HttpMethod.GET,
                entity,
                Map.class
            );

            Map<String, Object> body = response.getBody();
            if (body == null) {
                return Map.of("success", false, "error", "Respuesta vacía del servicio DNI");
            }

            // La respuesta viene en body.data
            boolean success = Boolean.TRUE.equals(body.get("success"));
            if (!success || body.get("data") == null) {
                return Map.of("success", false, "error", "DNI no encontrado");
            }

            Map<String, Object> data = (Map<String, Object>) body.get("data");

            String nombres        = clean(data.get("nombres"));
            String apellidoPat    = clean(data.get("apellido_paterno"));
            String apellidoMat    = clean(data.get("apellido_materno"));
            String numeroDoc      = clean(data.getOrDefault("numero_documento", dni));
            String apellidos      = (apellidoPat + " " + apellidoMat).trim();

            log.info("DNI {} → {} {}", dni, nombres, apellidos);

            return Map.of(
                "success",          true,
                "dni",              numeroDoc,
                "nombres",          nombres,
                "apellidos",        apellidos,
                "apellido_paterno", apellidoPat,
                "apellido_materno", apellidoMat
            );

        } catch (HttpClientErrorException.NotFound e) {
            return Map.of("success", false, "error", "DNI no encontrado en el registro");
        } catch (Exception e) {
            log.error("Error consultando DNI {}: {}", dni, e.getMessage());
            return Map.of("success", false, "error", "Error al consultar el DNI. Ingresa los datos manualmente.");
        }
    }

    private String clean(Object val) {
        return val == null ? "" : val.toString().trim();
    }
}
