package com.repaso.escribirficheros;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Repaso 07: escribir ficheros con NIO. Todo se escribe dentro de la carpeta salida/.
 */
@RestController
@RequestMapping("/escritura")
public class EscrituraController {

    private static final Path SALIDA = Path.of("salida");

    // Files.writeString: crea el fichero o lo SOBRESCRIBE
    @PostMapping("/texto")
    public Map<String, Object> texto(@RequestBody String contenido) throws IOException {
        Files.createDirectories(SALIDA);                       // writeString no crea carpetas
        Path ruta = SALIDA.resolve("texto.txt");
        Files.writeString(ruta, contenido);
        return Map.of("escrito", ruta.toAbsolutePath().toString(), "bytes", Files.size(ruta));
    }

    // CREATE + APPEND: añade al final sin borrar lo anterior
    @PostMapping("/append")
    public List<String> append(@RequestBody String linea) throws IOException {
        Files.createDirectories(SALIDA);
        Path ruta = SALIDA.resolve("log.txt");
        Files.writeString(ruta, linea + System.lineSeparator(),
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        return Files.readAllLines(ruta);
    }

    // CREATE_NEW: falla si el fichero ya existe (no pisa nada)
    @PostMapping("/solo-si-no-existe")
    public String soloSiNoExiste(@RequestBody String contenido, HttpServletResponse response) throws IOException {
        Files.createDirectories(SALIDA);
        try {
            Files.writeString(SALIDA.resolve("unico.txt"), contenido, StandardOpenOption.CREATE_NEW);
            response.setStatus(HttpStatus.CREATED.value());
            return "Creado";
        } catch (FileAlreadyExistsException e) {
            response.setStatus(HttpStatus.CONFLICT.value());
            return "El fichero ya existe: " + e.getMessage();
        }
    }

    // Files.write con una lista: añade un salto de línea tras cada elemento
    @PostMapping("/lineas")
    public List<String> lineas(@RequestBody List<String> lineas) throws IOException {
        Files.createDirectories(SALIDA);
        Path ruta = SALIDA.resolve("lineas.txt");
        Files.write(ruta, lineas);
        return Files.readAllLines(ruta);
    }

    // BufferedWriter: escritura poco a poco; el try-with-resources vuelca y cierra
    @PostMapping("/buffered")
    public Map<String, Object> buffered(@RequestParam(defaultValue = "1000") int filas) throws IOException {
        Files.createDirectories(SALIDA);
        Path ruta = SALIDA.resolve("grande.txt");
        try (BufferedWriter writer = Files.newBufferedWriter(ruta)) {
            for (int i = 1; i <= filas; i++) {
                writer.write("Línea número " + i);
                writer.newLine();                              // salto según el sistema operativo
            }
        }
        return Map.of("filas", filas, "bytes", Files.size(ruta));
    }

    // Guardar un CSV (se puede leer luego con el proyecto 06)
    @PostMapping("/csv")
    public List<String> csv(@RequestBody List<Usuario> usuarios) throws IOException {
        Path ruta = SALIDA.resolve("datos").resolve("usuarios.csv");
        Files.createDirectories(ruta.getParent());             // crea salida/datos

        List<String> lineas = new ArrayList<>();
        lineas.add("nombre,email,edad");
        usuarios.stream()
                .map(u -> String.join(",", u.nombre(), u.email(), String.valueOf(u.edad())))
                .forEach(lineas::add);

        Files.write(ruta, lineas);
        return Files.readAllLines(ruta);
    }

    // Charset explícito al escribir
    @PostMapping("/latin1")
    public Map<String, Object> latin1(@RequestBody String contenido) throws IOException {
        Files.createDirectories(SALIDA);
        Path ruta = SALIDA.resolve("latin1.txt");
        Files.writeString(ruta, contenido, StandardCharsets.ISO_8859_1);
        return Map.of("bytes", Files.size(ruta), "caracteres", contenido.length());
    }

    // copy / move / delete
    @PostMapping("/copiar")
    public Map<String, Object> copiar() throws IOException {
        Path origen = SALIDA.resolve("texto.txt");
        if (!Files.exists(origen)) {
            throw new NoSuchFileException(null, null, "Primero llama a POST /escritura/texto");
        }
        Path copia = SALIDA.resolve("texto-copia.txt");
        Files.copy(origen, copia, StandardCopyOption.REPLACE_EXISTING);
        return Map.of("copiado", copia.toString());
    }

    @ExceptionHandler(NoSuchFileException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse noExiste(NoSuchFileException ex, HttpServletRequest req) {
        return new ErrorResponse(HttpStatus.NOT_FOUND.value(), HttpStatus.NOT_FOUND.getReasonPhrase(),
                ex.getReason(), req.getRequestURI(), LocalDateTime.now());
    }

    @DeleteMapping("/{nombre}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void borrar(@PathVariable String nombre) throws IOException {
        // normalize + startsWith evita salirse de la carpeta salida/ con "../"
        Path ruta = SALIDA.resolve(nombre).normalize();
        if (!ruta.startsWith(SALIDA)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        if (!Files.deleteIfExists(ruta)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }
}
