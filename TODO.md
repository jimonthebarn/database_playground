# ToDo 

# Requirements
- new features should be implemented in a new package in order not to interfere with the existing codebase
- new features should be covered with tests
- code should follow best practices and idiomatic coding standards
- dont use these imports:
  - import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
  - import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
- use these imports instead:
  - import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
  - import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

## Spring Data JPA

* ✅ basic crud-repository 
* ✅ custom query (magic methods, jpql, native query)
* ✅ pagination and sorting
* ✅ projections
* ✅ database transactions
* ✅ optimistic locking
* ✅ pessimistic locking
* custom repository implementation
* event listeners
* working with enums
* handling relationships (one-to-one, one-to-many, many-to-many
* auditing
* specifications
* querydsl integration
* entity graph
* batch processing
* caching
* multi-tenancy
* soft delete
* integration with spring boot
* performance tuning
* handling large objects (LOBs)
* recheck everything in database transactions (as some stuff looks pretty fishy there)

## JOOQ
* basic setup and configuration
* code generation
* basic CRUD operations
* complex queries
* joins and relationships
* transactions
* pagination and sorting
* working with stored procedures
* handling large objects (LOBs)
* integration with spring boot

# 
