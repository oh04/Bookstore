# Bookstore

Java and MySQL desktop bookstore built as a team project for San José State University. Customers can search the catalog, place orders, view order history, and submit reviews. Administrators can manage the catalog and update order statuses.

![Bookstore database entity relationship diagram](ER-diagram-final.png)

## Team contributions

The project was completed as a team. Individual contribution evidence and checkpoint history are documented in [TEAM_CONTRIBUTIONS.md](TEAM_CONTRIBUTIONS.md) and [CHECKPOINTS.md](CHECKPOINTS.md).

- **Omar Hasan:** Initial repository structure, sample data, JDBC login and search, the Login and Browse Books pages, early dashboard/navigation placeholders, initial schema/query setup, password-hash setup, and local database configuration support.
- **Pranavi Immanni:** Final ER diagram and schema, SQL queries, Orders, Reviews, and Administration pages, shared Java Swing/JDBC features, and the SJ Library interface.
- **Vishalkiran Raichur:** MySQL table definitions and constraints, role/order-status support, expanded catalog data, the initial Administrator page, and database documentation.

Each member should verify the wording and submit their own report, source code, SQL files, Git evidence, and presentation/video link as required by the course.

## Run locally

Install Java 17 or later, Maven, and MySQL. Run `schema.sql` followed by `sample-data.sql`. For an older installation missing role or order status columns, run `upgrade-schema.sql` once.

Set `BOOKSTORE_DB_URL`, `BOOKSTORE_DB_USER`, and `BOOKSTORE_DB_PASSWORD` for your local MySQL instance, then run:

```bash
mvn compile exec:java
```

Use `queries.sql` to inspect the application queries. Passwords are stored as salted PBKDF2 hashes.

## Optional demo catalog

Run `more-books.sql` after the schema and sample data to add approximately 1,000 books and authors. The dataset comes from [goodbooks-10k](https://github.com/zygmuntz/goodbooks-10k) under CC BY-SA 4.0. Prices are illustrative and the import avoids duplicates.

## Submission evidence

- [Individual contribution evidence](TEAM_CONTRIBUTIONS.md)
- [Git checkpoints](CHECKPOINTS.md)

The repository contains the source code, SQL files, ER diagram PNG, contribution evidence, and Git checkpoints. Each team member should submit their own copy of the report, source code, SQL files, Git evidence, and required presentation/video link.
