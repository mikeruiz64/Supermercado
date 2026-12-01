import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import javax.swing.*;

// Interfaz gráfica del supermercado. Usa la misma Tabla Hash y la misma Cola que el menú de consola.
public class VentanaSupermercado extends JFrame {
    private final TablaHashInventario inventario = new TablaHashInventario(10);
    private final ColaClientes filaCaja = new ColaClientes();

    // Campos del inventario
    private final JTextField txtCodigo = new JTextField();
    private final JTextField txtNombre = new JTextField();
    private final JTextField txtPrecio = new JTextField();
    private final JTextField txtStock = new JTextField();
    // Campos de la fila de caja
    private final JTextField txtCliente = new JTextField();
    private final JTextField txtCodigoCompra = new JTextField();
    private final JTextField txtCantidad = new JTextField();

    private final JTextArea areaInventario = crearArea();
    private final JTextArea areaFila = crearArea();
    private final JTextArea areaMensajes = crearArea();

    public VentanaSupermercado() {
        super("Supermercado E193 - Tabla Hash y Cola");
        SupermercadoApp.precargar(inventario);

        // Columna izquierda: inventario (Tabla Hash)
        JPanel inventarioPanel = crearColumna("Inventario (Tabla Hash de 10 casillas)",
            crearFormulario(new String[] {"Código", "Nombre", "Precio", "Stock"},
                            new JTextField[] {txtCodigo, txtNombre, txtPrecio, txtStock}),
            crearBotones(crearBoton("Guardar", this::guardar),
                         crearBoton("Buscar", this::buscar),
                         crearBoton("Eliminar", this::eliminar)),
            areaInventario);

        // Columna derecha: fila de caja (Cola)
        JPanel filaPanel = crearColumna("Fila de caja (Cola FIFO)",
            crearFormulario(new String[] {"Cliente", "Código", "Cantidad"},
                            new JTextField[] {txtCliente, txtCodigoCompra, txtCantidad}),
            crearBotones(crearBoton("Encolar", this::encolar),
                         crearBoton("Atender y facturar", () -> SupermercadoApp.atender(filaCaja, inventario))),
            areaFila);

        // Parte de abajo: mensajes y herramientas
        JPanel abajo = crearColumna("Mensajes", null,
            crearBotones(crearBoton("Comparar búsqueda lineal y Tabla Hash", ComparacionBusqueda::ejecutar),
                         crearBoton("Ejecutar pruebas", () -> PruebasSupermercado.main(new String[0]))),
            areaMensajes);

        JPanel arriba = new JPanel(new GridLayout(1, 2, 10, 0));
        arriba.add(inventarioPanel);
        arriba.add(filaPanel);
        JSplitPane division = new JSplitPane(JSplitPane.VERTICAL_SPLIT, arriba, abajo);
        division.setResizeWeight(0.6);
        add(division);

        ejecutar(() -> System.out.println("Productos precargados: 101, 102, 103 y 111 (102 y 111 chocan en la casilla 7)."));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1250, 720);
        setLocationRelativeTo(null);
    }

    // ---------- Acciones de los botones ----------

    private void guardar() {
        String codigo = leerTexto(txtCodigo, "Código");
        String nombre = leerTexto(txtNombre, "Nombre");
        double precio = leerPrecio(txtPrecio);
        int stock = leerEntero(txtStock, "Stock", 0);
        if (inventario.insertar(codigo, nombre, precio, stock)) {
            System.out.println("Producto guardado correctamente.");
        } else {
            System.out.println("El código ya existía: se actualizó nombre y precio, y se sumó el stock.");
        }
    }

    private void buscar() {
        String codigo = leerTexto(txtCodigo, "Código");
        long inicio = System.nanoTime();
        Producto encontrado = inventario.buscar(codigo);
        long fin = System.nanoTime();
        if (encontrado == null) {
            System.out.println("Producto no existe en el inventario.");
            return;
        }
        System.out.println("ENCONTRADO: " + encontrado);
        System.out.println("Códigos revisados: " + inventario.getComparaciones()
            + " | Tiempo de búsqueda: " + (fin - inicio) + " nanosegundos.");
    }

    private void eliminar() {
        String codigo = leerTexto(txtCodigo, "Código");
        System.out.println(inventario.eliminar(codigo) ? "Producto eliminado." : "No se encontró el producto.");
    }

    private void encolar() {
        String cliente = leerTexto(txtCliente, "Cliente");
        String codigo = leerTexto(txtCodigoCompra, "Código");
        int cantidad = leerEntero(txtCantidad, "Cantidad", 1);
        filaCaja.encolar(cliente, codigo, cantidad);
    }

    // ---------- Ejecutar y mostrar resultados ----------

    // Ejecuta una acción y refresca los tres cuadros de texto
    private void ejecutar(Runnable accion) {
        areaMensajes.setText(capturar(accion));
        areaInventario.setText(capturar(inventario::mostrarInventario));
        areaFila.setText(capturar(filaCaja::mostrarFila));
        areaMensajes.setCaretPosition(0);
    }

    // Las clases del proyecto imprimen con System.out.println.
    // System.setOut cambia, por un momento, a dónde va ese texto: a la memoria en vez de la consola.
    private static String capturar(Runnable accion) {
        PrintStream consola = System.out;
        ByteArrayOutputStream memoria = new ByteArrayOutputStream();
        System.setOut(new PrintStream(memoria, true, StandardCharsets.UTF_8));
        try {
            accion.run();
        } catch (RuntimeException e) { // Dato mal escrito o prueba fallida: se muestra el mensaje
            System.out.println(e.getMessage());
        } finally {
            System.setOut(consola);
        }
        return memoria.toString(StandardCharsets.UTF_8).trim();
    }

    // ---------- Validar lo que escribe el usuario ----------

    private static String leerTexto(JTextField campo, String nombre) {
        String texto = campo.getText().trim();
        if (texto.isEmpty()) throw new IllegalArgumentException(nombre + ": no puede estar vacío.");
        return texto;
    }

    private static int leerEntero(JTextField campo, String nombre, int minimo) {
        try {
            int valor = Integer.parseInt(campo.getText().trim());
            if (valor >= minimo) return valor;
        } catch (NumberFormatException e) {
            // Se avisa abajo con el mismo mensaje
        }
        throw new IllegalArgumentException(nombre + ": debe ser un número entero de " + minimo + " o más.");
    }

    // Igual que en el menú de consola: acepta coma o punto y exige un precio mayor que cero
    private static double leerPrecio(JTextField campo) {
        try {
            double valor = Double.parseDouble(campo.getText().trim().replace(',', '.'));
            if (valor > 0 && Double.isFinite(valor)) return valor;
        } catch (NumberFormatException e) {
            // Se avisa abajo con el mismo mensaje
        }
        throw new IllegalArgumentException("Precio: debe ser mayor que cero, sin separador de miles.");
    }

    // ---------- Piezas de la ventana ----------

    private JButton crearBoton(String texto, Runnable accion) {
        JButton boton = new JButton(texto);
        boton.addActionListener(e -> ejecutar(accion));
        return boton;
    }

    private static JPanel crearBotones(JButton... botones) {
        JPanel panel = new JPanel();
        for (JButton b : botones) panel.add(b);
        return panel;
    }

    private static JPanel crearFormulario(String[] etiquetas, JTextField[] campos) {
        JPanel panel = new JPanel(new GridLayout(0, 2, 5, 5));
        for (int i = 0; i < campos.length; i++) {
            panel.add(new JLabel(etiquetas[i]));
            panel.add(campos[i]);
        }
        return panel;
    }

    private static JPanel crearColumna(String titulo, JPanel formulario, JPanel botones, JTextArea area) {
        JPanel arriba = new JPanel(new BorderLayout());
        if (formulario != null) arriba.add(formulario, BorderLayout.CENTER);
        arriba.add(botones, BorderLayout.SOUTH);

        JPanel columna = new JPanel(new BorderLayout(0, 5));
        columna.setBorder(BorderFactory.createTitledBorder(titulo));
        columna.add(arriba, BorderLayout.NORTH);
        columna.add(new JScrollPane(area), BorderLayout.CENTER);
        return columna;
    }

    private static JTextArea crearArea() {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13)); // Letra de ancho fijo: la tabla de la comparación queda alineada
        return area;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new VentanaSupermercado().setVisible(true));
    }
}
