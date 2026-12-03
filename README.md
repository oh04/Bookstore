# Bookstore

Java and MySQL desktop bookstore built as a team project for San José State University. Customers can search the catalog, place orders, view order history, and submit reviews. Administrators can manage the catalog and update order statuses.

![Bookstore database entity relationship diagram](ER-diagram-final.png)

## My contribution

I worked on the desktop layout, sign-out flow, initial screens for orders, reviews, and administration, and database configuration through environment variables. The final schema, catalog, and completed workflows reflect work across the team.

## Run locally

Install Java 17 or later, Maven, and MySQL. Run `schema.sql` followed by `sample-data.sql`. For an older installation missing role or order status columns, run `upgrade-schema.sql` once.

Set `BOOKSTORE_DB_URL`, `BOOKSTORE_DB_USER`, and `BOOKSTORE_DB_PASSWORD` for your local MySQL instance, then run:

```bash
mvn compile exec:java
```

Use `queries.sql` to inspect the application queries. Passwords are stored as salted PBKDF2 hashes.

## Optional demo catalog

Run `more-books.sql` after the schema and sample data to add approximately 1,000 books and authors. The dataset comes from [goodbooks-10k](https://github.com/zygmuntz/goodbooks-10k) under CC BY-SA 4.0. Prices are illustrative and the import avoids duplicates.
