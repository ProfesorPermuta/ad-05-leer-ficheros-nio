package com.repaso.leerficheros;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Repaso 05: leer ficheros con NIO.
 * El fichero externo está en data/ejemplo.txt (relativo a la carpeta del proyecto).
 */
@RestController
@RequestMapping("/ficheros")
public class FicheroController {

    private static final Path RUTA = Path.of("data", "ejemplo.txt");

    // Files.exists / isRegularFile / size + datos del Path
    @GetMapping("/info")
    public Map<String, Object> info() throws IOException {
        return Map.of(
                "existe", Files.exists(RUTA),
                "rutaAbsoluta", RUTA.toAbsolutePath().toString(),
                "nombre", RUTA.getFileName().toString(),
                "bytes", Files.exists(RUTA) ? Files.size(RUTA) : -1);
    }

    // Todo el fichero en un String
    @GetMapping("/string")
    public String readString() throws IOException {
        return Files.readString(RUTA);
    }

    // Todas las líneas en una lista (carga todo en memoria)
    @GetMapping("/lineas")
    public List<String> readAllLines() throws IOException {
        return Files.readAllLines(RUTA);
    }

    // Files.lines: perezoso, hay que cerrarlo con try-with-resources
    @GetMapping("/lineas-filtradas")
    public List<String> lines(@RequestParam(defaultValue = "") String contiene) throws IOException {
        try (Stream<String> lineas = Files.lines(RUTA)) {
            return lineas.filter(l -> !l.isBlank())
                    .filter(l -> l.toLowerCase().contains(contiene.toLowerCase()))
                    .map(String::toUpperCase)
                    .toList();
        }
    }

    // BufferedReader: control manual (aquí, para al llegar a "FIN")
    @GetMapping("/hasta-fin")
    public List<String> bufferedReader() throws IOException {
        List<String> resultado = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(RUTA)) {
            String linea;
            while ((linea = reader.readLine()) != null && !linea.equals("FIN")) {
                resultado.add(linea);
            }
        }
        return resultado;
    }

    // Charset explícito
    @GetMapping("/latin1")
    public String latin1() throws IOException {
        return Files.readString(Path.of("data", "latin1.txt"), StandardCharsets.ISO_8859_1);
    }

    // Fichero dentro de src/main/resources: ClassPathResource, no Path
    @GetMapping("/classpath")
    public String classpath() throws IOException {
        try (InputStream in = new ClassPathResource("saludo.txt").getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    // Fichero que no existe -> NoSuchFileException (subclase de IOException)
    @GetMapping("/no-existe")
    public String noExiste(HttpServletResponse response) {
        try {
            return Files.readString(Path.of("data", "no-existe.txt"));
        } catch (NoSuchFileException e) {
            response.setStatus(HttpStatus.NOT_FOUND.value());
            return "El fichero no existe: " + e.getMessage();
        } catch (IOException | UncheckedIOException e) {
            response.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
            return "Error al leer: " + e.getMessage();
        }
    }
}
