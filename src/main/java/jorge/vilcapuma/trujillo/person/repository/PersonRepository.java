package jorge.vilcapuma.trujillo.person.repository;

import jorge.vilcapuma.trujillo.person.model.Person;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PersonRepository extends JpaRepository<Person, Integer> {

    List<Person> findByStatus(Integer status);

    boolean existsByDocument(String document);
}
