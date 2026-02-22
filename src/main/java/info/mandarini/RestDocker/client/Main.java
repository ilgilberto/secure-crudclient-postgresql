package info.mandarini.RestDocker.client;


import java.io.IOException;

import okhttp3.*;
public class Main {
	public static void main(String []args) throws IOException{
		OkHttpClient client = new OkHttpClient().newBuilder()
				.build();
		MediaType mediaType = MediaType.get("application/json; charset=utf-8");

		RequestBody body = RequestBody.create(
		    "{\n\"nome\":\"ericati\",\n\"email\":\"eridddca@a.it\"\n}",
		    mediaType
		);		Request request = new Request.Builder()
				.url("http://localhost:5050/api/anag")
				.method("POST", body)
				.addHeader("Content-Type", "application/json")
				.build();
		Response response = client.newCall(request).execute();
		System.out.println(response.body().string());
	}



}
