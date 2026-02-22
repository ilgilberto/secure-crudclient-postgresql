/*
package info.mandarini.RestDocker.client;

import java.io.IOException;
import java.util.List;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import info.mandarini.RestDocker.entities.Anagrafe;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class AnagClientOld {

  private final OkHttpClient client;
  private final String baseUrl;

  public AnagClientOld(String baseUrl) {
    this.client = new OkHttpClient();
    this.baseUrl = baseUrl;
  }

  public String inserisci(Anagrafe a) throws IOException {
	  return inserisci(a.getId(),a.getNome(),a.getEmail());
  }
  public String inserisci(String nome, String email) throws IOException {
	return inserisci(null,nome,email);
  }
  public String inserisci(Long id,String nome, String email) throws IOException {
    MediaType mediaType = MediaType.get("application/json; charset=utf-8");

    // JSON semplice (qui assumo nome/email senza caratteri strani; se vuoi robustezza: usa Jackson)
    String json = "{"
        + (id != null ? "\"id\":" + id + "," : "")
        + "\"nome\":\"" + escapeJson(nome) + "\","
        + "\"email\":\"" + escapeJson(email) + "\""
        + "}";

    System.out.println("-- INSERT REQUEST\n"+json);
    RequestBody body = RequestBody.create(json, mediaType);

    Request request = new Request.Builder()
        .url(baseUrl + "/api/anag")
        .post(body)
        .build();

    try (Response response = client.newCall(request).execute()) {
      String respBody = response.body() != null ? response.body().string() : "";
      if (!response.isSuccessful()) {
        throw new IOException("HTTP " + response.code() + " - " + respBody);
      }
      return respBody;
    }
  }
  
  public Anagrafe getByEmail(String email) throws Exception {

	  OkHttpClient client = new OkHttpClient();

	  HttpUrl myurl = HttpUrl.parse(this.baseUrl+"/api/anag")
			  .newBuilder() 
			  .addQueryParameter("email", email)
			  .build();

	  Request request = new Request.Builder()
			  .url(myurl)
			  .get()   // <-- GET senza body
			  .build();

	  Response response = client.newCall(request).execute();
	  String json = response.body().string();
	  System.out.println("EMAIL:"+email +" \n"+json);
	  if (json != null && !json.trim().equals("")) {
		  // Jackson ObjectMapper 
		  ObjectMapper mapper = getMapper();

		  Anagrafe anagrafe = mapper.readValue(json, new TypeReference<Anagrafe>() {});
		  return anagrafe;}
	  else {
		  return null;
	  }
  }

  
  
  public List<Anagrafe> getAll() throws Exception {
		OkHttpClient client = new OkHttpClient();

		Request request = new Request.Builder()
		        .url(this.baseUrl+"/api/anag")
		        .get()   // <-- GET senza body
		        .build();

		Response response = client.newCall(request).execute();
		String json = response.body().string();
		
		// Jackson ObjectMapper 
		ObjectMapper mapper = getMapper();
		//List<Map<String,Object>> list = mapper.readValue(json, new TypeReference<List<Map<String, Object>>>() {});
      //list.forEach(x -> {x.keySet().forEach(y -> {System.out.println(y+"="+x.get(y));});System.out.println("-----");});
	
		List<Anagrafe> list = mapper.readValue(json, new TypeReference<List<Anagrafe>>() {});
      return list;
	}

  private ObjectMapper getMapper() {
	ObjectMapper mapper = new ObjectMapper(); 
	mapper.registerModule(new JavaTimeModule()); 
	mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
	return mapper;
  }

 

  private static String escapeJson(String s) {
    if (s == null) return "";
    return s.replace("\\", "\\\\").replace("\"", "\\\"");
  }
}
*/
