package jorge.vilcapuma.trujillo.person.service;

import jorge.vilcapuma.trujillo.person.model.Person;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface PersonService {

    List<Person> findAll();

    List<Person> findByStatus(Integer status);

    Person findById(Integer id);

    Person save(Person person);

    Person update(Integer id, Person person);

    Person delete(Integer id);

    Person restore(Integer id);

    int importFile(MultipartFile file);

    byte[] exportPdf();

    byte[] exportExcel();
}
