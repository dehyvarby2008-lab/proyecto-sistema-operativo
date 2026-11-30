package co.edu.uniamazonia.superforo.interfaz;

import co.edu.uniamazonia.superforo.cliente.ClienteServidorArchivos;
import co.edu.uniamazonia.superforo.mundo.*;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.time.LocalDate;

/**
 * Interfaz Gráfica de Usuario (GUI) sincronizada con el Servidor de Archivos Concurrente.
 * Universidad de la Amazonia - SuperForo Concurrente
 */
public class VentanaPrincipalSuperForo extends JFrame {
    private SuperForo sistema;
    private final Usuario sesion;
    private final ClienteServidorArchivos cliente;
    private JTable tablaPublicaciones;
    private DefaultTableModel modeloTabla;
    private JTextArea areaDetalles;
    private JComboBox<String> comboComunidades;
    private JLabel lblEstado;

    public VentanaPrincipalSuperForo(SuperForo sistema, Usuario sesion) {
        this(sistema, sesion, null);
    }

    public VentanaPrincipalSuperForo(SuperForo sistema, Usuario sesion, ClienteServidorArchivos cliente) {
        super("SuperForo - Universidad de la Amazonia (Modo Concurrente)");
        this.sistema = sistema;
        this.sesion = sesion;
        this.cliente = cliente;
        inicializarComponentes();
    }

    private boolean esAdministrativo() {
        return sesion instanceof Administrativo;
    }

    private String nombreRol() {
        return sesion.getClass().getSimpleName();
    }

    private static String hoy() {
        return LocalDate.now().toString();
    }

    private void cerrarSesion() {
        if (cliente != null) {
            cliente.cerrar();
        }
        new VentanaLogin().setVisible(true);
        dispose();
    }

    private void inicializarComponentes() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(980, 660);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        JPanel panelNorte = new JPanel(new BorderLayout());
        panelNorte.setBackground(new Color(0, 116, 52));
        panelNorte.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));

        JLabel lblTitulo = new JLabel("UNIVERSIDAD DE LA AMAZONIA - SUPERFORO");
        lblTitulo.setFont(new Font("Arial", Font.BOLD, 18));
        lblTitulo.setForeground(Color.WHITE);

        JLabel lblSubtitulo = new JLabel("Arquitectura Cliente-Servidor Concurrente | Caché SHM + Locks + ACL");
        lblSubtitulo.setFont(new Font("Arial", Font.PLAIN, 12));
        lblSubtitulo.setForeground(new Color(220, 240, 220));

        JPanel panelTextos = new JPanel(new BorderLayout());
        panelTextos.setOpaque(false);
        panelTextos.add(lblTitulo, BorderLayout.NORTH);
        panelTextos.add(lblSubtitulo, BorderLayout.SOUTH);
        panelNorte.add(panelTextos, BorderLayout.WEST);

        JLabel lblUsuario = new JLabel("<html><div style='text-align:right'><b>" + sesion.getNombre()
                + "</b><br>" + nombreRol() + "</div></html>");
        lblUsuario.setFont(new Font("Arial", Font.PLAIN, 12));
        lblUsuario.setForeground(Color.WHITE);
        JButton btnCerrarSesion = new JButton("Cerrar sesión");
        btnCerrarSesion.addActionListener(e -> cerrarSesion());
        JPanel panelSesion = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        panelSesion.setOpaque(false);
        panelSesion.add(lblUsuario);
        panelSesion.add(btnCerrarSesion);
        panelNorte.add(panelSesion, BorderLayout.EAST);
        add(panelNorte, BorderLayout.NORTH);

        JPanel panelCentro = new JPanel(new BorderLayout(5, 5));
        panelCentro.setBorder(BorderFactory.createEmptyBorder(0, 15, 0, 15));

        JPanel panelFiltro = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panelFiltro.add(new JLabel("Seleccionar Comunidad:"));

        comboComunidades = new JComboBox<>();
        for (Comunidad c : sistema.getComunidades()) {
            comboComunidades.addItem(c.getNombre());
        }
        comboComunidades.addActionListener(e -> actualizarTablaPublicaciones());
        panelFiltro.add(comboComunidades);

        JButton btnActualizar = new JButton("Actualizar (Sincronizar)");
        btnActualizar.addActionListener(e -> sincronizarYActualizar());
        panelFiltro.add(btnActualizar);

        panelCentro.add(panelFiltro, BorderLayout.NORTH);

        String[] columnas = {"ID", "Tipo", "Título", "Categoría", "Autor", "Relevancia Polimórfica", "Estado"};
        modeloTabla = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        tablaPublicaciones = new JTable(modeloTabla);
        tablaPublicaciones.setFont(new Font("Arial", Font.PLAIN, 12));
        tablaPublicaciones.setRowHeight(22);
        tablaPublicaciones.getSelectionModel().addListSelectionListener(e -> mostrarDetalleSeleccionado());

        JScrollPane scrollTabla = new JScrollPane(tablaPublicaciones);
        scrollTabla.setPreferredSize(new Dimension(600, 260));

        areaDetalles = new JTextArea();
        areaDetalles.setFont(new Font("Monospaced", Font.PLAIN, 12));
        areaDetalles.setEditable(false);
        JScrollPane scrollDetalles = new JScrollPane(areaDetalles);
        scrollDetalles.setBorder(BorderFactory.createTitledBorder("Detalle de la Publicación y Hilo de Comentarios"));
        scrollDetalles.setPreferredSize(new Dimension(600, 160));

        JSplitPane splitCentral = new JSplitPane(JSplitPane.VERTICAL_SPLIT, scrollTabla, scrollDetalles);
        splitCentral.setResizeWeight(0.6);
        panelCentro.add(splitCentral, BorderLayout.CENTER);

        add(panelCentro, BorderLayout.CENTER);

        JPanel panelEste = new JPanel(new GridLayout(7, 1, 8, 8));
        panelEste.setBorder(BorderFactory.createEmptyBorder(10, 5, 10, 15));

        JButton btnNuevaPregunta = new JButton("Nueva Pregunta");
        JButton btnNuevoAviso = new JButton("Nuevo Aviso Oficial");
        JButton btnAgregarComentario = new JButton("Responder");
        JButton btnRegistrarUsuario = new JButton("Registrar Usuario");
        JButton btnGenerarReporte = new JButton("Exportar Reporte (.txt)");
        JButton btnMonitorSO = new JButton("Monitor SO (Caché / ACL)");
        JButton btnSalir = new JButton("Salir");

        panelEste.add(btnNuevaPregunta);
        panelEste.add(btnNuevoAviso);
        panelEste.add(btnAgregarComentario);
        panelEste.add(btnRegistrarUsuario);
        panelEste.add(btnGenerarReporte);
        panelEste.add(btnMonitorSO);
        panelEste.add(btnSalir);

        add(panelEste, BorderLayout.EAST);

        if (!esAdministrativo()) {
            btnNuevoAviso.setEnabled(false);
            btnNuevoAviso.setToolTipText("Solo el personal administrativo puede emitir avisos oficiales.");
            btnRegistrarUsuario.setEnabled(false);
            btnRegistrarUsuario.setToolTipText("Solo el personal administrativo puede registrar usuarios.");
        }

        btnNuevaPregunta.addActionListener(e -> dialogNuevaPregunta());
        btnNuevoAviso.addActionListener(e -> dialogNuevoAviso());
        btnAgregarComentario.addActionListener(e -> dialogNuevoComentario());
        btnRegistrarUsuario.addActionListener(e -> dialogRegistrarUsuario());
        btnGenerarReporte.addActionListener(e -> accionGenerarReporte());
        btnMonitorSO.addActionListener(e -> dialogMonitorSO());
        btnSalir.addActionListener(e -> {
            if (cliente != null) cliente.cerrar();
            System.exit(0);
        });

        JPanel panelSur = new JPanel(new BorderLayout());
        panelSur.setBorder(BorderFactory.createEmptyBorder(5, 15, 5, 15));
        lblEstado = new JLabel("Listo. Conectado al servidor concurrente.");
        lblEstado.setFont(new Font("Arial", Font.ITALIC, 11));
        panelSur.add(lblEstado, BorderLayout.WEST);
        add(panelSur, BorderLayout.SOUTH);

        actualizarTablaPublicaciones();
    }

    private void sincronizarYActualizar() {
        if (cliente != null) {
            try {
                int idx = comboComunidades.getSelectedIndex();
                this.sistema = cliente.sincronizarModeloDesdeServidor();
                if (idx >= 0 && idx < comboComunidades.getItemCount()) {
                    comboComunidades.setSelectedIndex(idx);
                }
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Error sincronizando con el servidor: " + ex.getMessage(),
                        "Error de Red", JOptionPane.ERROR_MESSAGE);
            }
        }
        actualizarTablaPublicaciones();
    }

    private Comunidad getComunidadSeleccionada() {
        int index = comboComunidades.getSelectedIndex();
        if (index >= 0 && index < sistema.getComunidades().size()) {
            return sistema.getComunidades().get(index);
        }
        return null;
    }

    private void actualizarTablaPublicaciones() {
        modeloTabla.setRowCount(0);
        Comunidad com = getComunidadSeleccionada();
        if (com == null) return;

        for (Publicacion p : com.getPublicaciones()) {
            if (p.isActiva()) {
                String tipo = (p instanceof Pregunta) ? "Pregunta" : (p instanceof AvisoOficial ? "Aviso Oficial" : "Publicación");
                modeloTabla.addRow(new Object[]{
                    p.getIdPublicacion(),
                    tipo,
                    p.getTitulo(),
                    p.getCategoria(),
                    p.getAutor().getNombre(),
                    String.format("%.1f pts", p.calcularRelevancia()),
                    (p instanceof Pregunta && ((Pregunta) p).isResuelta()) ? "Resuelta" : "Abierta"
                });
            }
        }
        lblEstado.setText("Sesión: " + sesion.getNombre() + " (" + nombreRol() + ") | Comunidad: " + com.getNombre()
                + " | Relevancia promedio: " + String.format("%.2f", com.calcularPromedioRelevancia()) + " pts");
    }

    private void mostrarDetalleSeleccionado() {
        int fila = tablaPublicaciones.getSelectedRow();
        if (fila < 0) {
            areaDetalles.setText("");
            return;
        }
        String idPub = (String) modeloTabla.getValueAt(fila, 0);
        Comunidad com = getComunidadSeleccionada();
        if (com == null) return;
        Publicacion p = com.buscarPublicacion(idPub);
        if (p == null) return;

        StringBuilder sb = new StringBuilder();
        sb.append("TÍTULO: ").append(p.getTitulo()).append("\n");
        sb.append("AUTOR: ").append(p.getAutor().getNombre()).append(" (").append(p.getAutor().getCorreoInstitucional()).append(")\n");
        sb.append("FECHA: ").append(p.getFecha()).append(" | CATEGORÍA: ").append(p.getCategoria()).append("\n");
        if (p instanceof AvisoOficial) {
            AvisoOficial av = (AvisoOficial) p;
            sb.append("DEPENDENCIA EMISORA: ").append(av.getDependenciaEmisora()).append(" | VIGENCIA: ").append(av.getDiasVigencia()).append(" días\n");
        } else if (p instanceof Pregunta) {
            sb.append("ESTADO: ").append(((Pregunta) p).isResuelta() ? "RESUELTA (Solución aceptada)" : "ABIERTA").append("\n");
        }
        sb.append("RELEVANCIA POLIMÓRFICA: ").append(p.calcularRelevancia()).append(" puntos\n");
        sb.append("--------------------------------------------------------------------\n");
        sb.append("CONTENIDO:\n").append(p.getContenido()).append("\n\n");
        sb.append("--- HILO DE COMENTARIOS (").append(p.getComentarios().size()).append(") ---\n");
        if (p.getComentarios().isEmpty()) {
            sb.append("  (Aún no hay comentarios. Sé el primero en responder.)\n");
        } else {
            for (Comentario c : p.getComentarios()) {
                sb.append("• [").append(c.getFecha()).append("] ").append(c.getAutor().getNombre());
                if (c.isEsSolucion()) sb.append(" [SOLUCIÓN]");
                sb.append(":\n  ").append(c.getContenido()).append("\n");
            }
        }
        areaDetalles.setText(sb.toString());
        areaDetalles.setCaretPosition(0);
    }

    private void dialogNuevaPregunta() {
        Comunidad com = getComunidadSeleccionada();
        if (com == null) return;

        JTextField txtId = new JTextField("PUB-" + (System.currentTimeMillis() % 10000));
        JTextField txtTitulo = new JTextField();
        JTextArea txtContenido = new JTextArea(4, 20);
        JTextField txtCategoria = new JTextField("Académico");

        JPanel panel = new JPanel(new GridLayout(0, 1));
        panel.add(new JLabel("ID Publicación:")); panel.add(txtId);
        panel.add(new JLabel("Título de la pregunta:")); panel.add(txtTitulo);
        panel.add(new JLabel("Categoría:")); panel.add(txtCategoria);
        panel.add(new JLabel("Autor: " + sesion.getNombre() + " (" + nombreRol() + ")"));
        panel.add(new JLabel("Descripción de la pregunta:")); panel.add(new JScrollPane(txtContenido));

        int result = JOptionPane.showConfirmDialog(this, panel, "Nueva Pregunta", JOptionPane.OK_CANCEL_OPTION);
        if (result == JOptionPane.OK_OPTION) {
            try {
                Pregunta p = new Pregunta(txtId.getText(), txtTitulo.getText(), txtContenido.getText(),
                        txtCategoria.getText(), hoy(), sesion);
                if (com.agregarPublicacion(p)) {
                    if (cliente != null) {
                        cliente.agregarLinea("comunidad_" + com.getIdComunidad() + ".txt",
                                ClienteServidorArchivos.serializarPregunta(p));
                        sincronizarYActualizar();
                    } else {
                        actualizarTablaPublicaciones();
                    }
                    JOptionPane.showMessageDialog(this, "Pregunta publicada y sincronizada en el servidor.");
                } else {
                    JOptionPane.showMessageDialog(this, "No se pudo agregar: ID duplicado o comunidad inactiva.", "Error", JOptionPane.ERROR_MESSAGE);
                }
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, "Error de validación: " + ex.getMessage(), "Validación", JOptionPane.WARNING_MESSAGE);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Error del servidor: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void dialogNuevoAviso() {
        if (!esAdministrativo()) {
            JOptionPane.showMessageDialog(this, "Solo el personal administrativo puede emitir avisos oficiales.",
                    "Acción no permitida", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Comunidad com = getComunidadSeleccionada();
        if (com == null) return;
        Administrativo admin = (Administrativo) sesion;

        JTextField txtId = new JTextField("PUB-" + (System.currentTimeMillis() % 10000));
        JTextField txtTitulo = new JTextField();
        JTextArea txtContenido = new JTextArea(4, 20);
        JTextField txtCategoria = new JTextField("Convocatoria");
        JTextField txtDependencia = new JTextField(admin.getDependencia());
        JTextField txtVigencia = new JTextField("7");

        JPanel panel = new JPanel(new GridLayout(0, 1));
        panel.add(new JLabel("ID Publicación:")); panel.add(txtId);
        panel.add(new JLabel("Título:")); panel.add(txtTitulo);
        panel.add(new JLabel("Categoría:")); panel.add(txtCategoria);
        panel.add(new JLabel("Emitido por: " + admin.getNombre() + " (" + admin.getCargo() + ")"));
        panel.add(new JLabel("Dependencia emisora:")); panel.add(txtDependencia);
        panel.add(new JLabel("Días de vigencia (entero > 0):")); panel.add(txtVigencia);
        panel.add(new JLabel("Contenido del aviso:")); panel.add(new JScrollPane(txtContenido));

        int result = JOptionPane.showConfirmDialog(this, panel, "Nuevo Aviso Oficial", JOptionPane.OK_CANCEL_OPTION);
        if (result == JOptionPane.OK_OPTION) {
            try {
                int vigencia = Integer.parseInt(txtVigencia.getText().trim());
                AvisoOficial av = new AvisoOficial(txtId.getText(), txtTitulo.getText(), txtContenido.getText(),
                        txtCategoria.getText(), hoy(), sesion, txtDependencia.getText(), vigencia);
                if (com.agregarPublicacion(av)) {
                    if (cliente != null) {
                        cliente.agregarLinea("avisos_oficiales.txt",
                                ClienteServidorArchivos.serializarAviso(av, com.getIdComunidad()));
                        sincronizarYActualizar();
                    } else {
                        actualizarTablaPublicaciones();
                    }
                    JOptionPane.showMessageDialog(this, "Aviso oficial publicado y sincronizado en el servidor.");
                } else {
                    JOptionPane.showMessageDialog(this, "No se pudo agregar: ID duplicado o comunidad inactiva.", "Error", JOptionPane.ERROR_MESSAGE);
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Días de vigencia debe ser un número entero.", "Error de Formato", JOptionPane.ERROR_MESSAGE);
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, "Error de negocio: " + ex.getMessage(), "Validación", JOptionPane.WARNING_MESSAGE);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Error del servidor: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void dialogNuevoComentario() {
        int fila = tablaPublicaciones.getSelectedRow();
        if (fila < 0) {
            JOptionPane.showMessageDialog(this, "Seleccione una publicación en la tabla para responder.", "Atención", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String idPub = (String) modeloTabla.getValueAt(fila, 0);
        Comunidad com = getComunidadSeleccionada();
        Publicacion p = com.buscarPublicacion(idPub);

        JTextField txtIdCom = new JTextField("COM-" + (System.currentTimeMillis() % 10000));
        JTextArea txtContenido = new JTextArea(4, 20);
        JCheckBox chkSolucion = new JCheckBox("Marcar como solución aceptada (solo preguntas)");

        JPanel panel = new JPanel(new GridLayout(0, 1));
        panel.add(new JLabel("Respondiendo a: " + p.getTitulo()));
        panel.add(new JLabel("ID Comentario:")); panel.add(txtIdCom);
        panel.add(new JLabel("Autor: " + sesion.getNombre() + " (" + nombreRol() + ")"));
        panel.add(new JLabel("Contenido de la respuesta:")); panel.add(new JScrollPane(txtContenido));
        if (p instanceof Pregunta) {
            panel.add(chkSolucion);
        }

        int result = JOptionPane.showConfirmDialog(this, panel, "Agregar Comentario", JOptionPane.OK_CANCEL_OPTION);
        if (result == JOptionPane.OK_OPTION) {
            try {
                Comentario c = new Comentario(txtIdCom.getText(), txtContenido.getText(), hoy(), sesion);
                if (p.agregarComentario(c)) {
                    if (p instanceof Pregunta && chkSolucion.isSelected()) {
                        ((Pregunta) p).marcarResuelta(c.getIdComentario());
                    }
                    if (cliente != null) {
                        String archivoDestino = (p instanceof AvisoOficial)
                                ? "avisos_oficiales.txt"
                                : "comunidad_" + com.getIdComunidad() + ".txt";
                        cliente.agregarLinea(archivoDestino, ClienteServidorArchivos.serializarComentario(p.getIdPublicacion(), c));
                        sincronizarYActualizar();
                    } else {
                        actualizarTablaPublicaciones();
                        mostrarDetalleSeleccionado();
                    }
                    JOptionPane.showMessageDialog(this, "Respuesta agregada y sincronizada en el servidor.");
                } else {
                    JOptionPane.showMessageDialog(this, "No se pudo agregar el comentario (ID repetido o publicación inactiva).", "Error", JOptionPane.ERROR_MESSAGE);
                }
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, "Error de validación: " + ex.getMessage(), "Validación", JOptionPane.WARNING_MESSAGE);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Acceso denegado o error del servidor: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void dialogRegistrarUsuario() {
        if (!esAdministrativo()) {
            JOptionPane.showMessageDialog(this, "Solo el personal administrativo puede registrar usuarios.",
                    "Acción no permitida", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String[] opciones = {"Estudiante", "Docente", "Administrativo"};
        int sel = JOptionPane.showOptionDialog(this, "¿Qué tipo de usuario desea registrar?", "Tipo de Usuario",
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, opciones, opciones[0]);
        if (sel < 0) return;

        JTextField txtId = new JTextField("U" + (System.currentTimeMillis() % 1000));
        JTextField txtNombre = new JTextField();
        JTextField txtCorreo = new JTextField("@udla.edu.co");
        JPasswordField txtClave = new JPasswordField();

        JPanel panel = new JPanel(new GridLayout(0, 1));
        panel.add(new JLabel("ID Usuario:")); panel.add(txtId);
        panel.add(new JLabel("Nombre Completo:")); panel.add(txtNombre);
        panel.add(new JLabel("Correo Institucional:")); panel.add(txtCorreo);
        panel.add(new JLabel("Contraseña (mín 4 caracteres):")); panel.add(txtClave);

        JTextField txtExtra1 = new JTextField();
        JTextField txtExtra2 = new JTextField();

        if (sel == 0) {
            panel.add(new JLabel("Programa Académico:")); panel.add(txtExtra1);
            panel.add(new JLabel("Semestre (1-12):")); panel.add(txtExtra2);
        } else if (sel == 1) {
            panel.add(new JLabel("Facultad:")); panel.add(txtExtra1);
            panel.add(new JLabel("¿Es Coordinador? (true/false):")); panel.add(txtExtra2);
        } else {
            panel.add(new JLabel("Dependencia:")); panel.add(txtExtra1);
            panel.add(new JLabel("Cargo:")); panel.add(txtExtra2);
        }

        int res = JOptionPane.showConfirmDialog(this, panel, "Registrar " + opciones[sel], JOptionPane.OK_CANCEL_OPTION);
        if (res == JOptionPane.OK_OPTION) {
            try {
                Usuario nuevo;
                String clave = new String(txtClave.getPassword());
                if (sel == 0) {
                    int sem = Integer.parseInt(txtExtra2.getText());
                    nuevo = new Estudiante(txtId.getText(), txtNombre.getText(), txtCorreo.getText(), clave, txtExtra1.getText(), sem);
                } else if (sel == 1) {
                    boolean coord = Boolean.parseBoolean(txtExtra2.getText());
                    nuevo = new Docente(txtId.getText(), txtNombre.getText(), txtCorreo.getText(), clave, txtExtra1.getText(), coord);
                } else {
                    nuevo = new Administrativo(txtId.getText(), txtNombre.getText(), txtCorreo.getText(), clave, txtExtra1.getText(), txtExtra2.getText());
                }

                if (cliente != null) {
                    String resp = cliente.registrarUsuarioAdmin(opciones[sel], nuevo.getIdUsuario(), nuevo.getNombre(),
                            nuevo.getCorreoInstitucional(), clave, txtExtra1.getText(), txtExtra2.getText());
                    if ("OK".equals(resp)) {
                        sincronizarYActualizar();
                        JOptionPane.showMessageDialog(this, "Usuario registrado en el servidor: " + nuevo.getNombre());
                    } else {
                        JOptionPane.showMessageDialog(this, resp, "Error", JOptionPane.ERROR_MESSAGE);
                    }
                } else if (sistema.registrarUsuario(nuevo)) {
                    JOptionPane.showMessageDialog(this, "Usuario registrado exitosamente: " + nuevo.getNombre());
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Error en campo numérico: " + ex.getMessage(), "Error de Formato", JOptionPane.ERROR_MESSAGE);
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, "Validación: " + ex.getMessage(), "Validación de Negocio", JOptionPane.WARNING_MESSAGE);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Error del servidor: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void accionGenerarReporte() {
        try {
            String rep = sistema.generarReporteConsolidado("data/reporte_superforo.txt");
            if (cliente != null) {
                cliente.escribirArchivo("reporte_superforo.txt", rep);
            }
            JOptionPane.showMessageDialog(this, rep + "\n\nSincronizado con el servidor (reporte_superforo.txt).",
                    "Reporte Consolidado Exitoso", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error al generar reporte: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Ventana de diagnóstico para la sustentación de Sistemas Operativos:
     * permite ver la caché en memoria compartida, la matriz ACL y probar acceso denegado.
     */
    private void dialogMonitorSO() {
        if (cliente == null) {
            JOptionPane.showMessageDialog(this, "No hay conexión activa con el servidor.");
            return;
        }
        JDialog dlg = new JDialog(this, "Monitor de Sistemas Operativos (Caché SHM & ACL)", true);
        dlg.setSize(680, 480);
        dlg.setLocationRelativeTo(this);
        dlg.setLayout(new BorderLayout(8, 8));

        JTextArea area = new JTextArea();
        area.setFont(new Font("Monospaced", Font.PLAIN, 12));
        area.setEditable(false);

        Runnable refrescar = () -> {
            try {
                area.setText(cliente.obtenerStatsCache() + "\n" + cliente.obtenerInfoAcl());
                area.setCaretPosition(0);
            } catch (IOException ex) {
                area.setText("Error consultando servidor: " + ex.getMessage());
            }
        };
        refrescar.run();

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnRefrescar = new JButton("Refrescar Estadísticas");
        JButton btnLeerArchivo = new JButton("Leer archivo .txt (Probar Caché)");
        JButton btnProbarAcl = new JButton("Probar Escritura en avisos_oficiales.txt");

        btnRefrescar.addActionListener(e -> refrescar.run());
        btnLeerArchivo.addActionListener(e -> {
            try {
                String[] archivos = cliente.listarArchivos();
                String sel = (String) JOptionPane.showInputDialog(dlg, "Seleccione archivo:", "Leer desde Servidor",
                        JOptionPane.QUESTION_MESSAGE, null, archivos, archivos.length > 0 ? archivos[0] : null);
                if (sel != null) {
                    String res = cliente.leerArchivoConEstadoCache(sel);
                    JTextArea vis = new JTextArea(res, 15, 55);
                    vis.setEditable(false);
                    JOptionPane.showMessageDialog(dlg, new JScrollPane(vis), "Contenido de " + sel, JOptionPane.INFORMATION_MESSAGE);
                    refrescar.run();
                }
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(dlg, ex.getMessage(), "Acceso Denegado / Error", JOptionPane.WARNING_MESSAGE);
            }
        });
        btnProbarAcl.addActionListener(e -> {
            try {
                cliente.agregarLinea("avisos_oficiales.txt", "# Prueba de escritura por " + sesion.getCorreoInstitucional());
                JOptionPane.showMessageDialog(dlg, "Escritura permitida por la ACL para tu rol (" + nombreRol() + ").");
                refrescar.run();
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(dlg, "RESPUESTA DEL SERVIDOR:\n" + ex.getMessage(),
                        "Prueba de Seguridad (ACL)", JOptionPane.WARNING_MESSAGE);
            }
        });

        botones.add(btnRefrescar);
        botones.add(btnLeerArchivo);
        botones.add(btnProbarAcl);

        dlg.add(new JScrollPane(area), BorderLayout.CENTER);
        dlg.add(botones, BorderLayout.SOUTH);
        dlg.setVisible(true);
    }

    public static void main(String[] args) {
        VentanaLogin.main(args);
    }
}
