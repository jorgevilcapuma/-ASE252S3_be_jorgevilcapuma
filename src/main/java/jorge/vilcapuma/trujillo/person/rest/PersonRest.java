package jorge.vilcapuma.trujillo.person.rest;

import jakarta.validation.Valid;
import jorge.vilcapuma.trujillo.person.model.Person;
import jorge.vilcapuma.trujillo.person.service.PersonService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/persons")
@RequiredArgsConstructor
public class PersonRest {

    private final PersonService personService;

    // Listar todos, o filtrar por estado: /api/persons?status=1
    @GetMapping
    public List<Person> findAll(@RequestParam(required = false) Integer status) {
        return status == null ? personService.findAll() : personService.findByStatus(status);
    }

    @GetMapping("/{id}")
    public Person findById(@PathVariable Integer id) {
        return personService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Person save(@Valid @RequestBody Person person) {
        return personService.save(person);
    }

    @PutMapping("/{id}")
    public Person update(@PathVariable Integer id, @Valid @RequestBody Person person) {
        return personService.update(id, person);
    }

    // Eliminado lógico (status = 0)
    @DeleteMapping("/{id}")
    public Person delete(@PathVariable Integer id) {
        return personService.delete(id);
    }

    // Restaurar (status = 1)
    @PatchMapping("/{id}/restore")
    public Person restore(@PathVariable Integer id) {
        return personService.restore(id);
    }

    // Importar CSV o Excel (.xlsx)
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> importFile(@RequestParam("file") MultipartFile file) {
        int count = personService.importFile(file);
        return Map.of("message", "Importación completada", "imported", count);
    }

    @GetMapping("/export/pdf")
    public ResponseEntity<byte[]> exportPdf() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=persons.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(personService.exportPdf());
    }

    @GetMapping("/export/excel")
    public ResponseEntity<byte[]> exportExcel() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=persons.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(personService.exportExcel());
    }
}
