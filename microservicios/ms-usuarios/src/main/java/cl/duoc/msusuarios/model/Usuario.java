package cl.duoc.msusuarios.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Entidad JPA: cada objeto Usuario es una fila de la tabla "usuarios".
 * La contraseña se guarda cifrada con BCrypt, nunca en texto plano.
 */
@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String nombre;

    @Column(nullable = false, unique = true, length = 120)
    private String correo;

    @Column(nullable = false)
    private String clave; // hash BCrypt

    @Column(nullable = false, length = 20)
    private String rol; // CLIENTE, ADMINISTRADOR o TECNICO (ver clase Rol)

    // ---- Recuperación de contraseña (null = no hay una solicitud en curso) ----
    private String codigoRecuperacion;   // hash BCrypt del código de 6 dígitos

    private Long codigoVence;            // milisegundos

    private Integer codigoIntentos;      // intentos fallidos con el código vigente

    public Usuario() {
    }

    public Usuario(Long id, String nombre, String correo, String clave, String rol) {
        this.id = id;
        this.nombre = nombre;
        this.correo = correo;
        this.clave = clave;
        this.rol = rol;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getClave() { return clave; }
    public void setClave(String clave) { this.clave = clave; }
    public String getRol() { return rol; }
    public void setRol(String rol) { this.rol = rol; }
    public String getCodigoRecuperacion() { return codigoRecuperacion; }
    public void setCodigoRecuperacion(String codigoRecuperacion) { this.codigoRecuperacion = codigoRecuperacion; }
    public Long getCodigoVence() { return codigoVence; }
    public void setCodigoVence(Long codigoVence) { this.codigoVence = codigoVence; }
    public Integer getCodigoIntentos() { return codigoIntentos; }
    public void setCodigoIntentos(Integer codigoIntentos) { this.codigoIntentos = codigoIntentos; }
}
