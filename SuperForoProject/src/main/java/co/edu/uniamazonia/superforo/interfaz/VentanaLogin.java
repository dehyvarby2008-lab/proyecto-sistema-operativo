package co.edu.uniamazonia.superforo.interfaz;

import co.edu.uniamazonia.superforo.cliente.ClienteServidorArchivos;
import co.edu.uniamazonia.superforo.mundo.*;
import co.edu.uniamazonia.superforo.servidor.ServidorArchivosConcurrente;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;

/**
 * Pantalla de inicio de sesión conectada al ServidorArchivosConcurrente.
 * Universidad de la Amazonia - SuperForo Concurrente
 */
public class VentanaLogin extends JFrame {
    private static final Color VERDE_UNIAMAZONIA = new Color(0, 116, 52);

    private final ClienteServidorArchivos cliente;
    private JTextField txtCorreo;
    private JPasswordField txtClave;
    private JLabel lblError;

    public VentanaLogin() {
        this(new ClienteServidorArchivos("127.0.0.1", ServidorArchivosConcurrente.PUERTO_POR_DEFECTO));
    }

    public VentanaLogin(ClienteServidorArchivos cliente) {
        super("SuperForo - Iniciar sesión (Cliente Concurrente)");
        this.cliente = cliente;
        inicializarComponentes();
    }

    private void inicializarComponentes() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(500, 580);
        setResizable(false);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        JPanel panelNorte = new JPanel(new BorderLayout());
        panelNorte.setBackground(VERDE_UNIAMAZONIA);
        panelNorte.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));
        JLabel lblTitulo = new JLabel("UNIVERSIDAD DE LA AMAZONIA - SUPERFORO");
        lblTitulo.setFont(new Font("Arial", Font.BOLD, 18));
        lblTitulo.setForeground(Color.WHITE);
        JLabel lblSubtitulo = new JLabel("Inicio de sesión | Conectado a Servidor de Archivos (puerto 5050)");
        lblSubtitulo.setFont(new Font("Arial", Font.PLAIN, 12));
        lblSubtitulo.setForeground(new Color(220, 240, 220));
        panelNorte.add(lblTitulo, BorderLayout.NORTH);
        panelNorte.add(lblSubtitulo, BorderLayout.SOUTH);
        add(panelNorte, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(24, 40, 10, 40));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.WEST;

        txtCorreo = new JTextField(22);
        txtCorreo.setFont(new Font("Arial", Font.PLAIN, 14));
        txtClave = new JPasswordField(22);
        txtClave.setFont(new Font("Arial", Font.PLAIN, 14));
        lblError = new JLabel(" ");
        lblError.setFont(new Font("Arial", Font.PLAIN, 12));
        lblError.setForeground(new Color(180, 30, 30));

        JButton btnEntrar = new JButton("Iniciar sesión");
        btnEntrar.setFont(new Font("Arial", Font.BOLD, 14));
        btnEntrar.setPreferredSize(new Dimension(100, 38));
        JButton btnCrear = new JButton("Crear cuenta de estudiante");
        btnCrear.setFont(new Font("Arial", Font.PLAIN, 13));
        JButton btnSalir = new JButton("Salir");
        btnSalir.setFont(new Font("Arial", Font.PLAIN, 13));

        int fila = 0;
        g.gridy = fila++; g.insets = new Insets(0, 0, 4, 0);
        form.add(etiqueta("Correo institucional:"), g);
        g.gridy = fila++; g.insets = new Insets(0, 0, 12, 0);
        form.add(txtCorreo, g);
        g.gridy = fila++; g.insets = new Insets(0, 0, 4, 0);
        form.add(etiqueta("Contraseña:"), g);
        g.gridy = fila++; g.insets = new Insets(0, 0, 6, 0);
        form.add(txtClave, g);
        g.gridy = fila++; g.insets = new Insets(0, 0, 8, 0);
        form.add(lblError, g);
        g.gridy = fila++; g.insets = new Insets(0, 0, 8, 0);
        form.add(btnEntrar, g);
        g.gridy = fila++; g.insets = new Insets(0, 0, 8, 0);
        form.add(btnCrear, g);
        g.gridy = fila++; g.insets = new Insets(0, 0, 0, 0);
        form.add(btnSalir, g);
        add(form, BorderLayout.CENTER);

        JPanel panelAyuda = new JPanel(new GridLayout(0, 1, 0, 2));
        panelAyuda.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(0, 40, 20, 40),
                BorderFactory.createTitledBorder("Cuentas de prueba")));
        panelAyuda.add(pequena("Estudiante: dehy.valderrama@udla.edu.co / 1234"));
        panelAyuda.add(pequena("Docente: yu.castro@udla.edu.co / admin123"));
        panelAyuda.add(pequena("Administrativo: laura.gomez@udla.edu.co / chaira123"));
        panelAyuda.add(pequena("Recuerda iniciar primero ServidorArchivosConcurrente."));
        add(panelAyuda, BorderLayout.SOUTH);

        btnEntrar.addActionListener(e -> iniciarSesion());
        txtCorreo.addActionListener(e -> txtClave.requestFocusInWindow());
        txtClave.addActionListener(e -> iniciarSesion());
        btnCrear.addActionListener(e -> registrarEstudiante());
        btnSalir.addActionListener(e -> {
            cliente.cerrar();
            System.exit(0);
        });
        getRootPane().setDefaultButton(btnEntrar);
    }

    private JLabel etiqueta(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(new Font("Arial", Font.BOLD, 12));
        return l;
    }

    private JLabel pequena(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(new Font("Arial", Font.PLAIN, 11));
        return l;
    }

    private void iniciarSesion() {
        String correo = txtCorreo.getText().trim();
        String clave = new String(txtClave.getPassword());
        if (correo.isEmpty() || clave.isEmpty()) {
            mostrarError("Escriba su correo institucional y su contraseña.");
            return;
        }
        try {
            Usuario usuario = cliente.autenticar(correo, clave);
            if (usuario == null) {
                mostrarError("Correo o contraseña incorrectos, o la cuenta está inactiva.");
                txtClave.setText("");
                txtClave.requestFocusInWindow();
                return;
            }
            SuperForo sistema = cliente.sincronizarModeloDesdeServidor();
            new VentanaPrincipalSuperForo(sistema, usuario, cliente).setVisible(true);
            dispose();
        } catch (IOException ex) {
            mostrarError("No se pudo conectar al servidor (puerto 5050). Ejecuta primero ServidorArchivosConcurrente.");
        }
    }

    private void mostrarError(String mensaje) {
        lblError.setText("<html><body style='width:380px'>" + mensaje + "</body></html>");
    }

    private void registrarEstudiante() {
        JTextField txtId = new JTextField("U" + (System.currentTimeMillis() % 1000));
        JTextField txtNombre = new JTextField();
        JTextField txtCorreoNuevo = new JTextField("@udla.edu.co");
        JPasswordField txtClaveNueva = new JPasswordField();
        JTextField txtPrograma = new JTextField();
        JTextField txtSemestre = new JTextField();

        JPanel panel = new JPanel(new GridLayout(0, 1));
        panel.add(new JLabel("ID Usuario:")); panel.add(txtId);
        panel.add(new JLabel("Nombre Completo:")); panel.add(txtNombre);
        panel.add(new JLabel("Correo Institucional:")); panel.add(txtCorreoNuevo);
        panel.add(new JLabel("Contraseña (mín 4 caracteres):")); panel.add(txtClaveNueva);
        panel.add(new JLabel("Programa Académico:")); panel.add(txtPrograma);
        panel.add(new JLabel("Semestre (1-12):")); panel.add(txtSemestre);

        int res = JOptionPane.showConfirmDialog(this, panel, "Crear cuenta de estudiante", JOptionPane.OK_CANCEL_OPTION);
        if (res != JOptionPane.OK_OPTION) return;

        try {
            int semestre = Integer.parseInt(txtSemestre.getText().trim());
            String clave = new String(txtClaveNueva.getPassword());
            Estudiante nuevo = new Estudiante(txtId.getText(), txtNombre.getText(), txtCorreoNuevo.getText(),
                    clave, txtPrograma.getText(), semestre);

            String resp = cliente.registrarEstudiante(
                    nuevo.getIdUsuario(), nuevo.getNombre(), nuevo.getCorreoInstitucional(),
                    clave, nuevo.getProgramaAcademico(), nuevo.getSemestre());

            if ("OK".equals(resp)) {
                txtCorreo.setText(nuevo.getCorreoInstitucional());
                txtClave.setText("");
                lblError.setText(" ");
                txtClave.requestFocusInWindow();
                JOptionPane.showMessageDialog(this, "Cuenta creada en el servidor. Ya puedes iniciar sesión.");
            } else {
                JOptionPane.showMessageDialog(this, resp, "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "El semestre debe ser un número entero.", "Error de Formato", JOptionPane.ERROR_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, "Validación: " + ex.getMessage(), "Validación de Negocio", JOptionPane.WARNING_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Error de conexión con el servidor: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}
            new VentanaLogin().setVisible(true);
        });
    }
}
