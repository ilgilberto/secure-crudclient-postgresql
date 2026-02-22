package info.mandarini.RestDocker.client;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import info.mandarini.RestDocker.entities.Anagrafe;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.datatype.jsr310.JavaTimeModule;

public class AnagClient {

  private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

  private final OkHttpClient client;
  private final String baseUrl;

  // Segreto (passphrase) condiviso col server
  private final String passphrase;

  // TTL del messaggio (ms)
  private final long ttlMillis = 60_000;

  public AnagClient(String baseUrl, String passphrase) {
    this.client = new OkHttpClient();
    this.baseUrl = baseUrl;
    this.passphrase = passphrase;
  }

  // =========================
  // CHIAMATA "SECURE" (POST)
  // =========================
  public Anagrafe saveSecure(Long id, String nome, String email) throws IOException {
	    final String path = "/api/secure/anag";
	    final String method = "POST";

	    ObjectMapper mapper = getMapper();

	    // 1) data JSON
	    ObjectNode data = mapper.createObjectNode();
	    if (id != null) data.put("id", id);
	    data.put("nome", nome);
	    data.put("email", email);

	    // 2) envelope JSON
	    long now = Instant.now().toEpochMilli();
	    long exp = now + ttlMillis;

	    ObjectNode env = mapper.createObjectNode();
	    env.put("v", 1);
	    env.put("iat", now);
	    env.put("exp", exp);
	    env.put("nonce", UUID.randomUUID().toString());
	    env.put("method", method);
	    env.put("path", path);
	    env.set("data", data);

	    // 3) cifra envelope -> Base64
	    String encryptedPayload = StringCrypto.encryptToBase64(mapper.writeValueAsString(env), passphrase);

	    // 4) outer JSON
	    ObjectNode outer = mapper.createObjectNode();
	    outer.put("v", 1);
	    outer.put("payload", encryptedPayload);

	    String outerJson = mapper.writeValueAsString(outer);

	    RequestBody body = RequestBody.create(outerJson, JSON);
	    Request request = new Request.Builder()
	            .url(baseUrl + path)
	            .post(body)
	            .build();

	    try (Response response = client.newCall(request).execute()) {
	        String respBody = response.body() != null ? response.body().string() : "";
	        if (!response.isSuccessful()) {
	            throw new IOException("HTTP " + response.code() + " - " + respBody);
	        }
	        if (respBody == null || respBody.isBlank()) return null;

	        // 5) Se risposta cifrata: {"v":1,"payload":"..."} -> decifra -> JSON chiaro
	        try {
	            var node = mapper.readTree(respBody);
	            if (node != null && node.hasNonNull("payload")) {
	                String clearJson = StringCrypto.decryptFromBase64(node.get("payload").asText(), passphrase);
	                if (clearJson == null || clearJson.isBlank() || "null".equals(clearJson)) return null;
	                return mapper.readValue(clearJson, Anagrafe.class);
	            }
	        } catch (Exception ignore) {
	            // se non è outer JSON valido, proviamo come JSON in chiaro
	        }

	        // 6) Fallback: risposta in chiaro
	        return mapper.readValue(respBody, Anagrafe.class);
	    }
	}
  
  // Overload comodo
  public Anagrafe saveSecure(Anagrafe a) throws IOException {
    return saveSecure(a.getId(), a.getNome(), a.getEmail());
  }

  public void deleteSecure(long id) throws Exception {

	  final String path = "/api/secure/anag/delete";
	  final String method = "POST";

	  ObjectMapper mapper = getMapper();

	  // 1) data JSON: {"id":123}
	  var data = mapper.createObjectNode();
	  data.put("id", id);

	  // 2) envelope
	  long now = java.time.Instant.now().toEpochMilli();
	  long exp = now + 60_000; // TTL 60s

	  var env = mapper.createObjectNode();
	  env.put("v", 1);
	  env.put("iat", now);
	  env.put("exp", exp);
	  env.put("nonce", java.util.UUID.randomUUID().toString());
	  env.put("method", method);
	  env.put("path", path);
	  env.set("data", data);

	  // 3) cifra envelope -> payload Base64
	  String payload = StringCrypto.encryptToBase64(mapper.writeValueAsString(env), passphrase);

	  // 4) outer JSON: {"v":1,"payload":"..."}
	  var outer = mapper.createObjectNode();
	  outer.put("v", 1);
	  outer.put("payload", payload);

	  String outerJson = mapper.writeValueAsString(outer);

	  Request request = new Request.Builder()
	      .url(baseUrl + path)
	      .post(RequestBody.create(outerJson, MediaType.get("application/json; charset=utf-8")))
	      .build();

	  try (Response response = client.newCall(request).execute()) {
	    String respBody = response.body() != null ? response.body().string() : "";

	    // Atteso: 204 No Content (o 200 OK, dipende da come implementi)
	    if (response.code() == 204) return;

	    if (!response.isSuccessful()) {
	      throw new IOException("HTTP " + response.code() + " - " + respBody);
	    }

	  }
	}

  // =========================
  // CHIAMATE GET RESE POST PER SICUREZZA
  // =========================

  public Anagrafe getByEmailSecure(String email) throws Exception {

	  final String path = "/api/secure/anag/by-email";
	  final String method = "POST";

	  // 1) data JSON (parametri query)
	  ObjectMapper mapper = getMapper();
	  var data = mapper.createObjectNode();
	  data.put("email", email);

	  // 2) envelope
	  long now = java.time.Instant.now().toEpochMilli();
	  long exp = now + 60_000; // TTL 60s

	  var env = mapper.createObjectNode();
	  env.put("v", 1);
	  env.put("iat", now);
	  env.put("exp", exp);
	  env.put("nonce", java.util.UUID.randomUUID().toString());
	  env.put("method", method);
	  env.put("path", path);
	  env.set("data", data);

	  // 3) cifra envelope -> payload Base64
	  String payload = StringCrypto.encryptToBase64(mapper.writeValueAsString(env), passphrase);

	  // 4) outer JSON
	  var outer = mapper.createObjectNode();
	  outer.put("v", 1);
	  outer.put("payload", payload);

	  String outerJson = mapper.writeValueAsString(outer);

	  Request request = new Request.Builder()
	      .url(baseUrl + path)
	      .post(RequestBody.create(outerJson, MediaType.get("application/json; charset=utf-8")))
	      .build();

	  try (Response response = client.newCall(request).execute()) {
	    String resp = response.body() != null ? response.body().string() : "";

	    if (!response.isSuccessful()) {
	      throw new IOException("HTTP " + response.code() + " - " + resp);
	    }
	    if (resp == null || resp.isBlank()) return null;

	    // 5) se il server cifra le risposte: resp è {"v":1,"payload":"..."}
	    // decifra e ottieni JSON chiaro dell'Anagrafe
	    var node = mapper.readTree(resp);
	    if (node.hasNonNull("payload")) {
	      String clearJson = StringCrypto.decryptFromBase64(node.get("payload").asText(), passphrase);
	      if (clearJson == null || clearJson.isBlank() || "null".equals(clearJson)) return null;
	      return mapper.readValue(clearJson, new TypeReference<Anagrafe>() {});
	    }

	    // 6) fallback (se il server NON cifra ancora le risposte)
	    return mapper.readValue(resp, new TypeReference<Anagrafe>() {});
	  }
	}
  
  public Anagrafe getByIdSecure(long id) throws Exception {

	  final String path = "/api/secure/anag/by-id";
	  final String method = "POST";

	  // 1) data JSON (parametri query)
	  ObjectMapper mapper = getMapper();
	  var data = mapper.createObjectNode();
	  data.put("id", id);

	  // 2) envelope
	  long now = java.time.Instant.now().toEpochMilli();
	  long exp = now + 60_000; // TTL 60s

	  var env = mapper.createObjectNode();
	  env.put("v", 1);
	  env.put("iat", now);
	  env.put("exp", exp);
	  env.put("nonce", java.util.UUID.randomUUID().toString());
	  env.put("method", method);
	  env.put("path", path);
	  env.set("data", data);

	  // 3) cifra envelope -> payload Base64
	  String payload = StringCrypto.encryptToBase64(mapper.writeValueAsString(env), passphrase);

	  // 4) outer JSON
	  var outer = mapper.createObjectNode();
	  outer.put("v", 1);
	  outer.put("payload", payload);

	  String outerJson = mapper.writeValueAsString(outer);

	  Request request = new Request.Builder()
	      .url(baseUrl + path)
	      .post(RequestBody.create(outerJson, MediaType.get("application/json; charset=utf-8")))
	      .build();

	  try (Response response = client.newCall(request).execute()) {
	    String resp = response.body() != null ? response.body().string() : "";

	    if (!response.isSuccessful()) {
	      throw new IOException("HTTP " + response.code() + " - " + resp);
	    }
	    if (resp == null || resp.isBlank()) return null;

	    // 5) se il server cifra le risposte: resp è {"v":1,"payload":"..."}
	    // decifra e ottieni JSON chiaro dell'Anagrafe
	    var node = mapper.readTree(resp);
	    if (node.hasNonNull("payload")) {
	      String clearJson = StringCrypto.decryptFromBase64(node.get("payload").asText(), passphrase);
	      if (clearJson == null || clearJson.isBlank() || "null".equals(clearJson)) return null;
	      return mapper.readValue(clearJson, new TypeReference<Anagrafe>() {});
	    }

	    // 6) fallback (se il server NON cifra ancora le risposte)
	    return mapper.readValue(resp, new TypeReference<Anagrafe>() {});
	  }
	}

  public List<Anagrafe> getAllSecure() throws Exception {

	  final String path = "/api/secure/anag/list";
	  final String method = "POST";

	  ObjectMapper mapper = getMapper();

	  // 1) data (nessun parametro -> {})
	  var data = mapper.createObjectNode();

	  // 2) envelope
	  long now = java.time.Instant.now().toEpochMilli();
	  long exp = now + 60_000; // TTL 60s

	  var env = mapper.createObjectNode();
	  env.put("v", 1);
	  env.put("iat", now);
	  env.put("exp", exp);
	  env.put("nonce", java.util.UUID.randomUUID().toString());
	  env.put("method", method);
	  env.put("path", path);
	  env.set("data", data);

	  // 3) cifra envelope -> payload Base64
	  String payload = StringCrypto.encryptToBase64(mapper.writeValueAsString(env), passphrase);

	  // 4) outer JSON
	  var outer = mapper.createObjectNode();
	  outer.put("v", 1);
	  outer.put("payload", payload);

	  String outerJson = mapper.writeValueAsString(outer);

	  Request request = new Request.Builder()
	      .url(baseUrl + path)
	      .post(RequestBody.create(outerJson, MediaType.get("application/json; charset=utf-8")))
	      .build();

	  try (Response response = client.newCall(request).execute()) {
	    String resp = response.body() != null ? response.body().string() : "";
	    if (!response.isSuccessful()) throw new IOException("HTTP " + response.code() + " - " + resp);
	    if (resp == null || resp.isBlank()) return java.util.List.of();

	    // 5) se il server cifra le risposte: resp = {"v":1,"payload":"..."}
	    var node = mapper.readTree(resp);
	    if (node.hasNonNull("payload")) {
	      String clearJson = StringCrypto.decryptFromBase64(node.get("payload").asText(), passphrase);
	      if (clearJson == null || clearJson.isBlank() || "null".equals(clearJson)) return java.util.List.of();
	      return mapper.readValue(clearJson, new TypeReference<List<Anagrafe>>() {});
	    }

	    // 6) fallback: se il server NON cifra ancora le risposte
	    return mapper.readValue(resp, new TypeReference<List<Anagrafe>>() {});
	  }
	}

  private ObjectMapper getMapper() {
	  ObjectMapper mapper = JsonMapper.builder()
			    .disable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS)
			    .build();
    return mapper;
  }
}