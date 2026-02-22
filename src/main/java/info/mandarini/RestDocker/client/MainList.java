package info.mandarini.RestDocker.client;

public class MainList {
	public static void main(String []args) throws Exception{
		
		AnagClient client = new AnagClient("http://localhost:5050","ABC");
		//System.out.println(client.getByIdSecure(5L));
	    //System.out.println(client.getByEmailSecure("carla@ilgilberto.it"));
		//client.getAllSecure().stream().forEach(System.out::println);
		client.deleteSecure(6);
	}



}
