package jorge.vilcapuma.trujillo.person.service.impl;

import com.lowagie.text.Document;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import jorge.vilcapuma.trujillo.person.model.Person;
import jorge.vilcapuma.trujillo.person.repository.PersonRepository;
import jorge.vilcapuma.trujillo.person.service.PersonService;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PersonServiceImpl implements PersonService {

    private static final String[] HEADERS = {"ID", "Nombre", "Documento", "Teléfono", "Dirección", "Estado"};

    private final PersonRepository personRepository;

    // ---------- CRUD ----------

    @Override
    public List<Person> findAll() {
        return personRepository.findAll();
    }

    @Override
    public List<Person> findByStatus(Integer status) {
        return personRepository.findByStatus(status);
    }

    @Override
    public Person findById(Integer id) {
        return personRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Persona no encontrada con id " + id));
    }

    @Override
    public Person save(Person person) {
        if (personRepository.existsByDocument(person.getDocument())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una persona con el documento " + person.getDocument());
        }
        person.setPersonId(null);
        person.setStatus(1);
        return personRepository.save(person);
    }

    @Override
    public Person update(Integer id, Person person) {
        Person existing = findById(id);
        if (!existing.getDocument().equals(person.getDocument())
                && personRepository.existsByDocument(person.getDocument())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una persona con el documento " + person.getDocument());
        }
        existing.setName(person.getName());
        existing.setDocument(person.getDocument());
        existing.setPhoneNumber(person.getPhoneNumber());
        existing.setAddress(person.getAddress());
        return personRepository.save(existing);
    }

    // Eliminado lógico: status = 0
    @Override
    public Person delete(Integer id) {
        Person existing = findById(id);
        existing.setStatus(0);
        return personRepository.save(existing);
    }

    // Restaurar: status = 1
    @Override
    public Person restore(Integer id) {
        Person existing = findById(id);
        existing.setStatus(1);
        return personRepository.save(existing);
    }

    // ---------- IMPORTAR (CSV / Excel) ----------
    // Columnas esperadas: name, document, phone_number, address (la primera fila es cabecera)

    @Override
    public int importFile(MultipartFile file) {
        String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        List<Person> persons;
        try {
            if (filename.endsWith(".csv")) {
                persons = readCsv(file);
            } else if (filename.endsWith(".xlsx")) {
                persons = readExcel(file);
            } else {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Formato no soportado. Use .csv o .xlsx");
            }
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Error al leer el archivo: " + e.getMessage());
        }

        int count = 0;
        for (Person p : persons) {
            if (p.getName().isBlank() || p.getDocument().isBlank()
                    || personRepository.existsByDocument(p.getDocument())) {
                continue; // se omiten filas vacías o documentos repetidos
            }
            p.setStatus(1);
            personRepository.save(p);
            count++;
        }
        return count;
    }

    private List<Person> readCsv(MultipartFile file) throws Exception {
        List<Person> list = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line = reader.readLine(); // cabecera
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] c = line.split("[,;]", -1);
                list.add(build(get(c, 0), get(c, 1), get(c, 2), get(c, 3)));
            }
        }
        return list;
    }

    private List<Person> readExcel(MultipartFile file) throws Exception {
        List<Person> list = new ArrayList<>();
        DataFormatter fmt = new DataFormatter();
        try (Workbook wb = new XSSFWorkbook(file.getInputStream())) {
            Sheet sheet = wb.getSheetAt(0);
            for (Row row : sheet) {
                if (row.getRowNum() == 0) continue; // cabecera
                list.add(build(
                        fmt.formatCellValue(row.getCell(0)),
                        fmt.formatCellValue(row.getCell(1)),
                        fmt.formatCellValue(row.getCell(2)),
                        fmt.formatCellValue(row.getCell(3))));
            }
        }
        return list;
    }

    private String get(String[] arr, int i) {
        return i < arr.length ? arr[i] : "";
    }

    private Person build(String name, String document, String phone, String address) {
        Person p = new Person();
        p.setName(name.trim());
        p.setDocument(document.trim());
        p.setPhoneNumber(phone.trim());
        p.setAddress(address.trim());
        return p;
    }

    // ---------- EXPORTAR PDF ----------

    @Override
    public byte[] exportPdf() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4.rotate());
        PdfWriter.getInstance(document, out);
        document.open();

        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
        Paragraph title = new Paragraph("Reporte de Personas", titleFont);
        title.setAlignment(Paragraph.ALIGN_CENTER);
        title.setSpacingAfter(15);
        document.add(title);

        PdfPTable table = new PdfPTable(HEADERS.length);
        table.setWidthPercentage(100);
        Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11);
        for (String h : HEADERS) {
            PdfPCell cell = new PdfPCell(new Phrase(h, headerFont));
            cell.setBackgroundColor(new java.awt.Color(220, 220, 220));
            table.addCell(cell);
        }
        for (Person p : personRepository.findAll()) {
            table.addCell(String.valueOf(p.getPersonId()));
            table.addCell(p.getName());
            table.addCell(p.getDocument());
            table.addCell(p.getPhoneNumber() == null ? "" : p.getPhoneNumber());
            table.addCell(p.getAddress() == null ? "" : p.getAddress());
            table.addCell(p.getStatus() == 1 ? "Activo" : "Inactivo");
        }
        document.add(table);
        document.close();
        return out.toByteArray();
    }

    // ---------- EXPORTAR EXCEL ----------

    @Override
    public byte[] exportExcel() {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Personas");

            CellStyle headerStyle = wb.createCellStyle();
            org.apache.poi.ss.usermodel.Font bold = wb.createFont();
            bold.setBold(true);
            headerStyle.setFont(bold);

            Row header = sheet.createRow(0);
            for (int i = 0; i < HEADERS.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(HEADERS[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowNum = 1;
            for (Person p : personRepository.findAll()) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(p.getPersonId());
                row.createCell(1).setCellValue(p.getName());
                row.createCell(2).setCellValue(p.getDocument());
                row.createCell(3).setCellValue(p.getPhoneNumber() == null ? "" : p.getPhoneNumber());
                row.createCell(4).setCellValue(p.getAddress() == null ? "" : p.getAddress());
                row.createCell(5).setCellValue(p.getStatus() == 1 ? "Activo" : "Inactivo");
            }
            for (int i = 0; i < HEADERS.length; i++) {
                sheet.autoSizeColumn(i);
            }

            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error al generar Excel: " + e.getMessage());
        }
    }
}
