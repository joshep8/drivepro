package com.drivepro.app.controller;

import com.drivepro.app.entity.DocumentoAlumno;
import com.drivepro.app.entity.Usuario;
import com.drivepro.app.enums.DocumentoTipo;
import com.drivepro.app.repository.DocumentoAlumnoRepository;
import com.drivepro.app.security.DriveProUserDetails;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Optional;
import java.util.UUID;

@Controller
@RequestMapping("/alumno/documentos")
public class DocumentoAlumnoController {

    private final DocumentoAlumnoRepository docRepo;

    public DocumentoAlumnoController(DocumentoAlumnoRepository dr) {
        this.docRepo = dr;
    }

    @PostMapping("/upload")
    public String uploadDocumento(@RequestParam("file") MultipartFile file,
                                  @RequestParam(name = "tipo", required = false, defaultValue = "otro") String tipo,
                                  @AuthenticationPrincipal DriveProUserDetails auth,
                                  RedirectAttributes ra) throws Exception {
        if (auth == null) {
            ra.addFlashAttribute("error", "Debes iniciar sesión para subir documentos.");
            return "redirect:/login?redirect=/alumno/dashboard";
        }
        if (file == null || file.isEmpty()) {
            ra.addFlashAttribute("error", "Archivo vacío.");
            return "redirect:/alumno/dashboard";
        }
        String contentType = file.getContentType() == null ? "" : file.getContentType();
        if (!contentType.contains("pdf") && !StringUtils.getFilename(file.getOriginalFilename()).toLowerCase().endsWith(".pdf")) {
            ra.addFlashAttribute("error", "Solo se permiten archivos PDF.");
            return "redirect:/alumno/dashboard";
        }

        Usuario usuario = auth.getUsuario();

        DocumentoAlumno doc = new DocumentoAlumno();
        doc.setUsuario(usuario);
        try {
            doc.setTipoDocumento(DocumentoTipo.valueOf(tipo));
        } catch (Exception e) { doc.setTipoDocumento(DocumentoTipo.otro); }

        // Save entity first to generate UUID id
        doc = docRepo.save(doc);

        Path uploadDir = Paths.get("uploads", "documents");
        Files.createDirectories(uploadDir);

        String storedName = doc.getIdDocumento().toString() + ".pdf";
        Path out = uploadDir.resolve(storedName);
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, out, StandardCopyOption.REPLACE_EXISTING);
        }

        // Set public download URL (controller will stream the file)
        doc.setRutaDocumento("/alumno/documentos/download/" + doc.getIdDocumento().toString());
        docRepo.save(doc);

        ra.addFlashAttribute("msg", "Documento subido correctamente. Será revisado por el equipo.");
        return "redirect:/alumno/dashboard";
    }

    @GetMapping("/download/{id}")
    public ResponseEntity<?> download(@PathVariable UUID id,
                                      @AuthenticationPrincipal DriveProUserDetails auth) throws Exception {
        Optional<DocumentoAlumno> o = docRepo.findById(id);
        if (o.isEmpty()) return ResponseEntity.notFound().build();
        DocumentoAlumno doc = o.get();

        // Only owner or admin can download
        Usuario user = auth != null ? auth.getUsuario() : null;
        boolean owner = user != null && user.getIdUsuario().equals(doc.getUsuario().getIdUsuario());
        if (!owner) return ResponseEntity.status(403).body("Forbidden");

        Path file = Paths.get("uploads","documents", id.toString() + ".pdf");
        if (!Files.exists(file)) return ResponseEntity.notFound().build();

        InputStreamResource resource = new InputStreamResource(Files.newInputStream(file));
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + id + ".pdf\"")
            .contentType(MediaType.APPLICATION_PDF)
            .body(resource);
    }
}
