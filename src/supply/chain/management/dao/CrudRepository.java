package supply.chain.management.dao;

import java.util.List;
import java.util.Optional;

/**
 * Generic repository contract implemented by core DAOs.
 * Demonstrates Java Interfaces and Generics.
 */
public interface CrudRepository<T> {
    List<T> findAll();
    List<T> search(String keyword);
    Optional<T> findById(int id);
    int insert(T entity);
    void update(T entity);
    void delete(int id);
}
