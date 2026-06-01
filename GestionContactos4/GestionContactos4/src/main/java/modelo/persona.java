package modelo;

/**
 * Clase que representa la entidad Persona o Contacto dentro del sistema.
 * Esta clase se utiliza para almacenar los datos de cada contacto y también
 * para permitir la serialización y deserialización en formato JSON mediante Gson.
 */
public class persona {

    private String nombre;
    private String telefono;
    private String email;
    private String categoria;
    private boolean favorito;

    public persona() {
        this.nombre = "";
        this.telefono = "";
        this.email = "";
        this.categoria = "";
        this.favorito = false;
    }

    public persona(String nombre, String telefono, String email, String categoria, boolean favorito) {
        this.nombre = nombre;
        this.telefono = telefono;
        this.email = email;
        this.categoria = categoria;
        this.favorito = favorito;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public boolean isFavorito() {
        return favorito;
    }

    public void setFavorito(boolean favorito) {
        this.favorito = favorito;
    }

    public Object[] toArray() {
        return new Object[]{
                nombre,
                telefono,
                email,
                categoria,
                favorito ? "Sí" : "No"
        };
    }

    public String datosContacto() {
        return String.format("%s;%s;%s;%s;%s", nombre, telefono, email, categoria, favorito);
    }

    public String formatoLista() {
        return String.format("%-40s%-40s%-40s%-40s", nombre, telefono, email, categoria);
    }
}