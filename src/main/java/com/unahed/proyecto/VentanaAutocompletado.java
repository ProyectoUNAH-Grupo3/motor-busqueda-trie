package com.unahed.proyecto;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Ventana sencilla: las sugerencias se actualizan con cada tecla.
 * Si lo que se escribe tiene palabras que empiecen igual, muestra el
 * autocompletado; si no, muestra las palabras mas parecidas (corrector).
 */
@SuppressWarnings({"serial", "this-escape"})
public class VentanaAutocompletado extends JFrame {

    private static final int SUGERENCIAS = 8;

    private final transient MotorBusqueda motor;
    private final JTextField campo = new JTextField();
    private final DefaultListModel<String> modelo = new DefaultListModel<>();
    private final JList<String> lista = new JList<>(modelo);
    private final JLabel estado = new JLabel(" ");

    public VentanaAutocompletado(MotorBusqueda motor) {
        super("Busqueda predictiva y corrector (trie)");
        this.motor = motor;

        campo.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 20));
        lista.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 16));
        lista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        estado.setBorder(BorderFactory.createEmptyBorder(6, 2, 0, 2));

        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        panel.add(campo, BorderLayout.NORTH);
        panel.add(new JScrollPane(lista), BorderLayout.CENTER);
        panel.add(estado, BorderLayout.SOUTH);
        setContentPane(panel);

        // Cada cambio en el texto vuelve a consultar al motor
        campo.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                actualizar();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                actualizar();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                actualizar();
            }
        });
        // Enter acepta la sugerencia seleccionada (o la primera)
        campo.addActionListener(e -> aceptar(Math.max(lista.getSelectedIndex(), 0)));
        lista.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    aceptar(lista.locationToIndex(e.getPoint()));
                }
            }
        });

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setPreferredSize(new Dimension(460, 440));
        pack();
        setLocationRelativeTo(null);
        actualizar();
    }

    /** La ultima palabra del texto: lo que el usuario esta escribiendo ahora. */
    static String ultimaPalabra(String texto) {
        int espacio = texto.lastIndexOf(' ');
        return texto.substring(espacio + 1);
    }

    private void actualizar() {
        String texto = campo.getText();
        long inicio = System.nanoTime();
        MotorBusqueda.Resultado r = motor.consultar(ultimaPalabra(texto), SUGERENCIAS);
        long micros = (System.nanoTime() - inicio) / 1000;

        modelo.clear();
        for (String palabra : r.palabras()) {
            modelo.addElement(palabra);
        }
        switch (r.tipo()) {
            case AUTOCOMPLETADO -> estado.setText("Autocompletado: " + r.palabras().length + " sugerencias en " + micros + " \u00b5s");
            case CORRECCION -> estado.setText("No hay palabras que empiecen asi. \u00bfQuiso decir...? (" + micros + " \u00b5s)");
            case SIN_RESULTADOS -> estado.setText("Sin resultados.");
            default -> estado.setText("Escriba una palabra. Diccionario: " + motor.trie().totalPalabras() + " palabras.");
        }
    }

    /** Reemplaza la palabra que se esta escribiendo por la sugerencia elegida. */
    private void aceptar(int indice) {
        if (indice < 0 || indice >= modelo.size()) {
            return;
        }
        String texto = campo.getText();
        String anterior = texto.substring(0, texto.length() - ultimaPalabra(texto).length());
        campo.setText(anterior + modelo.get(indice) + " ");
    }

    /** Abre la ventana (en el hilo de Swing) con un texto inicial opcional. */
    public static void abrir(MotorBusqueda motor, String textoInicial) {
        SwingUtilities.invokeLater(() -> {
            VentanaAutocompletado ventana = new VentanaAutocompletado(motor);
            ventana.campo.setText(textoInicial);
            ventana.setVisible(true);
            ventana.campo.requestFocusInWindow();
        });
    }

    /** Uso: java -cp target/classes com.unahed.proyecto.VentanaAutocompletado [texto inicial] */
    public static void main(String[] args) throws IOException {
        MotorBusqueda motor = new MotorBusqueda();
        Diccionario.cargarRecurso().cargarEn(motor.trie());
        abrir(motor, args.length > 0 ? args[0] : "");
    }
}
