
package com.energystart.prod.repos;

import com.energystart.prod.model.Property;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

/**
 * Provides MongoDB CRUD operations and queries for property access control.
 */
public interface PropertyRepo extends MongoRepository<Property, String> {

    /**
     * Finds properties accessible to the specified user.
     *
     * @param userId authorized user identifier
     * @return matching properties
     */
    List<Property> findByAuthorizedUserIdsContaining(String userId);

    /**
     * Finds a property only if its authorized user list contains the specified user.
     *
     * @param propertyId property identifier
     * @param userId authorized user identifier
     * @return optional containing the matching property, or empty if no match exists
     */
    Optional<Property> findByIdAndAuthorizedUserIdsContaining(
            String propertyId, String userId);
}
