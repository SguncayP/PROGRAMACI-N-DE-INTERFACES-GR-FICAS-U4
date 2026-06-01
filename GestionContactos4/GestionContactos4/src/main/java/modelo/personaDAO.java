package modelo;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class personaDAO {

    private File carpeta;
    private File archivoCSV;
    private File archivoJSON;
    private persona persona;

    public personaDAO(persona persona) {
        this.persona = persona;
        carpeta = new File("c:/gestionContactos");
        prepararArchivos();
    }

    private void prepararArchivos() {
        if (!carpeta.exists()) {
            carpeta.mkdir();
        }

        archivoCSV = new File(carpeta.getAbsolutePath(), "datosContactos.csv");
        archivoJSON = new File(carpeta.getAbsolutePath(), "datosContactos.json");

        if (!archivoCSV.exists()) {
            try {
                archivoCSV.createNewFile();
                escribirCSV("NOMBRE;TELEFONO;EMAIL;CATEGORIA;FAVORITO");
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        if (!archivoJSON.exists()) {
            try {
                archivoJSON.createNewFile();
                guardarContactosJSON(new ArrayList<>());
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private synchronized void escribirCSV(String texto) {
        try (FileWriter fw = new FileWriter(archivoCSV.getAbsolutePath(), true);
             BufferedWriter bw = new BufferedWriter(fw)) {

            bw.write(texto);
            bw.newLine();

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public synchronized boolean escribirArchivo() {
        escribirCSV(persona.datosContacto());
        return true;
    }

    public synchronized List<persona> leerArchivo() throws IOException {
        List<persona> personas = new ArrayList<>();

        if (!archivoCSV.exists()) {
            return personas;
        }

        try (BufferedReader br = new BufferedReader(new FileReader(archivoCSV.getAbsolutePath()))) {
            String linea;
            boolean esPrimeraLinea = true;

            while ((linea = br.readLine()) != null) {
                if (esPrimeraLinea) {
                    esPrimeraLinea = false;
                    continue;
                }

                if (!linea.trim().isEmpty()) {
                    String[] datos = linea.split(";");

                    if (datos.length >= 5) {
                        persona p = new persona();

                        p.setNombre(datos[0]);
                        p.setTelefono(datos[1]);
                        p.setEmail(datos[2]);
                        p.setCategoria(datos[3]);
                        p.setFavorito(Boolean.parseBoolean(datos[4]));

                        personas.add(p);
                    }
                }
            }
        }

        return personas;
    }

    public synchronized void actualizarContactos(List<persona> listaPersonas) throws IOException {
        try (BufferedWriter bw = new BufferedWriter(
                new FileWriter(archivoCSV.getAbsolutePath(), false)
        )) {

            bw.write("NOMBRE;TELEFONO;EMAIL;CATEGORIA;FAVORITO");
            bw.newLine();

            for (persona p : listaPersonas) {
                bw.write(p.datosContacto());
                bw.newLine();
            }
        }
    }

    public synchronized void guardarContactosJSON(List<persona> listaPersonas) throws IOException {
        Gson gson = new GsonBuilder()
                .setPrettyPrinting()
                .create();

        try (Writer writer = new OutputStreamWriter(
                new FileOutputStream(archivoJSON),
                StandardCharsets.UTF_8
        )) {
            gson.toJson(listaPersonas, writer);
        }
    }

    public synchronized List<persona> cargarContactosJSON() throws IOException {
        if (!archivoJSON.exists() || archivoJSON.length() == 0) {
            return new ArrayList<>();
        }

        Gson gson = new Gson();
        Type tipoLista = new TypeToken<List<persona>>() {}.getType();

        try (Reader reader = new InputStreamReader(
                new FileInputStream(archivoJSON),
                StandardCharsets.UTF_8
        )) {
            List<persona> contactos = gson.fromJson(reader, tipoLista);
            return contactos != null ? contactos : new ArrayList<>();
        }
    }

    public synchronized void guardarContactosJSONEnArchivo(File archivoDestino, List<persona> listaPersonas) throws IOException {
        Gson gson = new GsonBuilder()
                .setPrettyPrinting()
                .create();

        try (Writer writer = new OutputStreamWriter(
                new FileOutputStream(archivoDestino),
                StandardCharsets.UTF_8
        )) {
            gson.toJson(listaPersonas, writer);
        }
    }

    public synchronized List<persona> cargarContactosJSONDesdeArchivo(File archivoOrigen) throws IOException {
        Gson gson = new Gson();
        Type tipoLista = new TypeToken<List<persona>>() {}.getType();

        try (Reader reader = new InputStreamReader(
                new FileInputStream(archivoOrigen),
                StandardCharsets.UTF_8
        )) {
            List<persona> contactos = gson.fromJson(reader, tipoLista);
            return contactos != null ? contactos : new ArrayList<>();
        }
    }
}