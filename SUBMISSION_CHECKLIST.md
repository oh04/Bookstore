# Final Submission Checklist

## Final report

- [ ] Title page includes project name, Section 6, and all team members.
- [ ] Introduction and objectives are included.
- [ ] Architecture and technology stack are explained.
- [ ] Final ER diagram is included.
- [ ] Tables, attributes, keys, relationships, constraints, and BCNF are explained.
- [ ] Functional requirements are listed.
- [ ] Implementation details explain Swing, JDBC, MySQL, and PBKDF2-SHA256.
- [ ] Testing includes cases, results, and sample-data initialization.
- [ ] Challenges, solutions, future enhancements, and conclusion are included.
- [ ] Appendices reference schema SQL and sample queries.
- [ ] Final report is no more than 10 pages after export.

Use `Final_Project_Report.md` as the report draft.

## Source and SQL

- [ ] `BookstoreApp.java` and `Database.java` are included.
- [ ] `pom.xml` includes MySQL Connector/J.
- [ ] `schema.sql` runs successfully.
- [ ] `sample-data.sql` runs after the schema.
- [ ] `more-books.sql` is included as the expanded catalog.
- [ ] `queries.sql` demonstrates SELECT, INSERT, UPDATE, and DELETE.
- [ ] The record-count query confirms at least 15 complete records per table.
- [ ] No passwords or database credentials are committed.
- [ ] README explains setup and run commands.

## Git and individual evidence

- [ ] Every member has a contribution section with accurate commit hashes.
- [ ] Every member submits the report, code, SQL, and Git evidence individually.
- [ ] The Git author `oh04` is mapped to the correct teammate if applicable.
- [ ] Each member speaks about their own work and appears on camera during their section.
- [ ] Each member submits the video link and slide deck individually if required.

## Final verification commands

```bash
mvn clean compile
git status
git log --oneline --decorate --all -20
```

Run the application with environment variables:

```bash
export BOOKSTORE_DB_USER=bookstore_app
export BOOKSTORE_DB_PASSWORD='your-local-password'
mvn compile exec:java
```
