package info.mandarini.RestDocker.client;

public class ClientBuilder {

	private static AnagClient client; 
	private static AnagClient local;
	
	private static final String PF = "ABC";
	
	private ClientBuilder() {
			super();
	}
	
	public static AnagClient getInstance() {
		
		if (client == null) {
		   client = new AnagClient(URL_SERVIZICREATIVI,PF);}
		
		return client;
	}
	
	public static AnagClient getLocaleInstance() {
		
		if (local == null) {
		   local = new AnagClient(URL_LOCAL,PF);}
		
		return local;
	}
	
	public final static String URL_SERVIZICREATIVI = "http://194.182.90.233:5050";
	public final static String URL_LOCAL = "http://localhost:5050";
}
