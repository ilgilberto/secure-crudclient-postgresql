package info.mandarini.RestDocker.entities;




import java.time.LocalDateTime;


public class Anagrafe {


	private Long id;

	
	private String nome;

	
	private String email;
    
	
	private LocalDateTime timestamp = LocalDateTime.now();

	// getter/setter
	public Long getId() { return id; }
	public void setId(Long id) { this.id = id; }

	public String getNome() { return nome != null ? nome.trim() : ""; }
	public void setNome(String nome) { this.nome = nome; }

	public String getEmail() { return email != null ? email.trim(): ""; }
	public void setEmail(String email) { this.email = email; }

	public LocalDateTime getTimestamp() { return timestamp; }
	public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
	@Override
	public String toString() {
		return "Anagrafe [id=" + id + ", nome=" + getNome() + ", email=" + getEmail() + ", timestamp=" + timestamp + "]";
	}

    

}
