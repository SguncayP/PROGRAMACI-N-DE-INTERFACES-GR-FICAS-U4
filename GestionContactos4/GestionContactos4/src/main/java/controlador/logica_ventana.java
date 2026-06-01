package controlador;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import modelo.persona;
import vista.ventana;

import java.awt.event.*;
import java.io.*;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import javax.swing.RowFilter;

public class logica_ventana {

    private final ventana vista;

    private final Object bloqueoTabla = new Object();
    private final Object bloqueoExportacion = new Object();

    public logica_ventana(ventana vista) {
        this.vista = vista;
        this.inicializarEventos();
        this.actualizarEstadisticas();
    }

    private void inicializarEventos() {
        this.vista.btn_add.addActionListener(e -> agregarContacto());
        this.vista.btn_modificar.addActionListener(e -> modificarContacto());
        this.vista.btn_eliminar.addActionListener(e -> eliminarContacto());
        this.vista.btn_exportar.addActionListener(e -> exportarCSV());

        // Nuevos botones JSON
        this.vista.btn_exportarJson.addActionListener(e -> exportarJSON());
        this.vista.btn_importarJson.addActionListener(e -> importarJSON());

        this.vista.txt_buscar.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                buscarContactoSegundoPlano();
            }
        });

        KeyAdapter atajoGuardar = new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_S) {
                    agregarContacto();
                }
            }
        };

        vista.txt_nombres.addKeyListener(atajoGuardar);
        vista.txt_telefono.addKeyListener(atajoGuardar);
        vista.txt_email.addKeyListener(atajoGuardar);

        this.vista.tbl_contactos.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int f = vista.tbl_contactos.getSelectedRow();

                if (f >= 0) {
                    int filaModelo = vista.tbl_contactos.convertRowIndexToModel(f);

                    vista.txt_nombres.setText(vista.modeloTabla.getValueAt(filaModelo, 0).toString());
                    vista.txt_telefono.setText(vista.modeloTabla.getValueAt(filaModelo, 1).toString());
                    vista.txt_email.setText(vista.modeloTabla.getValueAt(filaModelo, 2).toString());
                    vista.cmb_categoria.setSelectedItem(vista.modeloTabla.getValueAt(filaModelo, 3).toString());

                    String si = vista.bundle.getString("val_si");
                    vista.chb_favorito.setSelected(
                            vista.modeloTabla.getValueAt(filaModelo, 4).toString().equals(si)
                    );
                }
            }
        });

        this.vista.btn_es.addActionListener(e -> cambiarIdioma("es"));
        this.vista.btn_en.addActionListener(e -> cambiarIdioma("en"));
        this.vista.btn_zh.addActionListener(e -> cambiarIdioma("fr"));
    }

    private void agregarContacto() {
        if (!validar()) {
            return;
        }

        String nombre = vista.txt_nombres.getText().trim();
        String telefono = vista.txt_telefono.getText().trim();
        String email = vista.txt_email.getText().trim();
        Object categoria = vista.cmb_categoria.getSelectedItem();
        boolean favorito = vista.chb_favorito.isSelected();

        new Thread(() -> {
            boolean existe = false;

            synchronized (bloqueoTabla) {
                for (int i = 0; i < vista.modeloTabla.getRowCount(); i++) {
                    String telefonoTabla = vista.modeloTabla.getValueAt(i, 1).toString();

                    if (telefonoTabla.equals(telefono)) {
                        existe = true;
                        break;
                    }
                }
            }

            boolean contactoExiste = existe;

            SwingUtilities.invokeLater(() -> {
                if (contactoExiste) {
                    mostrarNotificacion(vista.bundle.getString("msg_contacto_duplicado"));
                } else {
                    Object[] fila = {
                            nombre,
                            telefono,
                            email,
                            categoria,
                            favorito ? vista.bundle.getString("val_si") : vista.bundle.getString("val_no")
                    };

                    synchronized (bloqueoTabla) {
                        vista.modeloTabla.addRow(fila);
                    }

                    actualizarEstadisticas();
                    limpiar();
                    mostrarNotificacion(vista.bundle.getString("msg_guardado"));
                }
            });

        }).start();
    }

    private void modificarContacto() {
        int f = vista.tbl_contactos.getSelectedRow();

        if (f >= 0 && validar()) {
            int filaModelo = vista.tbl_contactos.convertRowIndexToModel(f);

            synchronized (bloqueoTabla) {
                vista.modeloTabla.setValueAt(vista.txt_nombres.getText().trim(), filaModelo, 0);
                vista.modeloTabla.setValueAt(vista.txt_telefono.getText().trim(), filaModelo, 1);
                vista.modeloTabla.setValueAt(vista.txt_email.getText().trim(), filaModelo, 2);
                vista.modeloTabla.setValueAt(vista.cmb_categoria.getSelectedItem(), filaModelo, 3);

                String fav = vista.chb_favorito.isSelected()
                        ? vista.bundle.getString("val_si")
                        : vista.bundle.getString("val_no");

                vista.modeloTabla.setValueAt(fav, filaModelo, 4);
            }

            actualizarEstadisticas();
            limpiar();
            mostrarNotificacion(vista.bundle.getString("msg_modificado"));
        } else {
            mostrarNotificacion(vista.bundle.getString("msg_seleccione_modificar"));
        }
    }

    private void eliminarContacto() {
        int f = vista.tbl_contactos.getSelectedRow();

        if (f >= 0) {
            int confirm = JOptionPane.showConfirmDialog(
                    vista,
                    vista.bundle.getString("msg_confirm_eliminar")
            );

            if (confirm == JOptionPane.YES_OPTION) {
                int filaModelo = vista.tbl_contactos.convertRowIndexToModel(f);

                synchronized (bloqueoTabla) {
                    vista.modeloTabla.removeRow(filaModelo);
                }

                actualizarEstadisticas();
                limpiar();
                mostrarNotificacion(vista.bundle.getString("msg_contacto_eliminado"));
            }
        } else {
            mostrarNotificacion(vista.bundle.getString("msg_seleccione_eliminar"));
        }
    }

    private void buscarContactoSegundoPlano() {
        String texto = vista.txt_buscar.getText().trim();

        if (texto.equals(vista.bundle.getString("lbl_buscar"))) {
            texto = "";
        }

        String busqueda = texto;

        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() {
                try {
                    Thread.sleep(150);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return null;
            }

            @Override
            protected void done() {
                TableRowSorter<DefaultTableModel> sorter =
                        new TableRowSorter<>(vista.modeloTabla);

                vista.tbl_contactos.setRowSorter(sorter);

                if (busqueda.isEmpty()) {
                    sorter.setRowFilter(null);
                } else {
                    sorter.setRowFilter(RowFilter.regexFilter("(?i)" + busqueda));
                }
            }
        };

        worker.execute();
    }

    private void exportarCSV() {
        JFileChooser selector = new JFileChooser();

        if (selector.showSaveDialog(vista) == JFileChooser.APPROVE_OPTION) {
            File archivoSeleccionado = selector.getSelectedFile();

            new Thread(() -> {
                synchronized (bloqueoExportacion) {
                    try {
                        File archivo = archivoSeleccionado;

                        if (!archivo.getName().toLowerCase().endsWith(".csv")) {
                            archivo = new File(archivo.getAbsolutePath() + ".csv");
                        }

                        try (FileOutputStream fos = new FileOutputStream(archivo);
                             OutputStreamWriter osw = new OutputStreamWriter(fos, StandardCharsets.UTF_8);
                             BufferedWriter bw = new BufferedWriter(osw)) {

                            fos.write(0xEF);
                            fos.write(0xBB);
                            fos.write(0xBF);

                            int filas = vista.modeloTabla.getRowCount();
                            int columnas = vista.modeloTabla.getColumnCount();

                            for (int j = 0; j < columnas; j++) {
                                bw.write(vista.modeloTabla.getColumnName(j));
                                if (j < columnas - 1) {
                                    bw.write(",");
                                }
                            }
                            bw.newLine();

                            for (int i = 0; i < filas; i++) {
                                for (int j = 0; j < columnas; j++) {
                                    Object valor;

                                    synchronized (bloqueoTabla) {
                                        valor = vista.modeloTabla.getValueAt(i, j);
                                    }

                                    bw.write(valor != null ? valor.toString() : "");

                                    if (j < columnas - 1) {
                                        bw.write(",");
                                    }
                                }

                                bw.newLine();

                                int progreso = filas == 0
                                        ? 100
                                        : (int) (((double) (i + 1) / filas) * 100);

                                SwingUtilities.invokeLater(() -> vista.progressBar.setValue(progreso));
                            }
                        }

                        SwingUtilities.invokeLater(() -> {
                            mostrarNotificacion(vista.bundle.getString("msg_exportar_exito"));
                            vista.progressBar.setValue(0);
                        });

                    } catch (IOException ex) {
                        SwingUtilities.invokeLater(() -> {
                            mostrarNotificacion("Error al exportar CSV: " + ex.getMessage());
                            vista.progressBar.setValue(0);
                        });
                    }
                }
            }).start();
        }
    }

    private void exportarJSON() {
        JFileChooser selector = new JFileChooser();

        if (selector.showSaveDialog(vista) == JFileChooser.APPROVE_OPTION) {
            File archivoSeleccionado = selector.getSelectedFile();

            new Thread(() -> {
                synchronized (bloqueoExportacion) {
                    try {
                        File archivo = archivoSeleccionado;

                        if (!archivo.getName().toLowerCase().endsWith(".json")) {
                            archivo = new File(archivo.getAbsolutePath() + ".json");
                        }

                        List<persona> contactos = obtenerContactosDesdeTabla();

                        Gson gson = new GsonBuilder()
                                .setPrettyPrinting()
                                .create();

                        try (Writer writer = new OutputStreamWriter(
                                new FileOutputStream(archivo),
                                StandardCharsets.UTF_8
                        )) {
                            gson.toJson(contactos, writer);
                        }

                        SwingUtilities.invokeLater(() -> {
                            mostrarNotificacion("Contactos exportados correctamente en JSON.");
                            vista.progressBar.setValue(0);
                        });

                    } catch (IOException ex) {
                        SwingUtilities.invokeLater(() -> {
                            mostrarNotificacion("Error al exportar JSON: " + ex.getMessage());
                            vista.progressBar.setValue(0);
                        });
                    }
                }
            }).start();
        }
    }

    private void importarJSON() {
        JFileChooser selector = new JFileChooser();

        if (selector.showOpenDialog(vista) == JFileChooser.APPROVE_OPTION) {
            File archivoSeleccionado = selector.getSelectedFile();

            new Thread(() -> {
                try {
                    Gson gson = new Gson();
                    Type tipoLista = new TypeToken<List<persona>>() {}.getType();

                    List<persona> contactos;

                    try (Reader reader = new InputStreamReader(
                            new FileInputStream(archivoSeleccionado),
                            StandardCharsets.UTF_8
                    )) {
                        contactos = gson.fromJson(reader, tipoLista);
                    }

                    if (contactos == null) {
                        contactos = new ArrayList<>();
                    }

                    List<persona> contactosFinal = contactos;

                    SwingUtilities.invokeLater(() -> {
                        synchronized (bloqueoTabla) {
                            vista.modeloTabla.setRowCount(0);

                            for (persona p : contactosFinal) {
                                Object[] fila = {
                                        p.getNombre(),
                                        p.getTelefono(),
                                        p.getEmail(),
                                        p.getCategoria(),
                                        p.isFavorito()
                                                ? vista.bundle.getString("val_si")
                                                : vista.bundle.getString("val_no")
                                };

                                vista.modeloTabla.addRow(fila);
                            }
                        }

                        actualizarEstadisticas();
                        mostrarNotificacion("Contactos importados correctamente desde JSON.");
                    });

                } catch (IOException ex) {
                    SwingUtilities.invokeLater(() ->
                            mostrarNotificacion("Error al importar JSON: " + ex.getMessage())
                    );
                } catch (Exception ex) {
                    SwingUtilities.invokeLater(() ->
                            mostrarNotificacion("El archivo JSON no tiene un formato válido.")
                    );
                }
            }).start();
        }
    }

    private List<persona> obtenerContactosDesdeTabla() {
        List<persona> contactos = new ArrayList<>();
        String si = vista.bundle.getString("val_si");

        synchronized (bloqueoTabla) {
            for (int i = 0; i < vista.modeloTabla.getRowCount(); i++) {
                String nombre = vista.modeloTabla.getValueAt(i, 0).toString();
                String telefono = vista.modeloTabla.getValueAt(i, 1).toString();
                String email = vista.modeloTabla.getValueAt(i, 2).toString();
                String categoria = vista.modeloTabla.getValueAt(i, 3).toString();
                boolean favorito = vista.modeloTabla.getValueAt(i, 4).toString().equals(si);

                contactos.add(new persona(nombre, telefono, email, categoria, favorito));
            }
        }

        return contactos;
    }

    private void cambiarIdioma(String lang) {
        DefaultTableModel temp = vista.modeloTabla;
        vista.dispose();

        ventana nv = new ventana(Locale.forLanguageTag(lang));
        logica_ventana nc = new logica_ventana(nv);

        for (int i = 0; i < temp.getRowCount(); i++) {
            Object[] f = new Object[temp.getColumnCount()];

            for (int j = 0; j < temp.getColumnCount(); j++) {
                f[j] = temp.getValueAt(i, j);
            }

            nv.modeloTabla.addRow(f);
        }

        nc.actualizarEstadisticas();
        nv.setVisible(true);
    }

    public void actualizarEstadisticas() {
        int total = vista.modeloTabla.getRowCount();
        int favoritos = 0;
        String si = vista.bundle.getString("val_si");

        synchronized (bloqueoTabla) {
            for (int i = 0; i < total; i++) {
                if (vista.modeloTabla.getValueAt(i, 4).toString().equals(si)) {
                    favoritos++;
                }
            }
        }

        vista.lbl_totalContactos.setText(String.valueOf(total));
        vista.lbl_totalFavoritos.setText(String.valueOf(favoritos));
    }

    private boolean validar() {
        if (vista.txt_nombres.getText().trim().isEmpty()
                || vista.txt_telefono.getText().trim().isEmpty()) {

            mostrarNotificacion(vista.bundle.getString("msg_error_campos"));
            return false;
        }

        return true;
    }

    private void limpiar() {
        vista.txt_nombres.setText("");
        vista.txt_telefono.setText("");
        vista.txt_email.setText("");
        vista.chb_favorito.setSelected(false);
        vista.tbl_contactos.clearSelection();
    }

    private void mostrarNotificacion(String mensaje) {
        SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(vista, mensaje));
    }
}